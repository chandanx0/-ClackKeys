package com.example.ui.theme

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Draws soft dual extruded Neumorphic shadows (crisp top-left highlight + cool bottom-right
 * ambient shadow) with a subtle porcelain gradient fill and hairline rim.
 */
fun Modifier.neumorphicRaised(
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 6.dp,
    blurRadius: Dp = 14.dp,
    surfaceTop: Color? = null,
    surfaceBottom: Color? = null,
    highlightColor: Color? = null,
    shadowColor: Color? = null,
    accentGlow: Color? = null,
    accentBorder: Color? = null,
    accentBorderWidth: Dp = 0.dp,
): Modifier = composed {
    val neu = NeuTheme.colors
    val top = surfaceTop ?: neu.surfaceTop
    val bottom = surfaceBottom ?: neu.surfaceBottom
    val hi = highlightColor ?: neu.highlight
    val sh = shadowColor ?: neu.shadow
    val rimLight = neu.rimLight
    val rimDark = neu.rimDark

    this.drawBehind {
        val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
        val offsetPx = elevation.toPx()
        val blurPx = blurRadius.toPx().coerceAtLeast(1f)

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas

            fun drawBlurredRoundRect(left: Float, topY: Float, right: Float, bottomY: Float, color: Color, blur: Float) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
                    }
                    nativeCanvas.drawRoundRect(left, topY, right, bottomY, radiusPx, radiusPx, paint)
                } else {
                    // Multi-ring soft fallback for API 26-27
                    val steps = 4
                    for (i in steps downTo 1) {
                        val spread = blur * (i.toFloat() / steps) * 0.65f
                        val alphaScale = (1f - i.toFloat() / (steps + 1.5f)) * 0.35f
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            this.color = color.copy(alpha = color.alpha * alphaScale).toArgb()
                        }
                        nativeCanvas.drawRoundRect(
                            left - spread,
                            topY - spread,
                            right + spread,
                            bottomY + spread,
                            radiusPx + spread * 0.5f,
                            radiusPx + spread * 0.5f,
                            paint,
                        )
                    }
                }
            }

            // Bottom-right ambient cool shadow
            drawBlurredRoundRect(
                left = offsetPx * 0.72f,
                topY = offsetPx * 0.92f,
                right = size.width + offsetPx * 0.72f,
                bottomY = size.height + offsetPx * 0.92f,
                color = sh.copy(alpha = if (neu.isDark) 0.78f else 0.72f),
                blur = blurPx,
            )

            // Optional warm accent under-glow (e.g. for glowing red/orange active controls)
            if (accentGlow != null) {
                drawBlurredRoundRect(
                    left = offsetPx * 0.2f,
                    topY = offsetPx * 0.75f,
                    right = size.width - offsetPx * 0.1f,
                    bottomY = size.height + offsetPx * 0.65f,
                    color = accentGlow.copy(alpha = if (neu.isDark) 0.42f else 0.36f),
                    blur = blurPx * 1.15f,
                )
            }

            // Top-left crisp highlight
            drawBlurredRoundRect(
                left = -offsetPx * 0.68f,
                topY = -offsetPx * 0.76f,
                right = size.width - offsetPx * 0.68f,
                bottomY = size.height - offsetPx * 0.76f,
                color = hi.copy(alpha = if (neu.isDark) 0.65f else 0.96f),
                blur = blurPx * 0.92f,
            )
        }

        // Porcelain gradient body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(top, bottom),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )

        // Hairline specular rim or accent ring
        if (accentBorder != null && accentBorderWidth > 0.dp) {
            val strokePx = accentBorderWidth.toPx()
            drawRoundRect(
                color = accentBorder,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx),
            )
        } else {
            val strokePx = 1.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(rimLight, Color.Transparent, rimDark),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx),
            )
        }
    }
}

/**
 * Draws a concave, recessed Neumorphic inner well (inner dark shadow at top-left, crisp inner
 * highlight at bottom-right). Ideal for inputs, toggle tracks, slider grooves, and pressed pills.
 */
