package com.chethan616.clearpdf.ui.desk

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chethan616.clearpdf.ui.LucideIcons
import com.chethan616.clearpdf.ui.glass.Capsule
import com.chethan616.clearpdf.ui.glass.RoundedRectangle
import com.chethan616.clearpdf.ui.glass.pressable
import com.chethan616.clearpdf.ui.theme.CardTone
import com.chethan616.clearpdf.ui.theme.ClearType
import com.chethan616.clearpdf.ui.theme.clear

/**
 * The card paint the Tools bento and the welcome cards share: a tone's gradient, a soft light in
 * one corner, a lit rim, and [tint] over all of it.
 */
val CardShape = RoundedRectangle(30.dp)

@Composable
fun Modifier.cardPaint(tone: CardTone, glow: Offset = Offset(0.85f, 0.05f), tint: Color = Color.Transparent): Modifier {
    if (clear.clean) return clip(CardShape).background(clear.solidPanel)
    val dark = clear.dark
    return clip(CardShape)
        .drawBehind {
            drawRect(Brush.verticalGradient(listOf(tone.top, tone.bottom)))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.32f), Color.Transparent),
                    Offset(glow.x * size.width, glow.y * size.height), size.maxDimension * 0.75f,
                ),
                radius = size.maxDimension * 0.75f, center = Offset(glow.x * size.width, glow.y * size.height),
            )
            if (tint.alpha > 0f) drawRect(tint)
        }
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.18f else 0.6f), Color.White.copy(alpha = 0.05f))), CardShape)
}

/** Cards rise into place one after another on first show, on the eased curve (no overshoot). */
@Composable
fun Modifier.riseIn(index: Int, active: Boolean = true): Modifier {
    val p = remember { Animatable(if (active) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (p.value >= 1f) return@LaunchedEffect
        kotlinx.coroutines.delay(35L * index.coerceAtMost(8))
        p.animateTo(1f, androidx.compose.animation.core.tween(520, easing = com.chethan616.clearpdf.ui.glass.Fluid.Ease))
    }
    return graphicsLayer {
        translationY = (1f - p.value) * 28.dp.toPx()
        alpha = p.value.coerceIn(0f, 1f)
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

/** A collection ("Files", "Pdf"): its word set big in serif, and two papers fanned in the corner. */
@Composable
fun CollectionCard(word: String, tone: CardTone, onOpen: () -> Unit, modifier: Modifier = Modifier, height: Dp = 150.dp, count: Int? = null) {
    if (clear.clean) {
        Row(
            modifier.heightIn(min = 64.dp).cardPaint(tone).pressable(onOpen).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LucideIcons.FolderOpen, null, Modifier.size(20.dp), tint = tone.accent)
            Text(word, style = ClearType.Title, color = tone.ink, modifier = Modifier.weight(1f))
            if (count != null && count > 0) Text(count.toString(), style = ClearType.Label, color = tone.ink)
        }
        return
    }
    Box(modifier.height(height).pressable(onOpen, pressedScale = 0.95f).cardPaint(tone, Offset(0.2f, 1.0f))) {
        Papers(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp))
        Text(
            word, style = ClearType.SerifWord, color = tone.accent, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 10.dp),
        )
        if (count != null && count > 0) {
            Text(
                count.toString(), style = ClearType.Label, color = tone.ink.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
            )
        }
    }
}

/** Two sheets of paper with grey lines, one turned each way. */
@Composable
private fun Papers(modifier: Modifier) {
    Box(modifier.size(84.dp, 64.dp)) {
        PaperCard(Modifier.align(Alignment.CenterStart).rotate(-10f))
        PaperCard(Modifier.align(Alignment.CenterEnd).offset(y = 4.dp).rotate(7f))
    }
}

@Composable
private fun PaperCard(modifier: Modifier) {
    Column(
        modifier.size(46.dp, 56.dp)
            .graphicsLayer { shadowElevation = 6.dp.toPx(); shape = RoundedRectangle(8.dp); clip = true }
            .background(Color.White).padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(5) { k -> Box(Modifier.fillMaxWidth(if (k == 4) 0.6f else 1f).height(2.5.dp).clip(Capsule).background(Color(0xFF17141F).copy(alpha = 0.16f))) }
    }
}
