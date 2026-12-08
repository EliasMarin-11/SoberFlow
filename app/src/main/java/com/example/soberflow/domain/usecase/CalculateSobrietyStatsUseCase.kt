package com.example.soberflow.domain.usecase

import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.SobrietyStats
import com.example.soberflow.domain.model.TimeElapsed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CalculateSobrietyStatsUseCase {

    suspend operator fun invoke(
        counter: Counter,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): SobrietyStats = withContext(Dispatchers.IO) {
        val diffMillis = (currentTimeMillis - counter.startDate).coerceAtLeast(0L)

        val seconds = (diffMillis / 1000) % 60
        val minutes = (diffMillis / (1000 * 60)) % 60
        val hours = (diffMillis / (1000 * 60 * 60)) % 24
        val days = diffMillis / (1000 * 60 * 60 * 24)

        val timeElapsed = TimeElapsed(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds
        )

        val totalDaysFraction = diffMillis.toDouble() / (1000.0 * 60.0 * 60.0 * 24.0)

        val dailyCost = counter.monthlyCost?.let { it / 30.4375 } ?: 0.0
        val moneySaved = totalDaysFraction * dailyCost

        val minutesSaved = (totalDaysFraction * (counter.dailyMinutes ?: 0)).toLong()

        SobrietyStats(
            counterId = counter.id,
            counterName = counter.name,
            timeElapsed = timeElapsed,
            totalMoneySaved = moneySaved,
            totalMinutesSaved = minutesSaved
        )
    }
}