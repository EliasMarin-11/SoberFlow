package com.example.soberflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.data.local.entity.TrackingType
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

@Composable
fun AddEditCounterDialog(
    counterToEdit: Counter? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, monthlyCost: Double?, dailyMinutes: Int?, trackingType: TrackingType) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(counterToEdit?.name ?: "") }
    var monthlyCostStr by remember { mutableStateOf(counterToEdit?.monthlyCost?.toString() ?: "") }
    var dailyMinutesStr by remember { mutableStateOf(counterToEdit?.dailyMinutes?.toString() ?: "") }
    var isError by remember { mutableStateOf(false) }

    val isEditing = counterToEdit != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Edit Counter" else "New Sobriety Counter",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isEditing) "Update counter details below." else "Set up a new sobriety counter.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (isError && it.isNotBlank()) isError = false
                    },
                    label = { Text("Counter Name *") },
                    placeholder = { Text("e.g., Alcohol Free") },
                    isError = isError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )
                if (isError) {
                    Text(
                        text = "Name cannot be empty",
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = monthlyCostStr,
                    onValueChange = { monthlyCostStr = it },
                    label = { Text("Estimated Monthly Savings ($)") },
                    placeholder = { Text("e.g., 150.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = dailyMinutesStr,
                    onValueChange = { dailyMinutesStr = it },
                    label = { Text("Daily Minutes Saved") },
                    placeholder = { Text("e.g., 60") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        focusedLabelColor = EmeraldAccent
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val cost = monthlyCostStr.toDoubleOrNull()
                        val minutes = dailyMinutesStr.toIntOrNull()
                        onConfirm(name.trim(), cost, minutes, TrackingType.BOTH)
                    } else {
                        isError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isEditing) "Update" else "Save Counter",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        modifier = modifier
    )
}
