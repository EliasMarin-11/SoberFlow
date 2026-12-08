package com.example.soberflow.domain.model

data class TimeElapsed(
    val days: Long = 0L,
    val hours: Long = 0L,
    val minutes: Long = 0L,
    val seconds: Long = 0L
)

data class SobrietyStats(
    val counterId: Long = 0L,
    val counterName: String = "",
    val timeElapsed: TimeElapsed = TimeElapsed(),
    val totalMoneySaved: Double = 0.0,
    val totalMinutesSaved: Long = 0L
)