package com.ringdo.app.presentation.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ringdo.app.domain.usecase.DayCount
import com.ringdo.app.presentation.theme.LocalIsRingDoDark
import com.ringdo.app.presentation.theme.ManropeFontFamily
import com.ringdo.app.presentation.theme.RingDoCardStyle
import kotlin.math.max

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val data = uiState.data

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Analytics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = viewModel::load) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        // Stat cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Completion Rate",
                    value = "${((data?.completionRate ?: 0f) * 100).toInt()}%",
                    color = Color(0xFF4CAF50)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Current Streak",
                    value = "🔥 ${data?.currentStreak ?: 0}",
                    color = Color(0xFFFF9800)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Longest Streak",
                    value = "⚡ ${data?.longestStreak ?: 0}",
                    color = Color(0xFF9C27B0)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Total Completed",
                    value = "${data?.totalCompleted ?: 0} / ${data?.totalSet ?: 0}",
                    color = Color(0xFF2196F3)
                )
            }
        }

        // Bar chart
        item {
            val isDark = LocalIsRingDoDark.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RingDoCardStyle.Shape,
                border = RingDoCardStyle.border(),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RingDoCardStyle.glassBrush())
                        .padding(16.dp)
                ) {
                    Text("Last 7 Days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(16.dp))

                    if (data?.last7DaysCounts != null) {
                        WeekBarChart(days = data.last7DaysCounts)
                    } else {
                        Text("No data available", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }

                    // Legend
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendItem(Color(0xFF4CAF50), "Answered")
                        LegendItem(Color(0xFFFF9800), "Snoozed")
                        LegendItem(Color(0xFFF44336), "Missed")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    val isDark = LocalIsRingDoDark.current
    Card(
        modifier = modifier,
        shape = RingDoCardStyle.Shape,
        border = RingDoCardStyle.border(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RingDoCardStyle.glassBrush(color))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                fontFamily = ManropeFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeekBarChart(days: List<DayCount>) {
    val maxVal = days.maxOfOrNull { it.answered + it.snoozed + it.missed } ?: 1
    val effectiveMax = max(maxVal, 1)

    val answeredColor = Color(0xFF4CAF50)
    val snoozedColor = Color(0xFFFF9800)
    val missedColor = Color(0xFFF44336)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.width(32.dp)
            ) {
                val total = (day.answered + day.snoozed + day.missed).toFloat()
                val barHeight = if (effectiveMax > 0) (total / effectiveMax) * 90 else 0f

                Canvas(modifier = Modifier.size(20.dp, barHeight.dp)) {
                    val w = size.width
                    val h = size.height
                    val answeredH = if (total > 0) (day.answered / total) * h else 0f
                    val snoozedH = if (total > 0) (day.snoozed / total) * h else 0f
                    val missedH = h - answeredH - snoozedH

                    var yOffset = h
                    if (answeredH > 0) {
                        yOffset -= answeredH
                        drawRoundRect(answeredColor, Offset(0f, yOffset), Size(w, answeredH), CornerRadius(4f))
                    }
                    if (snoozedH > 0) {
                        yOffset -= snoozedH
                        drawRoundRect(snoozedColor, Offset(0f, yOffset), Size(w, snoozedH), CornerRadius(4f))
                    }
                    if (missedH > 0) {
                        yOffset -= missedH
                        drawRoundRect(missedColor, Offset(0f, yOffset), Size(w, missedH), CornerRadius(4f))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(day.dayLabel, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
