package com.circulo.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.circulo.ui.theme.indexTabs
import com.circulo.ui.util.IndexLetters

/** Pestañas de agenda: redondeadas solo por el lado que asoma. */
private val TabShape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)

/**
 * Índice A-Z lateral (con Ñ y #): tocar o arrastrar salta a la letra y resalta por dónde vas.
 * El tamaño de las letras se adapta al alto disponible y no depende de la escala de fuente.
 */
@Composable
fun AlphabetIndex(
    available: Set<String>,
    current: String?,
    onDragging: (Boolean) -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var last by remember { mutableStateOf<String?>(null) }
    var columnHeight by remember { mutableIntStateOf(1) }
    var availableHeight by remember { mutableIntStateOf(0) }

    fun pick(y: Float) {
        val index = (y / columnHeight * IndexLetters.size).toInt().coerceIn(0, IndexLetters.lastIndex)
        val letter = IndexLetters[index]
        if (letter != last) {
            last = letter
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPick(letter)
        }
    }

    val maxLetterPx = with(density) { 14.dp.toPx() }
    val letterPx = if (availableHeight == 0) maxLetterPx else (availableHeight * 0.9f / IndexLetters.size).coerceAtMost(maxLetterPx)
    val fontSize = with(density) { (letterPx * 0.8f).toSp() }
    val lineHeight = with(density) { letterPx.toSp() }

    Box(modifier.fillMaxHeight().onSizeChanged { availableHeight = it.height }, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(26.dp)
                .clip(TabShape)
                .indexTabs()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TabShape)
                .padding(vertical = 6.dp)
                .onSizeChanged { columnHeight = it.height.coerceAtLeast(1) }
                .pointerInput(Unit) { detectTapGestures { pick(it.y) } }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            onDragging(true)
                            pick(it.y)
                        },
                        onDragEnd = {
                            onDragging(false)
                            last = null
                        },
                        onDragCancel = {
                            onDragging(false)
                            last = null
                        },
                    ) { change, _ -> pick(change.position.y) }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IndexLetters.forEach { letter ->
                val isCurrent = letter == current
                // La letra por la que vas sobresale como la pestaña troquelada de una agenda.
                Text(
                    text = letter,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.onSecondary
                        letter in available -> MaterialTheme.colorScheme.onBackground
                        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isCurrent) Modifier.background(MaterialTheme.colorScheme.secondary, CircleShape) else Modifier),
                )
            }
        }
    }
}
