package com.safar.browser.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.safar.browser.ui.MainBrowserViewModel

@Composable
fun ProxyImportDialog(
    viewModel: MainBrowserViewModel,
    onDismiss: () -> Unit
) {
    var importText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("import_proxy_dialog"),
        title = { Text("Import Proxy Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Paste a proxy URI or configuration string.\nSupported formats:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• socks5://username:password@host:port\n• http://host:port\n• host:port:username:password\n• proxyweb3://...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = {
                        importText = it
                        errorMsg = null
                    },
                    placeholder = { Text("socks5://1.2.3.4:1080") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_proxy_text_input"),
                    shape = RoundedCornerShape(10.dp),
                    minLines = 2,
                    maxLines = 4
                )
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (importText.isBlank()) {
                        errorMsg = "Please paste proxy configuration string"
                        return@Button
                    }
                    viewModel.importProxyFromText(importText)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("submit_import_proxy_button")
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
