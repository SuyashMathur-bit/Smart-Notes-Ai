package com.smartnotes.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.smartnotes.ai.service.PendingExpenseTimeoutWorker
import com.smartnotes.ai.widget.WidgetRefreshCoordinator

class SmartNotesApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        WidgetRefreshCoordinator.schedulePeriodicSync(this)
        PendingExpenseTimeoutWorker.schedule(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val financeChannel = NotificationChannel(
                CHANNEL_FINANCE_CATEGORIZE,
                "Smart Finance Categorization",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Categorize detected bank payments directly from your phone notification shade."
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Smart Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Deadline reminders extracted from your notes."
            }
            manager.createNotificationChannel(financeChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    companion object {
        const val CHANNEL_FINANCE_CATEGORIZE = "smart_finance_categorize"
        const val CHANNEL_REMINDERS = "smart_notes_reminders"
    }
}