fun Modifier.neumorphicInset(
    cornerRadius: Dp = 14.dp,
    depth: Dp = 3.5.dp,
    fillColor: Color? = null,
    borderHighlight: Boolean = true,
): Modifier = composed {
    val neu = NeuTheme.colors
    val baseFill = fillColor ?: neu.insetFill
    val innerDark = neu.insetShadow
    val innerLight = neu.highlight

    this.drawBehind {
        val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
        val depthPx = depth.toPx().coerceAtLeast(1f)
        val clip = Path().apply {
            addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(radiusPx, radiusPx)))
        }

        // Recessed base fill
        drawRoundRect(
            color = baseFill,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )

        clipPath(clip) {
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                val strokeWidth = depthPx * 2.1f
                val blurPx = depthPx * 1.45f

                fun drawInnerRim(dx: Float, dy: Float, color: Color) {
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        style = android.graphics.Paint.Style.STROKE
                        this.strokeWidth = strokeWidth
                        this.color = color.toArgb()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                        }
                    }
                    val pad = strokeWidth * 0.42f
                    nativeCanvas.drawRoundRect(
                        -pad + dx,
                        -pad + dy,
                        size.width + pad + dx,
                        size.height + pad + dy,
                        radiusPx + pad * 0.4f,
                        radiusPx + pad * 0.4f,
                        paint,
                    )
                }

                // Top-left dark recessed edge
                drawInnerRim(
                    dx = depthPx * 0.85f,
                    dy = depthPx * 0.95f,
                    color = innerDark.copy(alpha = if (neu.isDark) 0.88f else 0.72f),
                )
                // Bottom-right bright catchlight edge
                drawInnerRim(
                    dx = -depthPx * 0.75f,
                    dy = -depthPx * 0.85f,
                    color = innerLight.copy(alpha = if (neu.isDark) 0.34f else 0.92f),
                )
            }
        }

        if (borderHighlight) {
            val hairline = 0.75.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        innerDark.copy(alpha = if (neu.isDark) 0.55f else 0.22f),
                        Color.Transparent,
                        innerLight.copy(alpha = if (neu.isDark) 0.22f else 0.72f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                topLeft = Offset(hairline / 2f, hairline / 2f),
                size = Size(size.width - hairline, size.height - hairline),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(hairline),
            )
        }
    }
}

