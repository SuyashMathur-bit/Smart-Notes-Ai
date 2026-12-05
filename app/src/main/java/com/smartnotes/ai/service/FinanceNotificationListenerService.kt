package com.smartnotes.ai.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartnotes.ai.MainActivity
import com.smartnotes.ai.SmartNotesApplication
import com.smartnotes.ai.data.local.SmartNotesDatabase
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.domain.FinanceRoutingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit

class FinanceNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (sbn.packageName == packageName) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        val bigText = extras.getCharSequence("android.bigText")?.toString().orEmpty()
        val subText = extras.getCharSequence("android.subText")?.toString().orEmpty()
        val textLines = extras.getCharSequenceArray("android.textLines")
            ?.joinToString(" ") { it?.toString().orEmpty() }
            .orEmpty()
        val combined = listOf(title, text, bigText, subText, textLines)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        if (!FinanceRoutingEngine.isDebitTransaction(combined)) return

        scope.launch {
            val dao = SmartNotesDatabase.getInstance(applicationContext).dao()
            val rules = dao.getBankRulesSnapshot()
            val parsed = FinanceRoutingEngine.parseNotification(combined, rules)
            val amount = parsed.amount ?: return@launch
            if (amount <= 0.0) return@launch

            val ref = parsed.transactionRef
            if (ref != null && dao.countTransactionsByRef(ref) > 0) return@launch

            val entity = TransactionEntity(
                id = "txn-${UUID.randomUUID()}",
                amount = amount,
                bankAccount = parsed.bankAccount,
                paymentApp = parsed.paymentApp,
                merchant = parsed.merchant,
                paidDateIso = parsed.paidDateIso,
                billingMonth = parsed.billingMonth,
                ledger = parsed.ledger,
                category = if (parsed.requiresCategoryPrompt) "Pending" else parsed.defaultCategory,
                pendingCategorySelection = parsed.requiresCategoryPrompt,
                detectedAtEpochMs = System.currentTimeMillis(),
                transactionRef = ref
            )
            dao.upsertTransaction(entity)

            if (parsed.requiresCategoryPrompt) {
                showCategoryActionNotification(applicationContext, entity)
            }
        }
    }

    companion object {
        const val ACTION_CATEGORIZE = "com.smartnotes.ai.ACTION_CATEGORIZE_EXPENSE"
        const val EXTRA_TXN_ID = "extra_txn_id"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_NOTIF_ID = "extra_notif_id"

        fun showCategoryActionNotification(context: Context, txn: TransactionEntity) {
            val notifId = txn.id.hashCode()
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(
                context,
                SmartNotesApplication.CHANNEL_FINANCE_CATEGORIZE
            )
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("₹${txn.amount.toInt()} debited from ${txn.bankAccount}")
                .setContentText("Tap a category below for ${txn.merchant} (${txn.ledger})")
                .setContentIntent(contentPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            val categories = if (txn.ledger == "Personal Expense") {
                listOf("Food", "Shopping", "Other")
            } else {
                listOf("Food", "Rent", "Electricity")
            }

            categories.forEachIndexed { index, category ->
                val intent = Intent(context, FinanceNotificationActionReceiver::class.java).apply {
                    action = ACTION_CATEGORIZE
                    putExtra(EXTRA_TXN_ID, txn.id)
                    putExtra(EXTRA_CATEGORY, category)
                    putExtra(EXTRA_NOTIF_ID, notifId)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    notifId + index + 1,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, category, pending)
            }

            val manager = context.getSystemService(NotificationManager::class.java)
            manager.notify(notifId, builder.build())
        }
    }
}

class FinanceNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FinanceNotificationListenerService.ACTION_CATEGORIZE) return
        val txnId = intent.getStringExtra(FinanceNotificationListenerService.EXTRA_TXN_ID) ?: return
        val category = intent.getStringExtra(FinanceNotificationListenerService.EXTRA_CATEGORY) ?: return
        val notifId = intent.getIntExtra(FinanceNotificationListenerService.EXTRA_NOTIF_ID, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = SmartNotesDatabase.getInstance(context).dao()
                val existing = dao.getTransactionById(txnId)
                if (existing != null) {
                    dao.updateTransaction(
                        existing.copy(
                            category = category,
                            pendingCategorySelection = false
                        )
                    )
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.cancel(notifId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class PendingExpenseTimeoutWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = SmartNotesDatabase.getInstance(applicationContext).dao()
        val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
        dao.getPendingTransactionsSnapshot()
            .filter { it.detectedAtEpochMs <= cutoff }
            .forEach { txn ->
                dao.updateTransaction(
                    txn.copy(
                        category = if (txn.ledger == "Personal Expense") "Other" else "Miscellaneous",
                        pendingCategorySelection = false
                    )
                )
            }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<PendingExpenseTimeoutWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "smart_finance_24h_timeout",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
