package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GeethaBrandBlueBright
import com.example.ui.theme.GeethaBrandYellow
import com.example.ui.theme.MichromaFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * Clean single-band Geetha Restaurant G emblem:
 * - Pure white curved background with pure white outline (no dark shadow, no brown frame)
 * - Single thick curved golden-yellow G arc (NO inner second C arc) with rounded caps
 * - Crisp cobalt-blue curved horizontal crossbar & right stem
 * - Optional emerald-teal "Pure Veg." label directly below
 */
@Composable
fun GeethaStoreLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    showPureVegLabel: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = if (size >= 60.dp) 6.dp else 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.12f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    val goldMain = Color(0xFFF2B318)
                    val blueBar = Color(0xFF1D56C2)

                    // Single thick curved golden-yellow G arc (no inner second C arc)
                    val outerStroke = w * 0.165f
                    val outerRadius = w * 0.365f
                    val outerTopLeft = Offset(cx - outerRadius, cy - outerRadius)
                    val outerArcSize = Size(outerRadius * 2f, outerRadius * 2f)

                    drawArc(
                        color = goldMain,
                        startAngle = 14f,
                        sweepAngle = 306f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerArcSize,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                    )

                    // Crisp cobalt-blue rounded horizontal crossbar + vertical right stem
                    val barH = w * 0.125f
                    val barLeft = cx - w * 0.01f
                    val barRight = cx + outerRadius + outerStroke * 0.50f
                    val barTop = cy - barH * 0.50f
                    val barWidth = barRight - barLeft
                    val barCorner = CornerRadius(barH / 2f, barH / 2f)

                    val stemW = barH
                    val stemLeft = barRight - stemW
                    val stemHeight = h * 0.22f

                    drawRoundRect(
                        color = blueBar,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barH),
                        cornerRadius = barCorner
                    )
                    drawRoundRect(
                        color = blueBar,
                        topLeft = Offset(stemLeft, barTop),
                        size = Size(stemW, stemHeight),
                        cornerRadius = barCorner
                    )
                }
            }
        }
        if (showPureVegLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text(
                    text = "Pure Veg.",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = Color(0xFF198C70),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Curved vector recreation of the real Geetha Restaurant signboard wordmark:
 * - G, 1st E (3 horizontal bars), T, H, A (crossbar-less chevron) in electric/cobalt blue
 * - 2nd E (3 horizontal bars) in vibrant signboard yellow
 * - "RESTAURANT" (or station suffix) in matching wide geometric yellow font
 */
@Composable
fun GeethaSignatureWordmark(
    modifier: Modifier = Modifier,
    letterHeight: Dp = 26.dp,
    secondaryText: String = "RESTAURANT",
    secondaryFontSize: TextUnit = 13.sp,
    secondaryLetterSpacing: TextUnit = 3.2.sp,
    blueColor: Color = GeethaBrandBlueBright,
    yellowColor: Color = GeethaBrandYellow,
    stacked: Boolean = false,
    onWhitePill: Boolean = false
) {
    val markWidth = letterHeight * 7.25f

    val content: @Composable () -> Unit = {
        if (stacked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GeethaLettersCanvas(
                    blueColor = blueColor,
                    yellowColor = yellowColor,
                    modifier = Modifier
                        .width(markWidth)
                        .height(letterHeight)
                )
                Spacer(modifier = Modifier.height(if (letterHeight < 18.dp) 1.dp else 5.dp))
                Text(
                    text = secondaryText,
                    fontFamily = MichromaFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = secondaryFontSize,
                    letterSpacing = secondaryLetterSpacing,
                    color = yellowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GeethaLettersCanvas(
                    blueColor = blueColor,
                    yellowColor = yellowColor,
                    modifier = Modifier
                        .width(markWidth)
                        .height(letterHeight)
                )
                Text(
                    text = secondaryText,
                    fontFamily = MichromaFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = secondaryFontSize,
                    letterSpacing = 1.4.sp,
                    color = yellowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (onWhitePill) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(50),
            color = Color.White,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
private fun GeethaLettersCanvas(
    blueColor: Color,
    yellowColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val u = size.height
        val sw = u * 0.19f
        val half = sw / 2f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // 1. G — BLUE (smooth curved contour, zero sharp vertices)
        val gLeft = half
        val gRight = 1.18f * u - half
        val gTop = half
        val gBottom = u - half
        val gPath = Path().apply {
            moveTo(gRight, gTop + u * 0.08f)
            quadraticTo(gLeft + u * 0.62f, gTop - u * 0.04f, gLeft + u * 0.24f, gTop)
            cubicTo(gLeft, gTop, gLeft, gTop + u * 0.12f, gLeft, u * 0.50f)
            cubicTo(gLeft, gBottom - u * 0.12f, gLeft, gBottom, gLeft + u * 0.24f, gBottom)
            lineTo(gRight - u * 0.14f, gBottom)
            cubicTo(gRight, gBottom, gRight, gBottom - u * 0.10f, gRight, u * 0.56f)
            lineTo(gLeft + u * 0.54f, u * 0.56f)
        }
        drawPath(gPath, color = blueColor, style = stroke)

        // Helper for the iconic pill-rounded 3-horizontal-bar 'E'
        fun drawThreeBarE(startX: Float, width: Float, color: Color) {
            val barH = sw * 0.92f
            val rad = CornerRadius(barH / 2f, barH / 2f)
            val ys = listOf(0f, (u - barH) / 2f, u - barH)
            ys.forEach { y ->
                drawRoundRect(
                    color = color,
                    topLeft = Offset(startX, y),
                    size = Size(width, barH),
                    cornerRadius = rad
                )
            }
        }

        // 2. First E — BLUE
        drawThreeBarE(startX = 1.38f * u, width = 0.92f * u, color = blueColor)

        // 3. Second E — YELLOW
        drawThreeBarE(startX = 2.54f * u, width = 0.92f * u, color = yellowColor)

        // 4. T — BLUE
        val tLeft = 3.68f * u + half
        val tRight = 4.74f * u - half
        val tMid = (tLeft + tRight) / 2f
        drawLine(
            color = blueColor,
            start = Offset(tLeft, half),
            end = Offset(tRight, half),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = blueColor,
            start = Offset(tMid, half),
            end = Offset(tMid, u - half),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )

        // 5. H — BLUE
        val hLeft = 4.94f * u + half
        val hRight = 5.96f * u - half
        drawLine(
            color = blueColor,
            start = Offset(hLeft, half),
            end = Offset(hLeft, u - half),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = blueColor,
            start = Offset(hRight, half),
            end = Offset(hRight, u - half),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = blueColor,
            start = Offset(hLeft, u * 0.50f),
            end = Offset(hRight, u * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )

        // 6. A — BLUE crossbar-less rounded chevron
        val aLeft = 6.16f * u + half
        val aRight = 7.18f * u - half
        val aMid = (aLeft + aRight) / 2f
        val aPath = Path().apply {
            moveTo(aLeft, u - half)
            lineTo(aMid, half)
            lineTo(aRight, u - half)
        }
        drawPath(aPath, color = blueColor, style = stroke)
    }
}
