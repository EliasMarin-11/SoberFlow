package com.example.soberflow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Diálogo modal para registrar una recaída en el contador seleccionado.
 */
@Composable
fun RecordRelapseDialog(
    onDismiss: () -> Unit,
    onConfirm: (trigger: String, note: String) -> Unit
) {
    var trigger by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Registrar recaída",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Al registrar la recaída, la fecha de inicio de este contador se reiniciará al momento actual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = {
                        Text("Motivo / Desencadenante (ej. Estrés, Ansiedad)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = {
                        Text("Notas de reflexión (opcional)")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trigger.isNotBlank()) {
                        onConfirm(trigger.trim(), note.trim())
                    }
                },
                enabled = trigger.isNotBlank()
            ) {
                Text("Registrar y reiniciar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}