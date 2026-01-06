package com.doudar.pelosync.ui.workout

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doudar.pelosync.data.BikeMetrics
import com.doudar.pelosync.workout.WorkoutStats

@Composable
fun WorkoutScreen(viewModel: WorkoutViewModel = viewModel()) {
    val metrics by viewModel.metrics.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val isWorkoutActive by viewModel.isWorkoutActive.collectAsState()
    val workoutStats by viewModel.workoutStats.collectAsState()
    val error by viewModel.error.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with connection status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Workout",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            // Workout status indicator
            Surface(
                color = if (isWorkoutActive)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (isWorkoutActive) "ACTIVE" else "IDLE",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = if (isWorkoutActive)
                        MaterialTheme.colorScheme.onPrimary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        error?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Duration and Calories (prominent)
        if (isWorkoutActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LargeMetricDisplay(
                    label = "Duration",
                    value = workoutStats.durationFormatted,
                    unit = ""
                )
                LargeMetricDisplay(
                    label = "Calories",
                    value = String.format("%.0f", workoutStats.calories),
                    unit = "kcal"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Live metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MetricCard(
                label = "Power",
                value = "${metrics.power}",
                unit = "W",
                highlight = metrics.power > 0
            )
            MetricCard(
                label = "Cadence",
                value = "${metrics.cadence}",
                unit = "RPM",
                highlight = metrics.cadence > 0
            )
            MetricCard(
                label = "Resistance",
                value = "${metrics.resistance}",
                unit = "%",
                highlight = false
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Speed
        MetricCard(
            label = "Speed",
            value = String.format("%.1f", metrics.speed),
            unit = "km/h",
            highlight = metrics.speed > 0,
            modifier = Modifier.width(140.dp)
        )

        // Workout stats (when active)
        if (isWorkoutActive && workoutStats.avgPower > 0) {
            Spacer(modifier = Modifier.height(24.dp))

            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Workout Stats", fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem("Avg Power", "${workoutStats.avgPower} W")
                        StatItem("Max Power", "${workoutStats.maxPower} W")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem("Avg Cadence", "${workoutStats.avgCadence} RPM")
                        StatItem("Distance", String.format("%.2f km", workoutStats.distanceKm))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Control buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isConnected) {
                Button(
                    onClick = { viewModel.connect() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Connect")
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.disconnect() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Disconnect")
                }

                if (isWorkoutActive) {
                    Button(
                        onClick = { viewModel.endWorkout() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("End Workout")
                    }
                } else {
                    Button(
                        onClick = { viewModel.startWorkout() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start Workout")
                    }
                }
            }
        }
    }
}

@Composable
fun LargeMetricDisplay(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (unit.isNotEmpty()) {
            Text(
                text = unit,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    unit: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.padding(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = if (highlight)
                    MaterialTheme.colorScheme.onPrimaryContainer
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = unit,
                fontSize = 12.sp,
                color = if (highlight)
                    MaterialTheme.colorScheme.onPrimaryContainer
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
