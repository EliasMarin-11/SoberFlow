package com.example.soberflow.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soberflow.ui.theme.BackgroundLight
import com.example.soberflow.ui.theme.EmeraldAccent
import com.example.soberflow.ui.theme.MintaContainer
import com.example.soberflow.ui.theme.PrimaryDeep
import com.example.soberflow.ui.theme.TextPrimary
import com.example.soberflow.ui.theme.TextSecondary

/**
 * Pantalla interactiva del asistente de onboarding (FTUE).
 * Proporciona un flujo de 4 pasos con diseño moderno Material 3 y accesibilidad WCAG 2.1 AA.
 */
@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onReasonChanged: (String) -> Unit,
    onCounterNameChanged: (String) -> Unit,
    onMonthlyCostChanged: (String) -> Unit,
    onDailyMinutesChanged: (String) -> Unit,
    onHabitToggled: (String) -> Unit,
    onCustomHabitInputChanged: (String) -> Unit,
    onAddCustomHabit: () -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundLight
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = EmeraldAccent,
                    modifier = Modifier.semantics {
                        contentDescription = "Guardando tu configuración inicial"
                    }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp)
            ) {
                // Barra de progreso superior
                OnboardingProgressBar(currentStep = uiState.currentStep)

                Spacer(modifier = Modifier.height(16.dp))

                // Contenido dinámico según el paso actual
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                ) {
                    when (uiState.currentStep) {
                        0 -> StepReason(
                            reason = uiState.reason,
                            onReasonChanged = onReasonChanged
                        )
                        1 -> StepCounter(
                            counterName = uiState.counterName,
                            onCounterNameChanged = onCounterNameChanged
                        )
                        2 -> StepImpact(
                            monthlyCostStr = uiState.monthlyCostStr,
                            dailyMinutesStr = uiState.dailyMinutesStr,
                            onMonthlyCostChanged = onMonthlyCostChanged,
                            onDailyMinutesChanged = onDailyMinutesChanged
                        )
                        3 -> StepHabits(
                            selectedHabits = uiState.selectedHabits,
                            availableHabits = uiState.availableHabits,
                            customHabitInput = uiState.customHabitInput,
                            onHabitToggled = onHabitToggled,
                            onCustomHabitInputChanged = onCustomHabitInputChanged,
                            onAddCustomHabit = onAddCustomHabit
                        )
                    }

                    if (uiState.errorMessage != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.semantics {
                                contentDescription = "Error de validación: ${uiState.errorMessage}"
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Barra de navegación inferior
                OnboardingFooterNav(
                    currentStep = uiState.currentStep,
                    onPreviousStep = onPreviousStep,
                    onNextStep = onNextStep,
                    onFinishOnboarding = onFinishOnboarding
                )
            }
        }
    }
}

@Composable
private fun OnboardingProgressBar(currentStep: Int) {
    val progress = (currentStep + 1) / 4f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PASO ${currentStep + 1} DE 4",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "${((progress) * 100).toInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .semantics {
                    contentDescription = "Progreso del asistente: paso ${currentStep + 1} de 4"
                },
            color = PrimaryDeep,
            trackColor = MintaContainer
        )
    }
}

@Composable
private fun StepReason(
    reason: String,
    onReasonChanged: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "¡Bienvenido a SoberFlow!",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "¿Cuál es tu principal motivo o propósito personal para iniciar este cambio?",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = reason,
            onValueChange = onReasonChanged,
            label = { Text("Tu motivo personal") },
            placeholder = { Text("Ej. Quiero recuperar mi salud, ahorrar dinero y estar presente para mi familia.") },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 120.dp),
            maxLines = 4
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Sugerencias rápidas:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        val presetReasons = listOf(
            "Recuperar mi salud física y mental",
            "Ahorrar dinero para metas importantes",
            "Tener más tiempo libre y productividad",
            "Estar 100% presente para mi familia"
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presetReasons.forEach { preset ->
                Card(
                    onClick = { onReasonChanged(preset) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preset,
                        fontSize = 13.sp,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepCounter(
    counterName: String,
    onCounterNameChanged: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Tu Primer Contador",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "¿Qué hábito o adicción deseas superar?",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = counterName,
            onValueChange = onCounterNameChanged,
            label = { Text("Nombre del contador") },
            placeholder = { Text("Ej. Alcohol, Tabaco, Vapeo, Redes Sociales") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "O elige uno de los presets:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        val presetCounters = listOf("Alcohol", "Tabaco / Vapeo", "Azúcar", "Redes Sociales", "Juegos de Azar", "Cafeína")

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presetCounters.forEach { preset ->
                FilterChip(
                    selected = counterName == preset,
                    onClick = { onCounterNameChanged(preset) },
                    label = { Text(preset) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryDeep,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
private fun StepImpact(
    monthlyCostStr: String,
    dailyMinutesStr: String,
    onMonthlyCostChanged: (String) -> Unit,
    onDailyMinutesChanged: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Impacto en tu Vida",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Estima el gasto mensual y el tiempo diario invertido para calcular tus ahorros en el tiempo.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = monthlyCostStr,
            onValueChange = onMonthlyCostChanged,
            label = { Text("Gasto mensual estimado (moneda local)") },
            placeholder = { Text("Ej. 150.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = dailyMinutesStr,
            onValueChange = onDailyMinutesChanged,
            label = { Text("Minutos al día invertidos (estimado)") },
            placeholder = { Text("Ej. 45") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepHabits(
    selectedHabits: List<String>,
    availableHabits: List<String>,
    customHabitInput: String,
    onHabitToggled: (String) -> Unit,
    onCustomHabitInputChanged: (String) -> Unit,
    onAddCustomHabit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Hábitos de Reemplazo",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Elige actividades saludables para realizar cuando sientas el impulso o ganas de recaer.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableHabits.forEach { habit ->
                val isSelected = selectedHabits.contains(habit)
                FilterChip(
                    selected = isSelected,
                    onClick = { onHabitToggled(habit) },
                    label = { Text(habit) },
                    leadingIcon = if (isSelected) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryDeep,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Añadir hábito personalizado:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = customHabitInput,
                onValueChange = onCustomHabitInputChanged,
                placeholder = { Text("Ej. Tocar la guitarra") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAddCustomHabit,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Añadir hábito")
            }
        }
    }
}

@Composable
private fun OnboardingFooterNav(
    currentStep: Int,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currentStep > 0) {
            TextButton(
                onClick = onPreviousStep,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Anterior")
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }

        if (currentStep < 3) {
            Button(
                onClick = onNextStep,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeep),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Siguiente")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null)
            }
        } else {
            Button(
                onClick = onFinishOnboarding,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeep),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Finalizar y Comenzar")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenStep0Preview() {
    MaterialTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 0),
            onReasonChanged = {},
            onCounterNameChanged = {},
            onMonthlyCostChanged = {},
            onDailyMinutesChanged = {},
            onHabitToggled = {},
            onCustomHabitInputChanged = {},
            onAddCustomHabit = {},
            onNextStep = {},
            onPreviousStep = {},
            onFinishOnboarding = {}
        )
    }
}
