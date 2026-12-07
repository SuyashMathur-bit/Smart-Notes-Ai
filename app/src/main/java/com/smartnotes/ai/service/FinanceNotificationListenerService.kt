package com.smartnotes.ai.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartnotes.ai.MainActivity
import com.smartnotes.ai.R
import com.smartnotes.ai.SmartNotesApplication
import com.smartnotes.ai.data.local.SmartNotesDatabase
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.domain.FinanceRoutingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class FinanceNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val insertMutex = Mutex()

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
            // Ignore unattributed UPI/merchant app alerts (e.g., PhonePe/GPay without bank name)
            // so a Kotak payment never falls back into Personal Expense or double-counts ICICI.
            if (!parsed.matchedRule) return@launch
            val amount = parsed.amount ?: return@launch
            if (amount <= 0.0) return@launch

            val ref = parsed.transactionRef
            val nowMs = System.currentTimeMillis()
            val createdEntity = insertMutex.withLock {
                if (ref != null && dao.countTransactionsByRef(ref) > 0) {
                    return@withLock null
                }
                val recent = dao.getRecentTransactionsSince(nowMs - 120_000L)
                val duplicate = FinanceRoutingEngine.findDuplicateRecentTransaction(
                    amount = amount,
                    ledger = parsed.ledger,
                    transactionRef = ref,
                    recentTransactions = recent,
                    nowEpochMs = nowMs
                )
                if (duplicate != null) {
                    if (duplicate.transactionRef.isNullOrBlank() && !ref.isNullOrBlank()) {
                        dao.updateTransaction(duplicate.copy(transactionRef = ref))
                    }
                    return@withLock null
                }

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
                    detectedAtEpochMs = nowMs,
                    transactionRef = ref
                )
                dao.upsertTransaction(entity)
                entity
            } ?: return@launch

            if (parsed.requiresCategoryPrompt) {
                showCategoryActionNotification(applicationContext, createdEntity)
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
            val isPersonal = txn.ledger == "Personal Expense"
            val accentColor = if (isPersonal) 0xFF1A73E8.toInt() else 0xFF16A34A.toInt()
            val formattedAmount = formatAmount(txn.amount)

            val openAppIntent = Intent(Intent.ACTION_VIEW, Uri.parse("smartnotes://finance"), context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val expandedText = buildString {
                append("${txn.merchant} · ${txn.paymentApp}")
                append("\nAccount: ${txn.bankAccount}")
                append("\nLedger: ${txn.ledger}")
                append("\n\nSelect a category below to save.")
            }

            val builder = NotificationCompat.Builder(
                context,
                SmartNotesApplication.CHANNEL_FINANCE_CATEGORIZE
            )
                .setSmallIcon(R.drawable.ic_notif_finance)
                .setLargeIcon(createLedgerBadgeBitmap(isPersonal))
                .setColor(accentColor)
                .setSubText("${txn.ledger} · ${txn.paymentApp}")
                .setContentTitle("₹$formattedAmount debited · ${txn.bankAccount}")
                .setContentText("${txn.merchant} — Tap a category below")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle("₹$formattedAmount · ${txn.merchant}")
                        .bigText(expandedText)
                )
                .setContentIntent(contentPendingIntent)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)

            val categories = if (isPersonal) {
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

        private fun formatAmount(amount: Double): String {
            val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
                maximumFractionDigits = 2
            }
            return nf.format(amount)
        }

        private fun createLedgerBadgeBitmap(isPersonal: Boolean): Bitmap {
            val size = 128
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val startColor = if (isPersonal) 0xFF2563EB.toInt() else 0xFF0D9488.toInt()
            val endColor = if (isPersonal) 0xFF4F46E5.toInt() else 0xFF16A34A.toInt()

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    startColor, endColor,
                    Shader.TileMode.CLAMP
                )
            }
            val cx = size / 2f
            val cy = size / 2f
            canvas.drawCircle(cx, cy, size * 0.46f, bgPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = 0x55FFFFFF
            }
            canvas.drawCircle(cx, cy, size * 0.43f, ringPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 58f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText("₹", cx, textY, textPaint)
            return bitmap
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
