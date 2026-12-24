package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.knowledge.GlossaryTerm
import com.example.ui.theme.EnforceDarkSystemBarIcons

/** One readable entry inside a reference group. */
data class ReferenceEntry(
    val heading: String?,
    val body: String
)

/** A named group of offline reference entries shown in [ReferenceLibraryBottomSheet]. */
data class ReferenceGroup(
    val id: String,
    val title: String,
    val entries: List<ReferenceEntry>
)

/**
 * Unboxed editorial sheet for the bundled menstrual-health reference library.
 * Explanations stay tappable through [GlossaryText].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceLibraryBottomSheet(
    group: ReferenceGroup,
    onTermClick: (GlossaryTerm) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        EnforceDarkSystemBarIcons()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "HEALTH LIBRARY · CYCLE WIKI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = group.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            group.entries.forEachIndexed { index, entry ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.heading?.let { heading ->
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    GlossaryText(
                        text = entry.body,
                        onTermClick = onTermClick,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (index != group.entries.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                }
            }

            Text(
                text = "Educational information, not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
