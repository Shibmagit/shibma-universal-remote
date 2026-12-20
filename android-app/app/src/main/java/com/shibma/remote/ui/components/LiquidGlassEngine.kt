package com.shibma.remote.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Layer 0: ambient background canvas (sampled by in-page cards/buttons with zero recursion).
 * Layer 1: full scrollable page layer (sampled by floating top/bottom glass chrome).
 */
internal val LocalAmbientBackdropLayer = compositionLocalOf<GraphicsLayer?> { null }
internal val LocalAmbientRootCoords = compositionLocalOf<LayoutCoordinates?> { null }
internal val LocalPageBackdropLayer = compositionLocalOf<GraphicsLayer?> { null }
internal val LocalPageRootCoords = compositionLocalOf<LayoutCoordinates?> { null }

fun Modifier.captureGlassBackdrop(
    layer: GraphicsLayer,
    onRootPositioned: (LayoutCoordinates) -> Unit
): Modifier = this
    .onGloballyPositioned(onRootPositioned)
    .drawWithContent {
        val w = size.width.roundToInt().coerceAtLeast(1)
        val h = size.height.roundToInt().coerceAtLeast(1)
        layer.record(this, layoutDirection, IntSize(w, h)) {
            this@drawWithContent.drawContent()
        }
        drawLayer(layer)
    }

/**
 * Samples backdrop behind this surface, applies Gaussian blur + saturation vibrancy
 * (API 31+) and true SDF rounded-box lens refraction, optical zoom, chromatic rim
 * dispersion, and studio diagonal glare via AGSL (API 33+).
 */
