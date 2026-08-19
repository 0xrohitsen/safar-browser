package com.safar.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safar.browser.data.model.SearchSuggestion
import com.safar.browser.data.model.SuggestionType

@Composable
fun SmartAutocompleteDropdown(
    suggestions: List<SearchSuggestion>,
    onSelect: (SearchSuggestion) -> Unit,
    onFillQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = suggestions.isNotEmpty(),
        enter = fadeIn() + slideInVertically(initialOffsetY = { -15 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -15 }),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
            tonalElevation = 8.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                suggestions.forEach { suggestion ->
                    SuggestionRow(
                        suggestion = suggestion,
                        onSelect = { onSelect(suggestion) },
                        onFillQuery = { onFillQuery(suggestion.text) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: SearchSuggestion,
    onSelect: () -> Unit,
    onFillQuery: () -> Unit
) {
    val (icon, iconTint, badgeBg) = when (suggestion.type) {
        SuggestionType.HISTORY -> Triple(
            Icons.Default.History,
            Color(0xFF60A5FA), // Soft Blue
            Color(0xFF1E3A8A).copy(alpha = 0.35f)
        )
        SuggestionType.BOOKMARK -> Triple(
            Icons.Default.Star,
            Color(0xFFFBBF24), // Amber Gold
            Color(0xFF78350F).copy(alpha = 0.35f)
        )
        SuggestionType.POPULAR -> Triple(
            Icons.Default.Public,
            Color(0xFF34D399), // Emerald
            Color(0xFF064E3B).copy(alpha = 0.35f)
        )
        SuggestionType.DIRECT_URL -> Triple(
            Icons.Default.Language,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        )
        SuggestionType.SEARCH_QUERY -> Triple(
            Icons.Default.Search,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("autocomplete_suggestion_${suggestion.id}"),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Badge
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = suggestion.type.name,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Main Label & Subtitle
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = suggestion.title ?: suggestion.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (suggestion.type == SuggestionType.DIRECT_URL || suggestion.type == SuggestionType.POPULAR) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (suggestion.url != null && suggestion.title != null && suggestion.title != suggestion.url) {
                    val displayUrl = suggestion.url.removePrefix("https://").removePrefix("http://")
                    Text(
                        text = displayUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (suggestion.type == SuggestionType.SEARCH_QUERY && suggestion.title != null) {
                    Text(
                        text = "Search Query",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    )
                }
            }

            // Trailing action: If it's a search query, show "fill text" arrow
            if (suggestion.type == SuggestionType.SEARCH_QUERY && (suggestion.title == null || !suggestion.title.startsWith("Search "))) {
                IconButton(
                    onClick = onFillQuery,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("fill_query_${suggestion.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Fill Query",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(45f)
                    )
                }
            } else if (suggestion.type == SuggestionType.DIRECT_URL || suggestion.type == SuggestionType.POPULAR) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Go",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
