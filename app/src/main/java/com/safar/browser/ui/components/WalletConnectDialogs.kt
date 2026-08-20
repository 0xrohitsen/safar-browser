package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.wallet.ExternalRequest
import com.safar.browser.data.wallet.ExternalRequestType
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.theme.StatusConnecting

// 1. Web3 Wallet & External App Confirmation Dialog (Sections 19, 20, 21, 22, 23)
@Composable
fun ExternalRequestDialog(
    request: ExternalRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isWallet = request.type == ExternalRequestType.METAMASK ||
            request.type == ExternalRequestType.RABBY ||
            request.type == ExternalRequestType.WALLET_CONNECT ||
            request.type == ExternalRequestType.GENERIC_WALLET

    val isBrowser = request.type == ExternalRequestType.EXTERNAL_BROWSER

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("external_request_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isWallet) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isWallet -> Icons.Default.AccountBalanceWallet
                            isBrowser -> Icons.Default.OpenInBrowser
                            else -> Icons.AutoMirrored.Filled.OpenInNew
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when {
                        isWallet -> "Connect Wallet"
                        isBrowser -> "Leave Safar Browser?"
                        else -> "External App Request"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column {
                if (isWallet) {
                    Text(
                        text = "A dApp wants to open ${request.appName}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You will be prompted to approve the connection or transaction inside your wallet app. The browser will restore your session when you return.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (isBrowser) {
                    Text(
                        text = "This link wants to open an external web browser.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Target: ${request.targetUri.host ?: request.targetUri}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "This website is trying to open an external application:\n${request.appName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("external_request_continue_button")
            ) {
                Text(if (isBrowser) "Continue" else "Continue")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("external_request_cancel_button")
            ) {
                Text(if (isBrowser) "Stay Here" else "Cancel")
            }
        }
    )
}

// 2. Proxy Disconnect Confirmation Dialog (Section 14)
@Composable
fun ProxyDisconnectConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("proxy_disconnect_dialog"),
        title = { Text("Disconnect Proxy?", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Your browser will return to a direct network connection.\nAll active tabs will route directly without proxy tunneling."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_disconnect_button")
            ) {
                Text("Disconnect")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_disconnect_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

// 3. Proxy Switch Confirmation Dialog (Section 15)
@Composable
fun ProxySwitchConfirmDialog(
    currentProxyName: String,
    newProxy: ProxyProfile,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("proxy_switch_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Switch Proxy?", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text(text = "Your active browser connection will change:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Current: $currentProxyName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "New: ${newProxy.name} (${newProxy.type.name})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_switch_button")
            ) {
                Text("Switch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