fun Modifier.liveLiquidGlass(
    shape: Shape,
    cornerRadius: Dp,
    tintColor: Color,
    usePageBackdrop: Boolean = false,
    explicitBackdropLayer: GraphicsLayer? = null,
    explicitRootCoords: LayoutCoordinates? = null,
    blurRadius: Dp = 8.dp,
    refractDp: Dp = 14.dp,
    dispersionDp: Dp = 2.6.dp,
    zoomScale: Float = 1.0f,
    saturation: Float = 1.45f,
    enableOpticalLens: Boolean = true,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this

    val backdropLayer = explicitBackdropLayer ?: if (usePageBackdrop) {
        LocalPageBackdropLayer.current ?: LocalAmbientBackdropLayer.current
    } else {
        LocalAmbientBackdropLayer.current
    }
    val rootCoords = explicitRootCoords ?: if (usePageBackdrop) {
        LocalPageRootCoords.current ?: LocalAmbientRootCoords.current
    } else {
        LocalAmbientRootCoords.current
    }

    if (backdropLayer == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return@composed this.clip(shape)
    }

    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(0.5f)
    val radiusPx = with(density) { cornerRadius.toPx() }
    val refractPx = with(density) { refractDp.toPx() }
    val dispersionPx = with(density) { dispersionDp.toPx() }
    val safeZoom = zoomScale.coerceIn(1.0f, 1.35f)
    // Extra capture margin lets edge blur & lens refraction sample real surrounding pixels without clamp streaks
    val marginPx = if (enableOpticalLens) {
        (refractPx * 0.65f + blurPx).roundToInt().coerceIn(8, 56)
    } else {
        blurPx.roundToInt().coerceIn(4, 32)
    }

    val glassLayer = rememberGraphicsLayer()
    var selfCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lastKey by remember { mutableStateOf("") }

    val baseBlurAndColor = remember(blurPx, saturation) {
        buildVibrancyBlurEffect(blurPx, saturation)
    }
    val runtimeShader = remember(enableOpticalLens) {
        if (enableOpticalLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_LENS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    this
        .clip(shape)
        .onGloballyPositioned { coords ->
            selfCoords = coords
        }
        .drawBehind {
            val sc = selfCoords
            val relativeOffset = if (rootCoords != null && rootCoords.isAttached && sc != null && sc.isAttached) {
                rootCoords.localPositionOf(sc, Offset.Zero)
            } else {
                Offset.Zero
            }
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            val recW = w + marginPx * 2
            val recH = h + marginPx * 2
            val intSize = IntSize(recW, recH)
            val key = "$w,$h,$marginPx,$blurPx,$radiusPx,$refractPx,$dispersionPx,$safeZoom,$enableOpticalLens"

            if (key != lastKey || glassLayer.renderEffect == null) {
                lastKey = key
                val androidEffect = if (
                    enableOpticalLens &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    runtimeShader != null
                ) {
                    buildLensChainEffect(
                        shader = runtimeShader,
                        baseEffect = baseBlurAndColor,
                        width = w.toFloat(),
                        height = h.toFloat(),
                        margin = marginPx.toFloat(),
                        radiusPx = radiusPx,
                        refractPx = refractPx,
                        dispersionPx = dispersionPx,
                        zoomScale = safeZoom
                    )
                } else {
                    baseBlurAndColor
                }
                glassLayer.renderEffect = androidEffect.asComposeRenderEffect()
            }

            val m = marginPx.toFloat()
            glassLayer.record(this, layoutDirection, intSize) {
                translate(m - relativeOffset.x, m - relativeOffset.y) {
                    drawLayer(backdropLayer)
                }
            }
            translate(-m, -m) {
                drawLayer(glassLayer)
            }
            drawRect(color = tintColor)
        }
}

/**
 * Renders a soft vertical progressive blur mask of [LocalPageBackdropLayer] underneath
 * floating top or bottom chrome bars (API 31+).
 */
fun Modifier.progressiveBlurStrip(
    isTop: Boolean,
    blurRadius: Dp = 12.dp,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@composed this
    val pageLayer = LocalPageBackdropLayer.current ?: return@composed this
    val rootCoords = LocalPageRootCoords.current
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
    val blurLayer = rememberGraphicsLayer()
    var selfCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lastSize by remember { mutableStateOf(IntSize.Zero) }

    val blurEffect = remember(blurPx) {
        AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }

    this
        .onGloballyPositioned { selfCoords = it }
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            val sc = selfCoords
            val rel = if (rootCoords != null && rootCoords.isAttached && sc != null && sc.isAttached) {
                rootCoords.localPositionOf(sc, Offset.Zero)
            } else {
                Offset.Zero
            }
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            val intSize = IntSize(w, h)
            if (intSize != lastSize || blurLayer.renderEffect == null) {
                lastSize = intSize
                blurLayer.renderEffect = blurEffect
            }
            blurLayer.record(this, layoutDirection, intSize) {
                translate(-rel.x, -rel.y) {
                    drawLayer(pageLayer)
                }
            }
            drawLayer(blurLayer)
            val maskColors = if (isTop) {
                listOf(Color.Black, Color.Black.copy(alpha = 0.85f), Color.Transparent)
            } else {
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f), Color.Black)
            }
            drawRect(
                brush = Brush.verticalGradient(colors = maskColors),
                blendMode = BlendMode.DstIn
            )
            drawContent()
        }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildVibrancyBlurEffect(blurPx: Float, saturation: Float): AndroidRenderEffect {
    val blur = AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    val matrix = ColorMatrix().apply { setSaturation(saturation) }
    val colorEffect = AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
    return AndroidRenderEffect.createChainEffect(colorEffect, blur)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLensChainEffect(
    shader: RuntimeShader,
    baseEffect: AndroidRenderEffect,
    width: Float,
    height: Float,
    margin: Float,
    radiusPx: Float,
    refractPx: Float,
    dispersionPx: Float,
    zoomScale: Float
): AndroidRenderEffect {
    shader.setFloatUniform("size", width, height)
    shader.setFloatUniform("margin", margin)
    shader.setFloatUniform("radius", radiusPx)
    shader.setFloatUniform("refractStrength", refractPx)
    shader.setFloatUniform("dispersion", dispersionPx)
    shader.setFloatUniform("zoomScale", zoomScale)
    val lensEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return AndroidRenderEffect.createChainEffect(lensEffect, baseEffect)
}

private const val LIQUID_LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float margin;
uniform float radius;
uniform float refractStrength;
uniform float dispersion;
uniform float zoomScale;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 center = float2(margin) + halfSize;
    float r = min(radius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - center;
    float d = sdRoundedBox(p, halfSize, r);

    if (d > 2.5) {
        return content.eval(fragCoord);
    }

    // Exact SDF perimeter normal for authentic capsule/pill bevel refraction
    float eps = 1.5;
    float nx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
    float ny = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
    float2 normal = normalize(float2(nx, ny) + float2(0.0001));

    // Curved convex bevel: intense light bending along outer 18..52px glass rim, crisp interior
    float edgeBand = clamp(min(halfSize.x, halfSize.y) * 0.62, 16.0, 52.0);
    float rimProgress = clamp(1.0 - (-d / edgeBand), 0.0, 1.0);
    float curve = rimProgress * rimProgress;

    float2 zoomedCoord = center + (p / max(zoomScale, 1.0));
    float2 uv = zoomedCoord - normal * (curve * refractStrength);

    // Chromatic prism dispersion concentrated on the curved glass bevel
    float2 totalMax = max(size + float2(margin * 2.0) - float2(0.5), float2(0.5));
    float2 dispVec = normal * (curve * dispersion);
    half4 cR = content.eval(clamp(uv - dispVec, float2(0.5), totalMax));
    half4 cG = content.eval(clamp(uv, float2(0.5), totalMax));
    half4 cB = content.eval(clamp(uv + dispVec, float2(0.5), totalMax));

    // High-contrast studio dual-arc Fresnel rim + subtle inner bezel caustic
    float diag = dot(normal, float2(-0.7071, -0.7071));
    float arcWeight = pow(abs(diag), 1.8) * (diag > 0.0 ? 1.0 : 0.62);
    float rimBand = 1.0 - smoothstep(0.0, 3.6, abs(d));
    float specular = rimBand * (0.14 + 0.56 * arcWeight) + curve * 0.14 * (0.25 + 0.75 * arcWeight);

    return half4(
        clamp(float(cR.r) + specular, 0.0, 1.0),
        clamp(float(cG.g) + specular, 0.0, 1.0),
        clamp(float(cB.b) + specular, 0.0, 1.0),
        float(cG.a)
    );
}
"""
