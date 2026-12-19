package com.mianyupro.client.core.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.min

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

class GlassBackdrop(val image: ImageBitmap) {

    fun draw(scope: DrawScope, origin: Offset, zoom: Float) = with(scope) {
        val dstWidth = size.width.toInt().coerceAtLeast(1)
        val dstHeight = size.height.toInt().coerceAtLeast(1)
        val srcWidth = (dstWidth * zoom).toInt().coerceAtLeast(1)
        val srcHeight = (dstHeight * zoom).toInt().coerceAtLeast(1)
        val left = (origin.x - (srcWidth - dstWidth) / 2f).toInt()
        val top = (origin.y - (srcHeight - dstHeight) / 2f).toInt()
        val clampedLeft = left.coerceIn(0, max(0, image.width - 1))
        val clampedTop = top.coerceIn(0, max(0, image.height - 1))
        val clampedWidth = min(srcWidth, image.width - clampedLeft).coerceAtLeast(1)
        val clampedHeight = min(srcHeight, image.height - clampedTop).coerceAtLeast(1)
        drawImage(
            image = image,
            srcOffset = IntOffset(clampedLeft, clampedTop),
            srcSize = IntSize(clampedWidth, clampedHeight),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstWidth, dstHeight),
        )
    }
}

@Composable
fun GlassRoot(quality: GlassQuality, content: @Composable () -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val backdrop = remember(quality, size) {
        if (quality == GlassQuality.LITE || size.width <= 0 || size.height <= 0) {
            null
        } else {
            GlassBackdrop(renderBackdrop(size.width, size.height))
        }
    }
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size = it }
                .drawBehind { backdrop?.let { drawImage(it.image) } },
        ) {
            content()
        }
    }
}

private fun renderBackdrop(widthPx: Int, heightPx: Int): ImageBitmap {
    val image = ImageBitmap(widthPx, heightPx)
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(image),
        size = Size(widthPx.toFloat(), heightPx.toFloat()),
    ) {
        drawRect(color = Color.White)
    }
    return image
}
