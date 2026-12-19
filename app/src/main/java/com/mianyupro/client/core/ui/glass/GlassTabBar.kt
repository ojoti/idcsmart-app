package com.mianyupro.client.core.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class GlassTabItem(val label: String, val icon: ImageVector)

private val BarHeight = 60.dp
private val BarInnerPadding = 4.dp
private val ItemGap = 4.dp
private val BarShadowColor = Color(0xFF0F2350)
private val BarBorderColor = Color(0xFFEEF2F7)
private val LensFillBottom = Color(0xFFF3F6FB)
private val UnselectedColor = Color(0xFF5B6779)

private val SlideEasing = CubicBezierEasing(0.32f, 1.2f, 0.5f, 1f)
private val GrowEasing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)

private const val RefractionMillis = 620
private const val RefractionBands = 16
private const val RefractionWaves = 1.5f
private val MaxRefraction = 14.dp

@Composable
fun GlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGlassQuality.current
    if (quality == GlassQuality.LITE) {
        NavigationBar(modifier = modifier) {
            items.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = selectedIndex == index,
                    onClick = { onSelect(index) },
                    icon = { Icon(item.icon, contentDescription = item.label) },
                    label = { Text(item.label) },
                )
            }
        }
        return
    }

    val full = quality == GlassQuality.FULL
    val lensScale = remember { Animatable(1f) }
    val refraction = remember { Animatable(0f) }
    var lastIndex by remember { mutableStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (lastIndex == selectedIndex) return@LaunchedEffect
        lastIndex = selectedIndex
        if (!full) return@LaunchedEffect
        launch {
            refraction.snapTo(1f)
            refraction.animateTo(0f, tween(durationMillis = RefractionMillis, easing = LinearEasing))
        }
        launch {
            lensScale.snapTo(1f)
            lensScale.animateTo(1.14f, tween(durationMillis = 220, easing = GrowEasing))
            lensScale.animateTo(1f, tween(durationMillis = 300, easing = SlideEasing))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = BarShadowColor.copy(alpha = 0.16f),
                    spotColor = BarShadowColor.copy(alpha = 0.16f),
                )
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.96f))
                .border(1.dp, BarBorderColor, CircleShape),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val itemWidth = (maxWidth - BarInnerPadding * 2 - ItemGap * (items.size - 1)) / items.size
                val lensX by animateDpAsState(
                    targetValue = BarInnerPadding + (itemWidth + ItemGap) * selectedIndex,
                    animationSpec = tween(durationMillis = 550, easing = SlideEasing),
                    label = "glass-tab-lens",
                )
                Box(
                    modifier = Modifier
                        .offset(x = lensX, y = BarInnerPadding)
                        .width(itemWidth)
                        .height(maxHeight - BarInnerPadding * 2)
                        .graphicsLayer {
                            val scale = lensScale.value
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = BarShadowColor.copy(alpha = 0.16f),
                            spotColor = BarShadowColor.copy(alpha = 0.16f),
                        )
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color.White, LensFillBottom)))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White, BarShadowColor.copy(alpha = 0.10f)),
                            ),
                            shape = CircleShape,
                        ),
                )

                val itemContent: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(ItemGap),
                    ) {
                        items.forEachIndexed { index, item ->
                            val tint = if (index == selectedIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                UnselectedColor
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelect(index) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tint,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(BarInnerPadding)
                        .drawWithContent {
                            if (refraction.value > 0.001f) {
                                clipPath(lensPath(itemWidth, lensX, lensScale.value), ClipOp.Difference) {
                                    this@drawWithContent.drawContent()
                                }
                            } else {
                                drawContent()
                            }
                        },
                ) {
                    itemContent()
                }

                if (full) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(BarInnerPadding)
                            .drawWithContent {
                                val progress = refraction.value
                                if (progress <= 0.001f) return@drawWithContent
                                val amplitude = MaxRefraction.toPx() * progress
                                val lensHeight = size.height * lensScale.value
                                val top = (size.height - lensHeight) / 2f
                                val bandHeight = lensHeight / RefractionBands
                                clipPath(lensPath(itemWidth, lensX, lensScale.value)) {
                                    for (band in 0 until RefractionBands) {
                                        val ratio = (band + 0.5f) / RefractionBands
                                        val edge = 0.35f + 0.65f * abs(ratio - 0.5f) * 2f
                                        val wave = sin(
                                            ratio * RefractionWaves * 2f * PI.toFloat() - (1f - progress) * 5f,
                                        )
                                        val shift = amplitude * wave * edge
                                        val bandTop = top + band * bandHeight
                                        clipRect(0f, bandTop, size.width, bandTop + bandHeight + 0.5f) {
                                            translate(shift, 0f) { this@drawWithContent.drawContent() }
                                        }
                                    }
                                }
                            },
                    ) {
                        itemContent()
                    }
                }
            }
        }
    }
}

private fun DrawScope.lensPath(itemWidth: Dp, lensX: Dp, scale: Float): Path {
    val width = itemWidth.toPx() * scale
    val height = size.height * scale
    val centerX = (lensX - BarInnerPadding).toPx() + itemWidth.toPx() / 2f
    val centerY = size.height / 2f
    return Path().apply {
        addRoundRect(
            RoundRect(
                left = centerX - width / 2f,
                top = centerY - height / 2f,
                right = centerX + width / 2f,
                bottom = centerY + height / 2f,
                cornerRadius = CornerRadius(height / 2f, height / 2f),
            ),
        )
    }
}
