package com.example.soberflow.ui.screens.counter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.domain.model.Counter
import com.example.soberflow.domain.model.Relapse
import com.example.soberflow.domain.model.SobrietyStats
import com.example.soberflow.ui.components.AddEditCounterDialog
import com.example.soberflow.ui.components.HabitItem
import com.example.soberflow.ui.components.HabitProgressBar
import com.example.soberflow.ui.components.RecordRelapseDialog
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.MintaContainer
import com.example.soberflow.ui.theme.PrimaryDeep
import com.example.soberflow.ui.theme.StreakOrangeText
import com.example.soberflow.ui.theme.StreakPeachBg
import com.example.soberflow.ui.theme.SurfaceBorder
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla principal con Navegación Centrada en Contador Activo (HU-11).
 * Incluye TopBar con selector Dropdown, reloj en tiempo real con Ticker de
 * días, horas, minutos y segundos, y estructura paginada por pestañas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterScreen(
    viewModel: CounterViewModel,
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    var showDropdownMenu by remember { mutableStateOf(false) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var counterToEdit by remember { mutableStateOf<Counter?>(null) }
    var showRelapseDialog by remember { mutableStateOf(false) }

    val activeCounter = state.selectedCounter

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                title = {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .clickable { showDropdownMenu = true }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Contador activo: ${activeCounter?.name ?: "Seleccionar contador"}. Toca para cambiar."
                                }
                        ) {
                            Text(
                                text = activeCounter?.name ?: "Sin Contadores",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "▾",
                                fontSize = 16.sp,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        DropdownMenu(
                            expanded = showDropdownMenu,
                            onDismissRequest = { showDropdownMenu = false }
                        ) {
                            state.counters.forEach { counter ->
                                val isSelected = counter.id == state.selectedCounterId
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = counter.name,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) PrimaryDeep else TextPrimary
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = EmeraldAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectCounter(counter.id)
                                        showDropdownMenu = false
                                    }
                                )
                            }

                            HorizontalDivider()

                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Añadir nuevo contador", color = EmeraldAccent, fontWeight = FontWeight.Bold)
                                    }
                                },
                                onClick = {
                                    showDropdownMenu = false
                                    counterToEdit = null
                                    showAddEditDialog = true
                                }
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Ajustes de la aplicación" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundLight)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EmeraldAccent)
                }
            } else if (activeCounter == null) {
                EmptyCountersState(
                    onAddCounterClick = {
                        counterToEdit = null
                        showAddEditDialog = true
                    }
                )
            } else {
                // Pestañas específicas del contador activo
                TabRow(
                    selectedTabIndex = state.selectedTab,
                    containerColor = BackgroundLight,
                    contentColor = PrimaryDeep,
                    divider = { HorizontalDivider(color = SurfaceBorder) }
                ) {
                    Tab(
                        selected = state.selectedTab == 0,
                        onClick = { viewModel.selectTab(0) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        text = { Text("Principal", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Timer, contentDescription = null) }
                    )
                    Tab(
                        selected = state.selectedTab == 1,
                        onClick = { viewModel.selectTab(1) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        text = { Text("Hábitos", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) }
                    )
                    Tab(
                        selected = state.selectedTab == 2,
                        onClick = { viewModel.selectTab(2) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        text = { Text("Recaídas", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.History, contentDescription = null) }
                    )
                }

                // Contenido según la pestaña seleccionada
                when (state.selectedTab) {
                    0 -> TabPrincipal(
                        activeCounter = activeCounter,
                        stats = state.activeStats,
                        onRecordRelapseClick = { showRelapseDialog = true },
                        onEditClick = {
                            counterToEdit = activeCounter
                            showAddEditDialog = true
                        },
                        onDeleteClick = {
                            viewModel.deleteCounter(activeCounter)
                        }
                    )
                    1 -> TabHabits(
                        habits = state.habits,
                        onToggleHabit = { habitId, currentStatus ->
                            viewModel.toggleHabitCompletion(habitId, currentStatus)
                        }
                    )
                    2 -> TabRelapses(
                        relapses = state.relapses,
                        onRecordRelapseClick = { showRelapseDialog = true }
                    )
                }
            }
        }

        // Diálogo de añadir/editar contador
        if (showAddEditDialog) {
            AddEditCounterDialog(
                counterToEdit = counterToEdit,
                onDismiss = {
                    showAddEditDialog = false
                    counterToEdit = null
                },
                onConfirm = { name, cost, minutes, trackingType ->
                    val editing = counterToEdit
                    if (editing != null) {
                        viewModel.updateCounter(
                            editing.copy(
                                name = name,
                                monthlyCost = cost,
                                dailyMinutes = minutes,
                                trackingType = trackingType
                            )
                        )
                    } else {
                        viewModel.addCounter(
                            name = name,
                            monthlyCost = cost,
                            dailyMinutes = minutes,
                            trackingType = trackingType
                        )
                    }
                    showAddEditDialog = false
                    counterToEdit = null
                }
            )
        }

        // Diálogo para registrar recaída
        if (showRelapseDialog && activeCounter != null) {
            RecordRelapseDialog(
                onDismiss = { showRelapseDialog = false },
                onConfirm = { trigger, note ->
                    viewModel.recordRelapse(
                        counterId = activeCounter.id,
                        trigger = trigger,
                        note = note
                    )
                    showRelapseDialog = false
                }
            )
        }
    }
}