@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 6.dp,
    accentBorder: Color? = null,
    accentBorderWidth: Dp = 0.dp,
    accentGlow: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neumorphicRaised(
                cornerRadius = cornerRadius,
                elevation = elevation,
                blurRadius = 15.dp,
                accentBorder = accentBorder,
                accentBorderWidth = accentBorderWidth,
                accentGlow = accentGlow,
            )
            .clip(RoundedCornerShape(cornerRadius))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun NeumorphicInsetWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    depth: Dp = 3.dp,
    fillColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .neumorphicInset(
                cornerRadius = cornerRadius,
                depth = depth,
                fillColor = fillColor,
            )
            .clip(RoundedCornerShape(cornerRadius))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun NeumorphicIconBadge(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 14.dp,
    inset: Boolean = false,
    accentTop: Color? = null,
    accentBottom: Color? = null,
    accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val boxModifier = if (inset) {
        modifier
            .size(size)
            .neumorphicInset(cornerRadius = cornerRadius, depth = 2.8.dp)
    } else {
        modifier
            .size(size)
            .neumorphicRaised(
                cornerRadius = cornerRadius,
                elevation = 4.dp,
                blurRadius = 10.dp,
                surfaceTop = accentTop,
                surfaceBottom = accentBottom,
                accentGlow = accentGlow,
            )
    }
    Box(
        modifier = boxModifier.clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

enum class NeuButtonStyle {
    RAISED,
    PRIMARY_CRIMSON,
    PRIMARY_ORANGE,
    INSET_ACTIVE,
    MINT_SOFT,
}

@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NeuButtonStyle = NeuButtonStyle.RAISED,
    enabled: Boolean = true,
    cornerRadius: Dp = 15.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val neu = NeuTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val (surfaceTop, surfaceBottom, contentColor, glow) = when (style) {
        NeuButtonStyle.PRIMARY_CRIMSON -> QuadColor(
            neu.crimsonTop,
            neu.crimsonBottom,
            Color.White,
            neu.crimsonTop,
        )
        NeuButtonStyle.PRIMARY_ORANGE -> QuadColor(
            neu.orangeTop,
            neu.orangeBottom,
            Color.White,
            neu.orangeDeepOrTop(),
        )
        NeuButtonStyle.MINT_SOFT -> QuadColor(
            neu.mintSoft,
            neu.mintSoft,
            neu.mint,
            null,
        )
        NeuButtonStyle.INSET_ACTIVE -> QuadColor(
            neu.insetFill,
            neu.insetFill,
            neu.crimsonBottom,
            null,
        )
        NeuButtonStyle.RAISED -> QuadColor(
            neu.surfaceTop,
            neu.surfaceBottom,
            neu.ink,
            null,
        )
    }

    val effectiveAlpha = if (enabled) 1f else 0.52f
    val drawInset = style == NeuButtonStyle.INSET_ACTIVE || (pressed && style == NeuButtonStyle.RAISED)

    val containerModifier = if (drawInset) {
        Modifier.neumorphicInset(
            cornerRadius = cornerRadius,
            depth = 2.6.dp,
            fillColor = if (style == NeuButtonStyle.RAISED) neu.insetFill else surfaceTop,
        )
    } else {
        Modifier.neumorphicRaised(
            cornerRadius = cornerRadius,
            elevation = if (pressed) 2.dp else 4.dp,
            blurRadius = if (pressed) 6.dp else 10.dp,
            surfaceTop = surfaceTop,
            surfaceBottom = surfaceBottom,
            accentGlow = if (enabled) glow else null,
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(containerModifier)
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(
                    color = if (style == NeuButtonStyle.PRIMARY_CRIMSON || style == NeuButtonStyle.PRIMARY_ORANGE) {
                        Color.White.copy(alpha = 0.3f)
                    } else {
                        neu.ink.copy(alpha = 0.12f)
                    },
                ),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor.copy(alpha = effectiveAlpha)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

private fun NeumorphicColors.orangeDeepOrTop(): Color = orangeBottom

private data class QuadColor(
    val top: Color,
    val bottom: Color,
    val content: Color,
    val glow: Color?,
)

@Composable
fun NeumorphicPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    useCrimsonAccent: Boolean = false,
) {
    val neu = NeuTheme.colors
    val shape = RoundedCornerShape(14.dp)

    val containerModifier = if (selected) {
        if (useCrimsonAccent) {
            Modifier.neumorphicRaised(
                cornerRadius = 14.dp,
                elevation = 3.5.dp,
                blurRadius = 9.dp,
                surfaceTop = neu.crimsonTop,
                surfaceBottom = neu.crimsonBottom,
                accentGlow = neu.crimsonTop,
            )
        } else {
            Modifier.neumorphicInset(
                cornerRadius = 14.dp,
                depth = 2.6.dp,
                fillColor = neu.insetFill,
            )
        }
    } else {
        Modifier.neumorphicRaised(
            cornerRadius = 14.dp,
            elevation = 3.dp,
            blurRadius = 8.dp,
        )
    }

    val textColor by animateColorAsState(
        targetValue = when {
            selected && useCrimsonAccent -> Color.White
            selected -> neu.crimsonBottom
            else -> neu.muted
        },
        animationSpec = tween(180),
        label = "neu_chip_color",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(containerModifier)
            .clip(shape)
            .clickable(
                role = Role.Checkbox,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Tactile sculpted red rocker toggle switch directly inspired by the OFF/ON switch in the
 * reference Neumorphism UI. Features a raised porcelain housing, inset track, crisp OFF/ON
 * legend, and a ribbed sliding crimson rocker thumb.
 */
@Composable
fun NeumorphicRockerSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptionLabel: String = "Toggle switch",
) {
    val neu = NeuTheme.colors
    val housingWidth = 86.dp
    val housingHeight = 42.dp
    val thumbWidth = 38.dp
    val thumbHeight = 30.dp
    val pad = 6.dp

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) housingWidth - thumbWidth - pad else pad,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "neu_rocker_offset",
    )

    val thumbTopColor by animateColorAsState(
        targetValue = if (checked) neu.crimsonTop else if (neu.isDark) Color(0xFF424A5C) else Color(0xFFE7ECF4),
        animationSpec = tween(220),
        label = "neu_rocker_top",
    )
    val thumbBottomColor by animateColorAsState(
        targetValue = if (checked) neu.crimsonBottom else if (neu.isDark) Color(0xFF2B313E) else Color(0xFFD2DAE7),
        animationSpec = tween(220),
        label = "neu_rocker_bottom",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                role = Role.Switch
                contentDescription = contentDescriptionLabel
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(housingWidth)
                .height(housingHeight)
                .neumorphicRaised(
                    cornerRadius = 14.dp,
                    elevation = 4.dp,
                    blurRadius = 10.dp,
                )
                .padding(3.dp)
                .neumorphicInset(
                    cornerRadius = 11.dp,
                    depth = 2.6.dp,
                ),
        ) {
            // Subtle OFF / ON labels peeking inside the recessed well
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ON",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) neu.crimsonBottom else Color.Transparent,
                )
                Text(
                    text = "OFF",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (!checked) neu.ink.copy(alpha = 0.72f) else Color.Transparent,
                )
            }

            // Sculpted sliding ribbed rocker thumb
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbOffset - 3.dp)
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .neumorphicRaised(
                        cornerRadius = 9.dp,
                        elevation = 2.8.dp,
                        blurRadius = 7.dp,
                        surfaceTop = thumbTopColor,
                        surfaceBottom = thumbBottomColor,
                        accentGlow = if (checked) neu.crimsonTop else null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Fine tactile grip ribs matching the reference red switch
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .height(14.dp)
                                .background(
                                    color = if (checked) {
                                        Color.White.copy(alpha = 0.34f)
                                    } else {
                                        neu.ink.copy(alpha = 0.16f)
                                    },
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular Neumorphic setup gauge inspired directly by the reference Statistic dial with glowing
 * orange 3D wedge arc and raised white center hub containing a crimson action indicator.
 */
@Composable
fun NeumorphicProgressRing(
    completedSteps: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    val neu = NeuTheme.colors
    val targetFraction = (completedSteps.toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "neu_ring_sweep",
    )
    val allDone = completedSteps >= totalSteps

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        // Outer raised porcelain disc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val shPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = neu.shadow.copy(alpha = if (neu.isDark) 0.72f else 0.7f).toArgb()
                        maskFilter = BlurMaskFilter(8.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawCircle(center.x + 3.dp.toPx(), center.y + 4.dp.toPx(), outerR - 4.dp.toPx(), shPaint)

                    val hiPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = neu.highlight.copy(alpha = if (neu.isDark) 0.55f else 0.95f).toArgb()
                        maskFilter = BlurMaskFilter(8.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawCircle(center.x - 3.dp.toPx(), center.y - 3.dp.toPx(), outerR - 4.dp.toPx(), hiPaint)
                }
            }

            // Soft dial face
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(neu.surfaceTop, neu.surfaceBottom),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height),
                ),
                radius = outerR - 4.dp.toPx(),
                center = center,
            )

            // Recessed circular track groove
            val strokeW = 10.dp.toPx()
            val arcR = outerR - strokeW - 3.dp.toPx()
            drawCircle(
                color = neu.insetFill,
                radius = arcR,
                center = center,
                style = Stroke(width = strokeW),
            )
            drawCircle(
                color = neu.insetShadow.copy(alpha = if (neu.isDark) 0.65f else 0.38f),
                radius = arcR + strokeW * 0.45f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Glowing orange / mint wedge progress arc
            if (animatedSweep > 1f) {
                val topLeft = Offset(center.x - arcR, center.y - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)
                val arcBrush = if (allDone) {
                    Brush.sweepGradient(listOf(neu.mint, neu.mint.copy(alpha = 0.8f), neu.mint))
                } else {
                    Brush.linearGradient(
                        colors = listOf(neu.orangeTop, neu.orangeBottom),
                        start = Offset(topLeft.x, topLeft.y),
                        end = Offset(topLeft.x + arcSize.width, topLeft.y + arcSize.height),
                    )
                }
                drawArc(
                    brush = arcBrush,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
        }

        // Raised white inner hub + glowing red/mint center button
        Box(
            modifier = Modifier
                .size(size * 0.48f)
                .neumorphicRaised(
                    cornerRadius = 999.dp,
                    elevation = 3.dp,
                    blurRadius = 8.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.30f)
                    .neumorphicRaised(
                        cornerRadius = 999.dp,
                        elevation = 2.dp,
                        blurRadius = 6.dp,
                        surfaceTop = if (allDone) neu.mint else neu.crimsonTop,
                        surfaceBottom = if (allDone) neu.mint else neu.crimsonBottom,
                        accentGlow = if (allDone) neu.mint else neu.crimsonTop,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (allDone) Icons.Rounded.Check else Icons.Rounded.ArrowOutward,
                    contentDescription = "$completedSteps of $totalSteps completed",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.17f),
                )
            }
        }
    }
}

