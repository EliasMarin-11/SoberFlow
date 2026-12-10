package com.example.soberflow.ui.screens.counter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.ui.components.AddEditCounterDialog
import com.example.soberflow.ui.components.CounterItem
import com.example.soberflow.ui.components.RecordRelapseDialog
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Pantalla principal para la gestión de contadores de sobriedad y registro de recaídas.
 */
@Composable
fun CounterScreen(
    viewModel: CounterViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var counterToEdit by remember { mutableStateOf<Counter?>(null) }
    var counterToRecordRelapse by remember { mutableStateOf<Counter?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundLight,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    counterToEdit = null
                    showAddDialog = true
                },
                containerColor = EmeraldAccent,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Añadir nuevo contador"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "SOBRIETY TRACKERS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.2.sp
            )

            Text(
                text = "Mis Contadores",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldAccent)
                    }
                }

                state.counters.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se ha creado ningún contador aún.",
                            color = TextSecondary,
                            fontSize = 15.sp
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(
                            items = state.counters,
                            key = { counter -> counter.id }
                        ) { counter ->
                            CounterItem(
                                counter = counter,
                                onEdit = { selectedCounter ->
                                    counterToEdit = selectedCounter
                                    showAddDialog = true
                                },
                                onDelete = { selectedCounter ->
                                    viewModel.deleteCounter(selectedCounter)
                                },
                                onRecordRelapse = { selectedCounter ->
                                    counterToRecordRelapse = selectedCounter
                                }
                            )
                        }
                    }
                }
            }
        }

        // Diálogo para añadir / editar contador
        if (showAddDialog) {
            AddEditCounterDialog(
                counterToEdit = counterToEdit,
                onDismiss = {
                    showAddDialog = false
                    counterToEdit = null
                },
                onConfirm = { name, cost, minutes, trackingType ->
                    val editing = counterToEdit

                    if (editing != null) {
                        val updated = editing.copy(
                            name = name,
                            monthlyCost = cost,
                            dailyMinutes = minutes,
                            trackingType = trackingType
                        )
                        viewModel.updateCounter(updated)
                    } else {
                        viewModel.addCounter(
                            name = name,
                            monthlyCost = cost,
                            dailyMinutes = minutes,
                            trackingType = trackingType
                        )
                    }

                    showAddDialog = false
                    counterToEdit = null
                }
            )
        }

        // Diálogo modal para registrar recaída
        counterToRecordRelapse?.let { counter ->
            RecordRelapseDialog(
                onDismiss = {
                    counterToRecordRelapse = null
                },
                onConfirm = { trigger, note ->
                    viewModel.recordRelapse(
                        counterId = counter.id,
                        trigger = trigger,
                        note = note
                    )
                    counterToRecordRelapse = null
                }
            )
        }
    }
}