package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Holding
import com.example.ui.formatCurrency
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.sqrt

// Donut segment data class
data class DonutSegment(
    val label: String,
    val value: Double,
    val percentage: Double,
    val color: Color,
    val startAngle: Float,
    val sweepAngle: Float
)

val DonutColors = listOf(
    Color(0xFFD0BCFF), // SophisticatedPrimary
    Color(0xFF81C784), // SophisticatedSecondary
    Color(0xFF4DD0E1), // Cyan
    Color(0xFFFFB74D), // Soft Orange
    Color(0xFFF06292), // Coral Pink
    Color(0xFFBA68C8), // Muted Purple
    Color(0xFFE57373), // Muted Red
    Color(0xFF9CCC65), // Light Green
    Color(0xFFB0BEC5)  // Blue Grey
)

@Composable
fun PortfolioDonutChart(
    holdings: List<Holding>,
    modifier: Modifier = Modifier
) {
    if (holdings.isEmpty()) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ),
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "PORTFOLIO DISTRIBUTION",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No holding data available yet.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Upload a portfolio PDF to visualize asset distribution.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    // Process holdings to top 5 + Others
    val totalValue = holdings.sumOf { it.marketValue }
    val sortedHoldings = holdings.sortedByDescending { it.marketValue }

    val segments = remember(holdings, totalValue) {
        val list = mutableListOf<DonutSegment>()
        var currentAngle = -90f // Start from top (12 o'clock)

        if (sortedHoldings.size <= 6) {
            sortedHoldings.forEachIndexed { index, holding ->
                val pct = if (totalValue > 0) (holding.marketValue / totalValue) * 100.0 else 0.0
                val sweep = (pct / 100.0 * 360f).toFloat()
                list.add(
                    DonutSegment(
                        label = holding.ticker,
                        value = holding.marketValue,
                        percentage = pct,
                        color = DonutColors[index % DonutColors.size],
                        startAngle = currentAngle,
                        sweepAngle = sweep
                    )
                )
                currentAngle += sweep
            }
        } else {
            // Keep top 5, group rest as Others
            val topFive = sortedHoldings.take(5)
            val othersValue = sortedHoldings.drop(5).sumOf { it.marketValue }

            topFive.forEachIndexed { index, holding ->
                val pct = if (totalValue > 0) (holding.marketValue / totalValue) * 100.0 else 0.0
                val sweep = (pct / 100.0 * 360f).toFloat()
                list.add(
                    DonutSegment(
                        label = holding.ticker,
                        value = holding.marketValue,
                        percentage = pct,
                        color = DonutColors[index % DonutColors.size],
                        startAngle = currentAngle,
                        sweepAngle = sweep
                    )
                )
                currentAngle += sweep
            }

            if (othersValue > 0) {
                val pct = (othersValue / totalValue) * 100.0
                val sweep = (pct / 100.0 * 360f).toFloat()
                list.add(
                    DonutSegment(
                        label = "Others",
                        value = othersValue,
                        percentage = pct,
                        color = DonutColors[5 % DonutColors.size],
                        startAngle = currentAngle,
                        sweepAngle = sweep
                    )
                )
            }
        }
        list
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PORTFOLIO DISTRIBUTION",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Donut Canvas Area
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .pointerInput(segments) {
                        detectTapGestures { tapOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val x = tapOffset.x - center.x
                            val y = tapOffset.y - center.y
                            val distance = sqrt(x * x + y * y)

                            // Check if the tap is inside the donut ring
                            val outerRadius = size.width / 2f
                            val innerRadius = outerRadius - 24.dp.toPx()

                            if (distance in innerRadius..outerRadius) {
                                var angle = Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat()
                                if (angle < 0) {
                                    angle += 360f
                                }
                                // Adjust angle to correspond with our starting position (-90 deg is 270 deg)
                                var adjustedAngle = angle - 270f
                                if (adjustedAngle < 0) {
                                    adjustedAngle += 360f
                                }

                                // Find tapped segment
                                var foundIndex: Int? = null
                                for (i in segments.indices) {
                                    val seg = segments[i]
                                    // Map start angle to [0, 360] relative to top
                                    var segStart = seg.startAngle + 90f
                                    if (segStart < 0) segStart += 360f
                                    val segEnd = segStart + seg.sweepAngle

                                    if (segEnd > 360f) {
                                        // Wraps around 360
                                        if (adjustedAngle >= segStart || adjustedAngle <= (segEnd - 360f)) {
                                            foundIndex = i
                                            break
                                        }
                                    } else {
                                        if (adjustedAngle in segStart..segEnd) {
                                            foundIndex = i
                                            break
                                        }
                                    }
                                }

                                selectedIndex = if (selectedIndex == foundIndex) null else foundIndex
                            } else {
                                selectedIndex = null
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 24.dp.toPx()
                    val arcSize = size.width - strokeWidth
                    val arcSizeObj = Size(arcSize, arcSize)
                    val offset = Offset(strokeWidth / 2f, strokeWidth / 2f)

                    segments.forEachIndexed { index, segment ->
                        val isSelected = selectedIndex == index
                        val widthFactor = if (isSelected) 1.25f else 1.0f
                        drawArc(
                            color = segment.color,
                            startAngle = segment.startAngle,
                            sweepAngle = segment.sweepAngle,
                            useCenter = false,
                            topLeft = offset,
                            size = arcSizeObj,
                            style = Stroke(width = strokeWidth * widthFactor, cap = StrokeCap.Butt)
                        )
                    }
                }

                // Center content inside the donut
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    if (selectedIndex != null && selectedIndex!! < segments.size) {
                        val activeSegment = segments[selectedIndex!!]
                        Text(
                            text = activeSegment.label,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeSegment.color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(Locale.ROOT, "%.1f%%", activeSegment.percentage),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formatCurrency(activeSegment.value),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "TOTAL VALUE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = formatCurrency(totalValue),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Text(
                            text = "${holdings.size} Assets",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Legends List
            val chunkedSegments = segments.chunked(3)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                chunkedSegments.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowItems.forEach { segment ->
                            val index = segments.indexOf(segment)
                            val isSelected = selectedIndex == index
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clickable {
                                        selectedIndex = if (isSelected) null else index
                                    }
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) segment.color else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(
                                        color = if (isSelected) segment.color.copy(alpha = 0.08f) else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(segment.color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${segment.label} (${String.format(Locale.ROOT, "%.0f%%", segment.percentage)})",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) segment.color else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