/**
 * Recessed thin Neumorphic slider groove with glowing orange-to-crimson fill and a sculpted
 * white circular raised thumb — echoing the reference Credit limit bar & orange accent.
 */
@Composable
fun NeumorphicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
) {
    val neu = NeuTheme.colors
    val density = LocalDensity.current
    val thumbSize = 24.dp
    val trackHeight = 10.dp

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val halfThumb = with(density) { (thumbSize / 2).toPx() }
                    val usable = (size.width - halfThumb * 2f).coerceAtLeast(1f)
                    val newFraction = ((offset.x - halfThumb) / usable).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + newFraction * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val halfThumb = with(density) { (thumbSize / 2).toPx() }
                    val usable = (size.width - halfThumb * 2f).coerceAtLeast(1f)
                    val newFraction = ((change.position.x - halfThumb) / usable).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + newFraction * span)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Recessed horizontal groove
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = thumbSize / 2)
                .height(trackHeight)
                .neumorphicInset(cornerRadius = 999.dp, depth = 2.4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (fraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(neu.orangeTop, neu.crimsonTop),
                            ),
                        ),
                )
            }
        }

        // Sculpted raised white circular thumb with red center dot
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfThumb = thumbSize.toPx() / 2f
            val usable = (size.width - halfThumb * 2f).coerceAtLeast(0f)
            val cx = halfThumb + usable * fraction
            val cy = size.height / 2f

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val shPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = neu.shadow.copy(alpha = if (neu.isDark) 0.85f else 0.78f).toArgb()
                        maskFilter = BlurMaskFilter(5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawCircle(cx + 1.5.dp.toPx(), cy + 2.5.dp.toPx(), halfThumb, shPaint)

                    val hiPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = neu.highlight.copy(alpha = if (neu.isDark) 0.5f else 0.96f).toArgb()
                        maskFilter = BlurMaskFilter(4.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawCircle(cx - 1.5.dp.toPx(), cy - 1.5.dp.toPx(), halfThumb, hiPaint)
                }
            }

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(neu.surfaceTop, neu.surfaceBottom),
                    start = Offset(cx - halfThumb, cy - halfThumb),
                    end = Offset(cx + halfThumb, cy + halfThumb),
                ),
                radius = halfThumb,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = neu.rimLight,
                radius = halfThumb - 0.5.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(1.dp.toPx()),
            )
            drawCircle(
                color = neu.crimsonTop,
                radius = 4.dp.toPx(),
                center = Offset(cx, cy),
            )
        }
    }
}

/**
 * Recessed Neumorphic text input well keeping full semantics, autofill, keyboard options,
 * and visual transformations intact.
 */
@Composable
fun NeumorphicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    leadingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    cornerRadius: Dp = 15.dp,
) {
    val neu = NeuTheme.colors
    NeumorphicInsetWell(
        cornerRadius = cornerRadius,
        depth = 3.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(LocalContentColor provides neu.muted) {
                    leadingIcon()
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(color = neu.muted.copy(alpha = 0.72f)),
                        maxLines = if (singleLine) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    visualTransformation = visualTransformation,
                    textStyle = textStyle.copy(color = neu.ink),
                    cursorBrush = SolidColor(neu.crimsonTop),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
