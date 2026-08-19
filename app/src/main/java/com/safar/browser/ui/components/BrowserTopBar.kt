package com.safar.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.theme.StatusConnected
import com.safar.browser.ui.theme.StatusConnecting
import com.safar.browser.ui.theme.StatusDirect
import com.safar.browser.ui.theme.StatusError
import com.safar.browser.ui.theme.StatusPrivate

@Composable
fun BrowserTopBar(
    viewModel: MainBrowserViewModel,
    modifier: Modifier = Modifier,
    onReload: () -> Unit = {}
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeProxy by viewModel.activeProxyProfile.collectAsStateWithLifecycle()
    val proxyStatus by viewModel.proxyStatus.collectAsStateWithLifecycle()
    val proxyLatency by viewModel.proxyLatency.collectAsStateWithLifecycle()
    val autocompleteSuggestions by viewModel.autocompleteSuggestions.collectAsStateWithLifecycle()

    var isEditingUrl by remember { mutableStateOf(false) }
    var editInputText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(editInputText, isEditingUrl) {
        if (isEditingUrl) {
            viewModel.updateAutocompleteQuery(editInputText, isPrivate = activeTab?.isPrivate == true)
        } else {
            viewModel.clearAutocomplete()
        }
    }

    val statusBarPadding = max(WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), 36.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditingUrl) {
                    // Active URL Edit Mode
                    OutlinedTextField(
                        value = editInputText,
                        onValueChange = { editInputText = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("topbar_url_edit_input"),
                        singleLine = true,
                        placeholder = { 
                            Text(if (activeTab?.isPrivate == true) "🔒 Search privately or type URL" else "Search or enter URL") 
                        },
                        leadingIcon = if (activeTab?.isPrivate == true) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Private",
                                    tint = com.safar.browser.ui.theme.StatusPrivate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (editInputText.isNotBlank()) {
                                    IconButton(onClick = { editInputText = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Go,
                            autoCorrect = if (activeTab?.isPrivate == true) false else true,
                            platformImeOptions = if (activeTab?.isPrivate == true) {
                                androidx.compose.ui.text.input.PlatformImeOptions(
                                    privateImeOptions = "nm,com.google.android.inputmethod.latin.noMicrophoneKey=true,noLearning=true"
                                )
                            } else null
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                isEditingUrl = false
                                focusManager.clearFocus()
                                viewModel.clearAutocomplete()
                                if (editInputText.isNotBlank()) {
                                    viewModel.navigateTo(editInputText)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    LaunchedEffect(Unit) {
                        editInputText = if (activeTab?.isHome == true) "" else activeTab?.url ?: ""
                        focusRequester.requestFocus()
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            isEditingUrl = false
                            focusManager.clearFocus()
                            viewModel.clearAutocomplete()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel Edit"
                        )
                    }
                } else {
                    // Standard Address Bar Display
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { isEditingUrl = true }
                            .testTag("topbar_address_display"),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // SSL / Lock Icon
                            if (activeTab?.isSecure == true) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Secure Connection",
                                    tint = StatusConnected,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (activeTab?.url?.startsWith("http://") == true) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Not Secure",
                                    tint = StatusError,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "ProxyWeb3",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Domain / Title text
                            Text(
                                text = if (activeTab?.isHome == true) "Search or enter URL" else activeTab?.displayDomain ?: "",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (activeTab?.isHome == true) FontWeight.Normal else FontWeight.SemiBold
                                ),
                                color = if (activeTab?.isHome == true) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            // Private Mode Pill
                            if (activeTab?.isPrivate == true) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StatusPrivate.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Private",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = StatusPrivate
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            // Reload button if on a web page
                            if (activeTab?.isHome == false) {
                                IconButton(
                                    onClick = onReload,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reload",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Proxy Status Pill (Section 6 format)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.setSection(1) }
                            .testTag("topbar_proxy_status_badge"),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dotColor = when (proxyStatus) {
                                ProxyStatus.CONNECTED -> StatusConnected
                                ProxyStatus.CONNECTING -> StatusConnecting
                                ProxyStatus.ERROR -> StatusError
                                ProxyStatus.DIRECT -> StatusDirect
                            }

                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (proxyStatus) {
                                    ProxyStatus.CONNECTED -> {
                                        val loc = activeProxy?.locationLabel?.ifBlank { activeProxy?.name } ?: "Proxy"
                                        if (proxyLatency > 0) "$loc • ${proxyLatency}ms" else loc
                                    }
                                    ProxyStatus.CONNECTING -> "Connecting..."
                                    ProxyStatus.ERROR -> "Error"
                                    ProxyStatus.DIRECT -> "Direct"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Loading Linear Progress Bar
            AnimatedVisibility(visible = activeTab?.isLoading == true && (activeTab?.progress ?: 0) in 1..99) {
                LinearProgressIndicator(
                    progress = { (activeTab?.progress ?: 0) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }

            // Smart Autocomplete Suggestions Dropdown
            if (isEditingUrl && autocompleteSuggestions.isNotEmpty()) {
                SmartAutocompleteDropdown(
                    suggestions = autocompleteSuggestions,
                    onSelect = { suggestion ->
                        isEditingUrl = false
                        focusManager.clearFocus()
                        viewModel.onSelectSuggestion(suggestion)
                    },
                    onFillQuery = { newQuery ->
                        editInputText = newQuery
                        viewModel.updateAutocompleteQuery(newQuery, isPrivate = activeTab?.isPrivate == true)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
