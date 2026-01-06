package com.doudar.pelosync.ui.settings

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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doudar.pelosync.mqtt.MqttClientManager.ConnectionState

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val lastError by viewModel.lastError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Connection Status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (connectionState) {
                    ConnectionState.CONNECTED -> MaterialTheme.colorScheme.primaryContainer
                    ConnectionState.CONNECTING, ConnectionState.RECONNECTING ->
                        MaterialTheme.colorScheme.secondaryContainer
                    ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("MQTT Status", fontWeight = FontWeight.Medium)
                        Text(
                            text = when (connectionState) {
                                ConnectionState.CONNECTED -> "Connected"
                                ConnectionState.CONNECTING -> "Connecting..."
                                ConnectionState.RECONNECTING -> "Reconnecting..."
                                ConnectionState.DISCONNECTED -> "Disconnected"
                            },
                            fontSize = 14.sp
                        )
                    }

                    if (connectionState == ConnectionState.CONNECTED) {
                        OutlinedButton(onClick = { viewModel.disconnect() }) {
                            Text("Disconnect")
                        }
                    } else if (connectionState == ConnectionState.DISCONNECTED) {
                        Button(
                            onClick = { viewModel.connect() },
                            enabled = settings.isConfigured
                        ) {
                            Text("Connect")
                        }
                    }
                }

                lastError?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // MQTT Broker Settings
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("MQTT Broker", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(12.dp))

                var address by remember(settings.brokerAddress) {
                    mutableStateOf(settings.brokerAddress)
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        viewModel.updateBrokerAddress(it)
                    },
                    label = { Text("Broker Address") },
                    placeholder = { Text("192.168.1.100") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                var port by remember(settings.brokerPort) {
                    mutableStateOf(settings.brokerPort.toString())
                }
                OutlinedTextField(
                    value = port,
                    onValueChange = {
                        port = it
                        it.toIntOrNull()?.let { p -> viewModel.updateBrokerPort(p) }
                    },
                    label = { Text("Port") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use TLS/SSL")
                    Switch(
                        checked = settings.useTls,
                        onCheckedChange = { viewModel.updateUseTls(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Authentication
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Authentication", fontWeight = FontWeight.Medium)
                Text(
                    "Leave blank if not required",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                var username by remember(settings.username) { mutableStateOf(settings.username) }
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        viewModel.updateUsername(it)
                    },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                var password by remember(settings.password) { mutableStateOf(settings.password) }
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        viewModel.updatePassword(it)
                    },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Topics
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Topics", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(12.dp))

                var baseTopic by remember(settings.baseTopic) { mutableStateOf(settings.baseTopic) }
                OutlinedTextField(
                    value = baseTopic,
                    onValueChange = {
                        baseTopic = it
                        viewModel.updateBaseTopic(it)
                    },
                    label = { Text("Base Topic") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                var deviceId by remember(settings.deviceId) { mutableStateOf(settings.deviceId) }
                OutlinedTextField(
                    value = deviceId,
                    onValueChange = {
                        deviceId = it
                        viewModel.updateDeviceId(it)
                    },
                    label = { Text("Device ID") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Example: ${settings.baseTopic}/${settings.deviceId}/power",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Home Assistant
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Home Assistant", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Discovery")
                    Switch(
                        checked = settings.haDiscoveryEnabled,
                        onCheckedChange = { viewModel.updateHaDiscoveryEnabled(it) }
                    )
                }

                if (settings.haDiscoveryEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))

                    var prefix by remember(settings.haDiscoveryPrefix) {
                        mutableStateOf(settings.haDiscoveryPrefix)
                    }
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = {
                            prefix = it
                            viewModel.updateHaDiscoveryPrefix(it)
                        },
                        label = { Text("Discovery Prefix") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.sendDiscoveryConfig() },
                        enabled = connectionState == ConnectionState.CONNECTED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Discovery Config")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Service Control
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Background Service", fontWeight = FontWeight.Medium)
                Text(
                    "Runs in background to continuously sync data",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                val isServiceRunning by viewModel.isServiceRunning.collectAsState()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.startService() },
                        enabled = !isServiceRunning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start")
                    }
                    OutlinedButton(
                        onClick = { viewModel.stopService() },
                        enabled = isServiceRunning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Stop")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Start on boot")
                    Switch(
                        checked = settings.autoConnect,
                        onCheckedChange = { viewModel.updateAutoConnect(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "PeloSync v1.0.0",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
