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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

private val MeshBrand = Color(0xFF155EEF)
private val MeshBrandLight = Color(0xFF2F86FF)
private val MeshTeal = Color(0xFF0F9D9D)
private val MeshViolet = Color(0xFF7A5AF8)

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

class GlassBackdrop(val image: ImageBitmap) {

    private val saturation = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.6f) })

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
            colorFilter = saturation,
        )
    }
}

@Composable
fun GlassRoot(quality: GlassQuality, content: @Composable () -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current.density
    val backdrop = remember(quality, size, density) {
        if (quality == GlassQuality.LITE || size.width <= 0 || size.height <= 0) {
            null
        } else {
            GlassBackdrop(renderGlassMesh(size.width, size.height, density))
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

private fun renderGlassMesh(widthPx: Int, heightPx: Int, density: Float): ImageBitmap {
    val image = ImageBitmap(widthPx, heightPx)
    val canvas = Canvas(image)
    val width = widthPx.toFloat()
    val height = heightPx.toFloat()

    CanvasDrawScope().draw(
        density = Density(density),
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(width, height),
    ) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFEEF3FB), Color(0xFFDFE8F6)),
                start = Offset.Zero,
                end = Offset(0f, height),
            ),
        )

        val unit = max(width, height)

        fun blob(centerX: Float, centerY: Float, radiusX: Float, radiusY: Float, color: Color, alpha: Float) {
            withTransform({
                translate(centerX, centerY)
                scale(1f, radiusY / radiusX)
            }) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                        center = Offset.Zero,
                        radius = radiusX,
                    ),
                    radius = radiusX,
                    center = Offset.Zero,
                )
            }
        }

        blob(width * 0.06f, -height * 0.14f, unit * 0.95f, unit * 0.62f, MeshBrand, 0.34f)
        blob(width * 1.0f, -height * 0.04f, unit * 0.82f, unit * 0.58f, MeshBrandLight, 0.28f)
        blob(width * 0.74f, height * 1.08f, unit * 0.74f, unit * 0.52f, MeshTeal, 0.24f)
        blob(width * 0.40f, height * 0.50f, unit * 0.48f, unit * 0.34f, MeshViolet, 0.14f)

        val spacing = 46f * density
        val slope = tan(Math.toRadians(28.0)).toFloat()
        var x = -height * slope
        while (x < width + spacing) {
            drawLine(
                color = MeshBrand.copy(alpha = 0.06f),
                start = Offset(x, 0f),
                end = Offset(x + height * slope, height),
                strokeWidth = max(1f, density),
            )
            x += spacing
        }
    }
    return image
}