@Composable
private fun TabPrincipal(
    activeCounter: Counter,
    stats: SobrietyStats?,
    onRecordRelapseClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val timeElapsed = stats?.timeElapsed

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Reloj Vivo en Tiempo Real (Días, Horas, Minutos, Segundos)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Reloj de sobriedad en tiempo real: ${timeElapsed?.days ?: 0} días, ${timeElapsed?.hours ?: 0} horas, ${timeElapsed?.minutes ?: 0} minutos, ${timeElapsed?.seconds ?: 0} segundos."
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryDeep),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TIEMPO EN SOBRIEDAD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                        letterSpacing = 1.4.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeBlock(value = "${timeElapsed?.days ?: 0}", label = "Días")
                        Text(":", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        TimeBlock(value = String.format(Locale.getDefault(), "%02d", timeElapsed?.hours ?: 0), label = "Horas")
                        Text(":", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        TimeBlock(value = String.format(Locale.getDefault(), "%02d", timeElapsed?.minutes ?: 0), label = "Min")
                        Text(":", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        TimeBlock(value = String.format(Locale.getDefault(), "%02d", timeElapsed?.seconds ?: 0), label = "Seg")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Ahorro monetario
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MintaContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AttachMoney, contentDescription = null, tint = PrimaryDeep)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("AHORRO TOTAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Text(
                            text = String.format(Locale.getDefault(), "€%.2f", stats?.totalMoneySaved ?: 0.0),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

                // Tiempo recuperado
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MintaContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, tint = PrimaryDeep)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TIEMPO GANADO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Text(
                            text = "${(stats?.totalMinutesSaved ?: 0) / 60} hrs",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item {
            // Botones de acción principales
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRecordRelapseClick,
                    colors = ButtonDefaults.buttonColors(containerColor = StreakPeachBg, contentColor = StreakOrangeText),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Registrar Recaída", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Editar")
                    }

                    OutlinedButton(
                        onClick = onDeleteClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun TabHabits(
    habits: List<com.example.soberflow.domain.model.Habit>,
    onToggleHabit: (Long, Boolean) -> Unit
) {
    val completedCount = habits.count { it.isCompletedToday }
    val totalCount = habits.size
    val progressFraction = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        HabitProgressBar(
            completedCount = completedCount,
            totalCount = totalCount,
            progressFraction = progressFraction
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (habits.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay hábitos de reemplazo vinculados a este contador.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = habits,
                    key = { habit -> habit.id }
                ) { habit ->
                    HabitItem(
                        habit = habit,
                        onToggleCompletion = onToggleHabit
                    )
                }
            }
        }
    }
}

@Composable
private fun TabRelapses(
    relapses: List<Relapse>,
    onRecordRelapseClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Historial (${relapses.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Button(
                onClick = onRecordRelapseClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeep),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Registrar")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (relapses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "¡Excelente! No hay recaídas registradas para este contador.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = relapses,
                    key = { relapse -> relapse.id }
                ) { relapse ->
                    RelapseItemCard(relapse = relapse)
                }
            }
        }
    }
}

@Composable
private fun RelapseItemCard(relapse: Relapse) {
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val formattedDate = dateFormat.format(Date(relapse.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Text(
                    text = "Detonante: ${relapse.trigger}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StreakOrangeText
                )
            }

            if (relapse.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = relapse.note,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun EmptyCountersState(onAddCounterClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "No tienes ningún contador de sobriedad.",
                color = TextSecondary,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAddCounterClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeep),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Crear primer contador")
            }
        }
    }
}
