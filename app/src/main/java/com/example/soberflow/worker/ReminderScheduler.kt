package com.example.soberflow.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    // Programa el recordatorio diario recurrente (cada 24 horas)
    fun scheduleDailyReminder(context: Context) {
        val reminderWorkRequest =
            PeriodicWorkRequestBuilder<DailyReminderWorker>(
                24,
                TimeUnit.HOURS
            ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "SoberFlowDailyReminder",
            ExistingPeriodicWorkPolicy.KEEP,
            reminderWorkRequest
        )
    }

    // Función de prueba rápida: lanza la notificación a los 5 segundos de abrir la app
    fun scheduleTestReminder(context: Context) {
        val testWorkRequest =
            OneTimeWorkRequestBuilder<DailyReminderWorker>()
                .setInitialDelay(5, TimeUnit.SECONDS)
                .build()

        WorkManager.getInstance(context).enqueue(testWorkRequest)
    }
}