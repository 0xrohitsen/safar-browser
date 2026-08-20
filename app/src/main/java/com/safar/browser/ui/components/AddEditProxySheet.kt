package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.data.local.SecurityCryptoHelper
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyType
import com.safar.browser.data.proxy.ProxyTester
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.theme.StatusConnected
import com.safar.browser.ui.theme.StatusError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProxySheet(
    viewModel: MainBrowserViewModel,
    editingProxy: ProxyProfile?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isTesting by viewModel.isTestingProxy.collectAsStateWithLifecycle()
    val testResult by viewModel.proxyTestResult.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf(editingProxy?.name ?: "") }
    var type by remember { mutableStateOf(editingProxy?.type ?: ProxyType.SOCKS5) }
    var host by remember { mutableStateOf(editingProxy?.host ?: "") }
    var portText by remember { mutableStateOf(editingProxy?.port?.toString() ?: "1080") }
    var username by remember { mutableStateOf(editingProxy?.username ?: "") }
    var password by remember {
        mutableStateOf(
            if (editingProxy != null) SecurityCryptoHelper.decrypt(editingProxy.encryptedPassword) else ""
        )
    }
    var location by remember { mutableStateOf(editingProxy?.locationLabel ?: "") }
    var notes by remember { mutableStateOf(editingProxy?.notes ?: "") }

    var passwordVisible by remember { mutableStateOf(false) }
    var typeDropdownOpen by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Auto-update Proxy Name and Location when test completes with detected Geo/Provider
    LaunchedEffect(testResult) {
        val res = testResult
        if (res != null && res.isReachable) {
            if (res.suggestedName.isNotBlank()) {
                name = res.suggestedName
            }
            if (res.suggestedLocation.isNotBlank()) {
                location = res.suggestedLocation
            }
        }
    }

    LaunchedEffect(type) {
        if (editingProxy == null) {
            portText = when (type) {
                ProxyType.SOCKS5 -> "1080"
                ProxyType.HTTP -> "8080"
                ProxyType.HTTPS -> "443"
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("add_edit_proxy_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Title & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingProxy != null) "Edit Proxy" else "Add Proxy",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Proxy Name Field
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Proxy Name *") },
                placeholder = { Text("e.g. Singapore VPS") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Proxy Type Selector
            Box {
                OutlinedTextField(
                    value = type.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Proxy Type") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { typeDropdownOpen = true }
                        .testTag("proxy_type_dropdown"),
                    trailingIcon = {
                        Text(
                            "▼",
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable { typeDropdownOpen = true }
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                DropdownMenu(
                    expanded = typeDropdownOpen,
                    onDismissRequest = { typeDropdownOpen = false }
                ) {
                    ProxyType.values().forEach { pType ->
                        DropdownMenuItem(
                            text = { Text(pType.name) },
                            onClick = {
                                type = pType
                                typeDropdownOpen = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Host and Port Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                        validationError = null
                        if (editingProxy == null && (name.isBlank() || name.endsWith(" Proxy") || name.startsWith("Proxy "))) {
                            val detected = ProxyTester.detectProviderName(it)
                            if (detected != "Proxy Node") {
                                name = "$detected Proxy"
                                if (location.isBlank() || location.endsWith(" Node")) {
                                    location = "$detected Node"
                                }
                            }
                        }
                    },
                    label = { Text("Host / IP *") },
                    placeholder = { Text("1.2.3.4 or domain") },
                    modifier = Modifier
                        .weight(2f)
                        .testTag("proxy_host_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = portText,
                    onValueChange = {
                        portText = it
                        validationError = null
                    },
                    label = { Text("Port *") },
                    placeholder = { Text("1080") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("proxy_port_input"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Username
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username (Optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_username_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Password
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (Optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_password_input"),
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle password visibility"
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Location label
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location Label (Optional)") },
                placeholder = { Text("e.g. Frankfurt, Germany") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_location_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Validation error banner
            if (validationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Connection Test Section (Section 16 format)
            if (testResult != null) {
                val res = testResult!!
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_test_result_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.isReachable) StatusConnected.copy(alpha = 0.1f) else StatusError.copy(alpha = 0.1f)
                    ),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (res.isReachable) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (res.isReachable) StatusConnected else StatusError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (res.isReachable) "Connection Test Successful" else "Connection Test Failed",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (res.isReachable) StatusConnected else StatusError
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (res.isReachable) "✓ Server reachable\n✓ Authentication OK\n✓ Internet accessible" else "✗ Server unreachable or timed out",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (res.latencyMs > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Latency: ${res.latencyMs} ms",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        if (res.publicIp.isNotBlank()) {
                            Text(
                                text = "Public IP: ${res.publicIp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (res.suggestedName.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Auto-detected: ${res.suggestedName}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = StatusConnected
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Test Connection Button
            OutlinedButton(
                onClick = {
                    val portInt = portText.toIntOrNull() ?: 1080
                    val tempProfile = ProxyProfile(
                        name = name.ifBlank { "Test Proxy" },
                        type = type,
                        host = host.ifBlank { "127.0.0.1" },
                        port = portInt,
                        username = username,
                        encryptedPassword = SecurityCryptoHelper.encrypt(password)
                    )
                    viewModel.testProxyConnection(tempProfile)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_proxy_button"),
                shape = RoundedCornerShape(12.dp),
                enabled = !isTesting && host.isNotBlank()
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Testing Connection...")
                } else {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Connection")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Button(
                onClick = {
                    val portInt = portText.toIntOrNull()
                    if (name.isBlank()) {
                        validationError = "Proxy name is required."
                        return@Button
                    }
                    if (host.isBlank()) {
                        validationError = "Host / IP address is required."
                        return@Button
                    }
                    if (portInt == null || portInt !in 1..65535) {
                        validationError = "Please enter a valid port between 1 and 65535."
                        return@Button
                    }

                    viewModel.saveProxy(
                        name = name.trim(),
                        type = type,
                        host = host.trim(),
                        port = portInt,
                        username = username.trim(),
                        passwordPlain = password,
                        location = location.trim(),
                        notes = notes.trim()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_proxy_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (editingProxy != null) "Save Changes" else "Save Proxy")
            }

            if (editingProxy != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_proxy_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete Proxy")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Delete Confirmation Dialog (Section 11)
    if (showDeleteConfirmDialog && editingProxy != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Proxy?") },
            text = { Text("Are you sure you want to delete '${editingProxy.name}'? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteProxy(editingProxy)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
