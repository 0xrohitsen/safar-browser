package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safar.browser.data.model.QuickShortcut

val shortcutColors = listOf(
    0xFF4285F4, // Google Blue
    0xFFEA4335, // Google Red
    0xFFFBBC05, // Google Yellow
    0xFF34A853, // Google Green
    0xFF3861FB, // CMC Blue
    0xFFFF007A, // Uniswap Pink
    0xFF2081E2, // OpenSea Blue
    0xFF627EEA, // Ethereum Purple
    0xFF00B4D8, // Cyan
    0xFF8B5CF6  // Violet
)

@Composable
fun AddEditShortcutDialog(
    shortcut: QuickShortcut?,
    onSave: (title: String, url: String, category: String, colorHex: Long) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(shortcut?.title ?: "") }
    var url by remember { mutableStateOf(shortcut?.url ?: "https://") }
    var selectedColor by remember { mutableStateOf(shortcut?.colorHex ?: 0xFF4285F4) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var urlError by remember { mutableStateOf<String?>(null) }

    val previewLetter = if (title.isNotBlank()) title.take(2).uppercase() else "W"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (shortcut != null) "Edit Shortcut" else "Add Shortcut",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (shortcut != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(shortcut.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Shortcut",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Live Icon Preview
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(selectedColor).copy(alpha = 0.18f))
                        .border(1.5.dp, Color(selectedColor), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewLetter,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = Color(selectedColor)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Google, YouTube") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth().testTag("shortcut_name_input")
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        urlError = null
                    },
                    label = { Text("URL") },
                    placeholder = { Text("https://google.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    isError = urlError != null,
                    supportingText = urlError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth().testTag("shortcut_url_input")
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Icon Color",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        shortcutColors.take(6).forEach { colorLong ->
                            val isSelected = selectedColor == colorLong
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorLong))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = colorLong }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    var cleanUrl = url.trim()

                    if (cleanTitle.isBlank()) {
                        titleError = "Please enter a name"
                        return@Button
                    }
                    if (cleanUrl.isBlank() || cleanUrl == "https://") {
                        urlError = "Please enter a URL"
                        return@Button
                    }
                    if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                        cleanUrl = "https://$cleanUrl"
                    }

                    onSave(cleanTitle, cleanUrl, "Web", selectedColor)
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_shortcut_button")
            ) {
                Text(if (shortcut != null) "Save" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
