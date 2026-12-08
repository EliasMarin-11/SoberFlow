package com.example.soberflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.SobrietyStats
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SobrietyStatsCard(
    stats: SobrietyStats,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stats.counterName.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent,
                letterSpacing = 1.4.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                TimeUnitDisplay(value = stats.timeElapsed.days, label = "DAYS")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.hours, label = "HRS")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.minutes, label = "MIN")
                TimerSeparator()
                TimeUnitDisplay(value = stats.timeElapsed.seconds, label = "SEC")
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val formattedMoney = String.format(Locale.getDefault(), "%.2f €", stats.totalMoneySaved)
                SavingsChip(
                    label = "Saved",
                    value = formattedMoney,
                    backgroundColor = EmeraldAccent.copy(alpha = 0.1f),
                    contentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )

                val hoursSaved = stats.totalMinutesSaved / 60
                val minsSaved = stats.totalMinutesSaved % 60
                val timeSavedText = if (hoursSaved > 0) "${hoursSaved}h ${minsSaved}m" else "${minsSaved}m"
                SavingsChip(
                    label = "Time Gained",
                    value = timeSavedText,
                    backgroundColor = Color(0xFFF0F4F8),
                    contentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimeUnitDisplay(value: Long, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = String.format(Locale.getDefault(), "%02d", value),
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )
    }
}

@Composable
private fun TimerSeparator() {
    Text(
        text = ":",
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp)
    )
}

@Composable
private fun SavingsChip(
    label: String,
    value: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(backgroundColor, shape = RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}