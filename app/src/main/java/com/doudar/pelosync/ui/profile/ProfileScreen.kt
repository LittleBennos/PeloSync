package com.doudar.pelosync.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doudar.pelosync.data.FitnessLevel
import com.doudar.pelosync.data.Gender
import com.doudar.pelosync.data.Units

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val profile by viewModel.profile.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Profile",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Weight
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Weight", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                var weightText by remember(profile.weightKg) {
                    mutableStateOf(
                        if (profile.units == Units.METRIC)
                            profile.weightKg.toInt().toString()
                        else
                            profile.weightLbs.toInt().toString()
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { value ->
                            weightText = value
                            value.toFloatOrNull()?.let { weight ->
                                val weightKg = if (profile.units == Units.IMPERIAL) {
                                    weight / 2.20462f
                                } else weight
                                viewModel.updateWeight(weightKg)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (profile.units == Units.METRIC) "kg" else "lbs")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Age
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Age", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { value ->
                            ageText = value
                            value.toIntOrNull()?.let { viewModel.updateAge(it) }
                        },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("years")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Gender
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Gender", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { gender ->
                        FilterChip(
                            selected = profile.gender == gender,
                            onClick = { viewModel.updateGender(gender) },
                            label = { Text(gender.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Fitness Level
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Fitness Level", fontWeight = FontWeight.Medium)
                Text(
                    "Affects calorie calculation accuracy",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FitnessLevel.entries.forEach { level ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = profile.fitnessLevel == level,
                                onClick = { viewModel.updateFitnessLevel(level) }
                            )
                            Text(level.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Units
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Units", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Units.entries.forEach { unit ->
                        FilterChip(
                            selected = profile.units == unit,
                            onClick = { viewModel.updateUnits(unit) },
                            label = {
                                Text(
                                    when (unit) {
                                        Units.METRIC -> "Metric (km, kg)"
                                        Units.IMPERIAL -> "Imperial (mi, lbs)"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Efficiency info
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Calorie Calculation", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Efficiency factor: ${String.format("%.0f", profile.efficiencyFactor * 100)}%",
                    fontSize = 14.sp
                )
                Text(
                    "Higher fitness = more efficient = fewer calories burned per watt",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                )
            }
        }
    }
}
