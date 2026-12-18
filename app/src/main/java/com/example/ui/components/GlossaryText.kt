package com.example.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.knowledge.CycleGlossary
import com.example.data.knowledge.GlossaryTerm

const val GLOSSARY_TERM_TAG = "GLOSSARY_TERM"

/**
 * Drop-in Text replacement that underlines curated cycle terms and reports taps
 * on them, so the caller can open the Cycle Wiki sheet.
 */
@Composable
fun GlossaryText(
    text: String,
    onTermClick: (GlossaryTerm) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onBackground
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val matches = remember(text) { CycleGlossary.findMatchingTermsInText(text) }
    val annotated = remember(text, matches, highlightColor) {
        buildAnnotatedString {
            append(text)
            matches.forEach { match ->
                addStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    ),
                    start = match.range.first,
                    end = match.range.last + 1
                )
                addStringAnnotation(
                    tag = GLOSSARY_TERM_TAG,
                    annotation = match.term.id,
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }
    var layoutResult by remember(annotated) { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }

    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { offset ->
                val layout = layoutResult ?: return@detectTapGestures
                val charOffset = layout.getOffsetForPosition(offset)
                annotated
                    .getStringAnnotations(GLOSSARY_TERM_TAG, charOffset, charOffset)
                    .firstOrNull()
                    ?.let { annotation -> CycleGlossary.findById(annotation.item) }
                    ?.let(onTermClick)
            }
        },
        onTextLayout = { layoutResult = it }
    )
}
