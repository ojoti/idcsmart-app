package com.mianyupro.client.core.ui.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private val GlassCornerRadius = 18.dp
private val GlassShadowColor = Color(0xFF0F2350)

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    glassTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val quality = LocalGlassQuality.current
    if (quality == GlassQuality.LITE) {
        MaterialCard(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            content = content,
        )
    } else {
        GlassSurface(
            modifier = modifier,
            shape = RoundedCornerShape(GlassCornerRadius),
            tint = glassTint,
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun GlassBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (LocalGlassQuality.current == GlassQuality.LITE) {
        Box(modifier) { content() }
    } else {
        GlassSurface(modifier = modifier, shape = RectangleShape, shadow = false) { content() }
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassCornerRadius),
    tint: Color? = null,
    shadow: Boolean = true,
    content: @Composable () -> Unit,
) {
    val quality = LocalGlassQuality.current
    val backdrop = LocalGlassBackdrop.current
    val density = LocalDensity.current
    val origin = remember { mutableStateOf(Offset.Zero) }
    val full = quality == GlassQuality.FULL
    val blurSigma = with(density) { (if (full) 22.dp else 14.dp).toPx() }
    val blurEffect = remember(blurSigma) { createBlurEffect(blurSigma) }
    val sweep = if (full) rememberSweepPhase() else null

    Box(
        modifier
            .onGloballyPositioned { origin.value = it.positionInRoot() }
            .then(
                if (shadow) {
                    Modifier.shadow(
                        elevation = 18.dp,
                        shape = shape,
                        ambientColor = GlassShadowColor.copy(alpha = 0.16f),
                        spotColor = GlassShadowColor.copy(alpha = 0.16f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape),
    ) {
        if (backdrop != null && blurEffect != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = blurEffect }
                    .drawBehind { backdrop.draw(this, origin.value, if (full) 1.07f else 1f) },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.07f)),
                    ),
                ),
        )
        if (tint != null) {
            Box(Modifier.matchParentSize().background(tint.copy(alpha = 0.55f)))
        }
        if (sweep != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind { drawSweep(sweep.value) },
            )
        }
        Box(Modifier.matchParentSize().border(1.dp, rimBrush(full), shape))
        content()
    }
}

private fun createBlurEffect(sigma: Float): ComposeRenderEffect? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurEffect(sigma) else null

@RequiresApi(Build.VERSION_CODES.S)
private fun blurEffect(sigma: Float): ComposeRenderEffect =
    RenderEffect.createBlurEffect(sigma, sigma, Shader.TileMode.CLAMP).asComposeRenderEffect()

@Composable
private fun rememberSweepPhase(): State<Float> {
    val transition = rememberInfiniteTransition(label = "glass-sweep")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glass-sweep-phase",
    )
}

private fun DrawScope.drawSweep(phase: Float) {
    val travel = size.width + size.height
    val center = -size.height + travel * phase
    val band = size.height * 0.6f
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
            start = Offset(center - band, 0f),
            end = Offset(center + band, size.height),
        ),
    )
}

private fun rimBrush(full: Boolean): Brush = Brush.linearGradient(
    colors = if (full) {
        listOf(
            Color.White.copy(alpha = 0.95f),
            Color(0xFF78CDFF).copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.10f),
            Color(0xFFFF8CD7).copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.78f),
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.85f),
            Color.White.copy(alpha = 0.25f),
            Color.White.copy(alpha = 0.55f),
        )
    },
    start = Offset.Zero,
    end = Offset.Infinite,
)
