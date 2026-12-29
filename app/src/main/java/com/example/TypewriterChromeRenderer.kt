package com.example

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/**
 * Photorealistic mechanical typewriter undercarriage renderer matching the carved porcelain slot
 * comb, cylindrical steel typebars, horizontal crossbars, and hinged spacebar brackets.
 */
fun DrawScope.drawTypewriterSkeleton(
    theme: TypewriterTheme,
    isNumpad: Boolean,
    leverVisibility: Float,
    slotCount: Int,
    rootOriginInRoot: Offset,
    keyAnchors: Map<String, MeasuredKeyAnchor>,
    keyPressProgress: Map<String, Float>,
    rowBottomYs: List<Float>,
) {
    if (leverVisibility <= 0.01f) return
    val alpha = leverVisibility

    val railLeft = size.width * 0.145f
    val railRight = size.width * 0.855f
    val railWidth = (railRight - railLeft).coerceAtLeast(1f)
    val slotTop = 8.dp.toPx()
    val slotHeight = 16.dp.toPx()
    val slotWidth = 4.6.dp.toPx()
    val leverWidth = 4.0.dp.toPx()
    val maxLeverDipPx = 7.dp.toPx()

    val count = slotCount.coerceAtLeast(10)
    val slotStep = railWidth / (count - 1).coerceAtLeast(1)

    // Precompute vertical anchor x positions to tie each key's depression to its nearest typebar.
    val anchorList = keyAnchors.entries.map { (id, anchor) ->
        Triple(
            id,
            anchor.centerInRoot.x - rootOriginInRoot.x,
            anchor.centerInRoot.y - rootOriginInRoot.y,
        )
    }

    val keyboardBottomY = (rowBottomYs.maxOrNull() ?: (size.height - 22.dp.toPx()))
    val rodEndY = (keyboardBottomY + 14.dp.toPx()).coerceAtMost(size.height - 4.dp.toPx())

    // 1. Recessed horizontal structural crossbars behind keys (extra prominent in Numpad & QWERTY).
    val crossbarYs = if (isNumpad) {
        if (rowBottomYs.size >= 3) {
            listOf(rowBottomYs[0] - 20.dp.toPx(), rowBottomYs[2] - 20.dp.toPx())
        } else {
            listOf(size.height * 0.28f, size.height * 0.62f)
        }
    } else {
        listOf(size.height * 0.34f, size.height * 0.63f)
    }

    crossbarYs.forEach { barY ->
        val barH = if (isNumpad) 9.5.dp.toPx() else 6.5.dp.toPx()
        val barLeft = size.width * (if (isNumpad) 0.14f else 0.08f)
        val barRight = size.width * (if (isNumpad) 0.86f else 0.92f)
        // Soft drop shadow cast onto porcelain chassis
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.13f * alpha),
            topLeft = Offset(barLeft, barY + 3.dp.toPx()),
            size = Size(barRight - barLeft, barH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        // Machined horizontal steel rail
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.leverHighlight.copy(alpha = alpha * 0.8f),
                    theme.leverBase.copy(alpha = alpha),
                    theme.leverShadow.copy(alpha = alpha),
                ),
                startY = barY,
                endY = barY + barH,
            ),
            topLeft = Offset(barLeft, barY),
            size = Size(barRight - barLeft, barH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
    }

    // 2. Riveted mechanical hinge mounting brackets underneath bottom row (spacebar / 0 row).
    val bracketCenters = listOf(size.width * 0.365f, size.width * 0.635f)
    val bracketTop = (keyboardBottomY - 6.dp.toPx()).coerceAtLeast(slotTop + slotHeight + 20.dp.toPx())
    val bracketW = 22.dp.toPx()
    val bracketH = 14.dp.toPx()
    bracketCenters.forEach { cx ->
        // Cast shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.16f * alpha),
            topLeft = Offset(cx - bracketW / 2f + 1.5.dp.toPx(), bracketTop + 2.5.dp.toPx()),
            size = Size(bracketW, bracketH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        // Steel mounting plate
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.leverBase.copy(alpha = alpha),
                    theme.leverHighlight.copy(alpha = alpha * 0.9f),
                    theme.leverShadow.copy(alpha = alpha),
                ),
                startY = bracketTop,
                endY = bracketTop + bracketH,
            ),
            topLeft = Offset(cx - bracketW / 2f, bracketTop),
            size = Size(bracketW, bracketH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        // Twin machined rivets
        listOf(-6.dp.toPx(), 6.dp.toPx()).forEach { dx ->
            drawCircle(
                color = theme.leverShadow.copy(alpha = alpha),
                radius = 2.1.dp.toPx(),
                center = Offset(cx + dx, bracketTop + bracketH * 0.5f),
            )
            drawCircle(
                color = theme.leverHighlight.copy(alpha = alpha * 0.85f),
                radius = 0.9.dp.toPx(),
                center = Offset(cx + dx - 0.5.dp.toPx(), bracketTop + bracketH * 0.5f - 0.5.dp.toPx()),
            )
        }
    }

    // 3. Individual deeply carved vertical capsule slots & cylindrical vertical typebars.
    for (i in 0 until count) {
        val slotX = railLeft + i * slotStep
        val isEdgeRod = i == 0 || i == count - 1
        val normalizedPos = i.toFloat() / (count - 1).coerceAtLeast(1)

        // Find nearest active pressed key so the corresponding steel lever dips dynamically!
        var localPress = 0f
        var nearestKeyBottom = rodEndY
        var minDist = Float.MAX_VALUE
        anchorList.forEach { (id, kx, ky) ->
            val d = kotlin.math.abs(kx - slotX)
            if (d < minDist) {
                minDist = d
                nearestKeyBottom = ky
            }
            if (d < slotStep * 1.15f) {
                val p = keyPressProgress[id] ?: 0f
                if (p > localPress) localPress = p
            }
        }

        val dip = localPress * maxLeverDipPx

        // Carved slot inner shadow (top dark -> bottom smooth gray bevel fade)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.combNotch.copy(alpha = alpha),
                    theme.combSlotBg.copy(alpha = alpha * 0.92f),
                    theme.chassisBottom.copy(alpha = alpha * 0.15f),
                ),
                startY = slotTop,
                endY = slotTop + slotHeight,
            ),
            topLeft = Offset(slotX - slotWidth / 2f, slotTop),
            size = Size(slotWidth, slotHeight),
            cornerRadius = CornerRadius(slotWidth / 2f, slotWidth / 2f),
        )
        // Bright subtle porcelain bottom rim catchlight inside each slot
        drawLine(
            color = theme.chassisBevelHighlight.copy(alpha = alpha * 0.55f),
            start = Offset(slotX - slotWidth * 0.4f, slotTop + slotHeight + 0.5.dp.toPx()),
            end = Offset(slotX + slotWidth * 0.4f, slotTop + slotHeight + 0.5.dp.toPx()),
            strokeWidth = 1f,
        )

        // Determine graceful bottom length of each push-rod (mimicking varied mechanical endings)
        val rodBaseBottom = when {
            isNumpad && (i % 3 == 1) -> rodEndY - 6.dp.toPx()
            isNumpad -> rodEndY - (if (i % 4 == 0) 2.dp.toPx() else 14.dp.toPx())
            i in listOf(2, 5, 10, 13) -> rodEndY + 1.dp.toPx()
            isEdgeRod -> (keyboardBottomY - 12.dp.toPx()).coerceAtLeast(slotTop + slotHeight + 40.dp.toPx())
            normalizedPos in 0.25f..0.75f -> keyboardBottomY - 8.dp.toPx()
            else -> keyboardBottomY - 14.dp.toPx()
        }.coerceAtLeast(nearestKeyBottom * 0.55f)

        val rodTopY = slotTop + 3.dp.toPx() + dip
        val rodBottomY = rodBaseBottom + dip * 0.45f
        val topCurveOffsetX = if (i < count / 2) -1.2.dp.toPx() else 1.2.dp.toPx()

        // Cast shadow angled bottom-right behind each cylindrical typebar
        val shadowPath = Path().apply {
            moveTo(slotX + 2.5.dp.toPx(), rodTopY + 2.dp.toPx())
            lineTo(slotX + topCurveOffsetX + 2.5.dp.toPx(), rodBottomY + 2.dp.toPx())
        }
        drawPath(
            path = shadowPath,
            color = Color.Black.copy(alpha = 0.20f * alpha),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = leverWidth * 1.05f,
                cap = StrokeCap.Round,
            ),
        )

        // Slightly curved / tapered metallic typebar shaft emerging from inside the slot
        val shaftLeft = slotX - leverWidth / 2f + (topCurveOffsetX * 0.3f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    theme.leverShadow.copy(alpha = alpha),
                    theme.leverHighlight.copy(alpha = alpha),
                    theme.leverBase.copy(alpha = alpha),
                    theme.leverShadow.copy(alpha = alpha * 0.95f),
                ),
                startX = shaftLeft,
                endX = shaftLeft + leverWidth,
            ),
            topLeft = Offset(shaftLeft, rodTopY),
            size = Size(leverWidth, (rodBottomY - rodTopY).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(leverWidth / 2f, leverWidth / 2f),
        )

        // Tiny bright hinge rivet halfway up outer typebar rods
        if (i % 4 == 1) {
            val rivetY = slotTop + slotHeight + 48.dp.toPx() + dip * 0.5f
            if (rivetY < rodBottomY - 12.dp.toPx()) {
                drawCircle(
                    color = theme.leverShadow.copy(alpha = alpha),
                    radius = 2.6.dp.toPx(),
                    center = Offset(shaftLeft + leverWidth / 2f, rivetY),
                )
                drawCircle(
                    color = theme.leverHighlight.copy(alpha = alpha),
                    radius = 1.2.dp.toPx(),
                    center = Offset(shaftLeft + leverWidth / 2f - 0.5.dp.toPx(), rivetY - 0.5.dp.toPx()),
                )
            }
        }
    }

    // 4. Outer delicate vertical guide bars supporting Q / A / Shift and P / L / Backspace edges
    val outerXs = listOf(size.width * 0.08f, size.width * 0.92f)
    outerXs.forEach { ox ->
        val topY = size.height * 0.22f
        val botY = keyboardBottomY - 22.dp.toPx()
        if (botY > topY) {
            drawLine(
                color = Color.Black.copy(alpha = 0.14f * alpha),
                start = Offset(ox + 2.dp.toPx(), topY + 2.dp.toPx()),
                end = Offset(ox + 2.dp.toPx(), botY + 2.dp.toPx()),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(theme.leverShadow, theme.leverHighlight, theme.leverShadow),
                    startX = ox - 1.5.dp.toPx(),
                    endX = ox + 1.5.dp.toPx(),
                ),
                topLeft = Offset(ox - 1.5.dp.toPx(), topY),
                size = Size(3.dp.toPx(), botY - topY),
            )
        }
    }
}
