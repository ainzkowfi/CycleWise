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
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.ui.theme.EnforceDarkSystemBarIcons

/** Anything on the Care screen that can open the shared detail sheet. */
sealed interface CareSheetItem {
    data class Food(
        val item: PhysiologyKnowledgeBase.PhaseFoodItem,
        val phaseName: String
    ) : CareSheetItem

    data class Movement(
        val item: PhysiologyKnowledgeBase.PhaseMovementItem,
        val phaseName: String
    ) : CareSheetItem

    data class EaseUp(
        val title: String,
        val categoryLabel: String,
        val explanation: String
    ) : CareSheetItem
}

/**
 * One clean sheet for every Care detail: food, movement, or an "ease up on" item.
 * Physiological words inside the explanation stay tappable through GlossaryText.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareItemBottomSheet(
    item: CareSheetItem,
    onTermClick: (GlossaryTerm) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val kicker = when (item) {
        is CareSheetItem.Food -> "PHASE NUTRITION · ${item.phaseName.uppercase()}"
        is CareSheetItem.Movement -> "PHASE MOVEMENT · ${item.phaseName.uppercase()}"
        is CareSheetItem.EaseUp -> "GENTLE GUIDANCE · ${item.categoryLabel.uppercase()}"
    }
    val title = when (item) {
        is CareSheetItem.Food -> item.item.name
        is CareSheetItem.Movement -> item.item.name
        is CareSheetItem.EaseUp -> item.title
    }
    val tag = when (item) {
        is CareSheetItem.Food -> item.item.keyNutrients
        is CareSheetItem.Movement -> item.item.intensityAndDuration
        is CareSheetItem.EaseUp -> null
    }
    val body = when (item) {
        is CareSheetItem.Food -> item.item.whyItHelps
        is CareSheetItem.Movement -> item.item.whyItHelps
        is CareSheetItem.EaseUp -> item.explanation
    }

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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
            if (tag != null) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            GlossaryText(
                text = body,
                onTermClick = onTermClick,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
