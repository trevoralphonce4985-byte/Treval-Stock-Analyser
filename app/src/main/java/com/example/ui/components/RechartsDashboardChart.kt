package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.PortfolioProjectionResult
import com.example.service.ProjectionDataPoint
import com.example.ui.formatCurrency
import com.example.ui.theme.EmeraldGains
import com.example.ui.theme.AmberHold
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RechartsDashboardChart(
    projection: PortfolioProjectionResult,
    modifier: Modifier = Modifier
) {
    val points = projection.projectedYearsList
    if (points.isEmpty()) return

    // Find min and max for scaling
    val allValues = points.flatMap { listOf(it.conservativeValue, it.expectedValue, it.optimisticValue) }
    val maxVal = allValues.maxOrNull() ?: 100000.0
    val minVal = allValues.minOrNull() ?: 10000.0
    
    // Add 10% padding to bounds
    val diff = maxVal - minVal
    val yMax = maxVal + (diff * 0.12).coerceAtLeast(1000.0)
    val yMin = (minVal - (diff * 0.08)).coerceAtLeast(0.0)

    val primaryColor = MaterialTheme.colorScheme.primary
    val conservativeColor = AmberHold
    val optimisticColor = EmeraldGains
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    var activeYearIndex by remember { mutableStateOf<Int?>(null) }
    var touchX by remember { mutableStateOf(0f) }

    val activePoint = activeYearIndex?.let { points.getOrNull(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        // Chart Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "5-YEAR COMPOUND GROWTH PROJECTIONS",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = primaryColor,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Based on NSE historical trends + AI Sentiment vibe",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            // Legend indicators
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendItem("Conservative", conservativeColor)
                LegendItem("Expected Case", primaryColor)
                LegendItem("Optimistic (AI)", optimisticColor)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            // Main Drawing Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures(
                            onPress = { offset ->
                                val xStep = size.width / 5f
                                val idx = (offset.x / xStep).roundToInt().coerceIn(0, 5)
                                activeYearIndex = idx
                                touchX = offset.x
                            }
                        )
                    }
                    .pointerInput(points) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val xStep = size.width / 5f
                                val idx = (offset.x / xStep).roundToInt().coerceIn(0, 5)
                                activeYearIndex = idx
                                touchX = offset.x
                            },
                            onDrag = { change, _ ->
                                val xStep = size.width / 5f
                                val idx = (change.position.x / xStep).roundToInt().coerceIn(0, 5)
                                activeYearIndex = idx
                                touchX = change.position.x
                            },
                            onDragEnd = {
                                activeYearIndex = null
                            },
                            onDragCancel = {
                                activeYearIndex = null
                            }
                        )
                    }
            ) {
                val width = size.width
                val height = size.height
                val xStep = width / 5f
                val yScale = height / (yMax - yMin).toFloat()

                // Helper to map values to (x, y)
                fun getCoordinates(index: Int, value: Double): Offset {
                    val x = index * xStep
                    val y = (height - (value - yMin) * yScale).toFloat()
                    return Offset(x, y)
                }

                // 1. Draw Grid Lines
                val gridLinesCount = 4
                for (i in 0..gridLinesCount) {
                    val y = height * (i / gridLinesCount.toFloat())
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }

                for (i in 0..5) {
                    val x = i * xStep
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 1f
                    )
                }

                // 2. Draw Areas (Expected Case Shading - Recharts area style)
                val expectedAreaPath = Path().apply {
                    val startCoord = getCoordinates(0, points[0].expectedValue)
                    moveTo(startCoord.x, startCoord.y)
                    for (i in 1 until points.size) {
                        val coord = getCoordinates(i, points[i].expectedValue)
                        lineTo(coord.x, coord.y)
                    }
                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }
                drawPath(
                    path = expectedAreaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.22f), primaryColor.copy(alpha = 0.01f)),
                        startY = 0f,
                        endY = height
                    )
                )

                // 3. Draw Lines
                val consPath = Path()
                val expPath = Path()
                val optPath = Path()

                consPath.moveTo(getCoordinates(0, points[0].conservativeValue).x, getCoordinates(0, points[0].conservativeValue).y)
                expPath.moveTo(getCoordinates(0, points[0].expectedValue).x, getCoordinates(0, points[0].expectedValue).y)
                optPath.moveTo(getCoordinates(0, points[0].optimisticValue).x, getCoordinates(0, points[0].optimisticValue).y)

                for (i in 1 until points.size) {
                    val consCoord = getCoordinates(i, points[i].conservativeValue)
                    val expCoord = getCoordinates(i, points[i].expectedValue)
                    val optCoord = getCoordinates(i, points[i].optimisticValue)

                    consPath.lineTo(consCoord.x, consCoord.y)
                    expPath.lineTo(expCoord.x, expCoord.y)
                    optPath.lineTo(optCoord.x, optCoord.y)
                }

                // Draw Conservative
                drawPath(
                    path = consPath,
                    color = conservativeColor,
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f))
                )

                // Draw Expected
                drawPath(
                    path = expPath,
                    color = primaryColor,
                    style = Stroke(width = 3.2.dp.toPx())
                )

                // Draw Optimistic (AI)
                drawPath(
                    path = optPath,
                    color = optimisticColor,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // 4. Draw Interaction Overlay
                activeYearIndex?.let { index ->
                    val x = index * xStep
                    
                    // Vertical tracker line
                    drawLine(
                        color = primaryColor.copy(alpha = 0.4f),
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )

                    // Draw focus circles at each projection line
                    val cValue = points[index].conservativeValue
                    val eValue = points[index].expectedValue
                    val oValue = points[index].optimisticValue

                    val cCoord = getCoordinates(index, cValue)
                    val eCoord = getCoordinates(index, eValue)
                    val oCoord = getCoordinates(index, oValue)

                    // Conservative point
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = cCoord)
                    drawCircle(color = conservativeColor, radius = 3.dp.toPx(), center = cCoord, style = Stroke(width = 1.5.dp.toPx()))

                    // Expected point
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = eCoord)
                    drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = eCoord)

                    // Optimistic point
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = oCoord)
                    drawCircle(color = optimisticColor, radius = 3.dp.toPx(), center = oCoord, style = Stroke(width = 1.5.dp.toPx()))
                }
            }

            // Interactive Tooltip Card
            activePoint?.let { pt ->
                val alignment = if (touchX > 150f) Alignment.TopStart else Alignment.TopEnd
                Box(
                    modifier = Modifier
                        .align(alignment)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (pt.year == 0) "Starting Capital" else "Year ${pt.year} Horizon",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                        TooltipRow("Conservative", pt.conservativeValue, conservativeColor)
                        TooltipRow("Expected Case", pt.expectedValue, primaryColor)
                        TooltipRow("Optimistic (AI)", pt.optimisticValue, optimisticColor)
                    }
                }
            }
        }

        // X-Axis Labels
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = if (pt.year == 0) "Start" else "Yr ${pt.year}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (pt.year == activeYearIndex) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(36.dp)
                )
            }
        }

        // Help text
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "💡 Tap or slide across the chart to view year-by-year projections.",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LegendItem(text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun TooltipRow(label: String, value: Double, color: Color) {
    Row(
        modifier = Modifier.widthIn(min = 160.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(text = label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = formatCurrency(value).replace(".00", ""),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}
