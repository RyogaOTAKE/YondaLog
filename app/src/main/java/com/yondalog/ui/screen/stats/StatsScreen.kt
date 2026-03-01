package com.yondalog.ui.screen.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yondalog.data.model.MonthlyBookCount
import com.yondalog.ui.screen.common.BottomNavBar
import com.yondalog.ui.screen.common.BottomTab

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun StatsScreen(
    onBooks: () -> Unit,
    onMemos: () -> Unit,
    onSettings: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("読書ペース") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        bottomBar = {
            BottomNavBar(
                selected = BottomTab.STATS,
                onBooks = onBooks,
                onMemos = onMemos,
                onStats = { /* already here */ },
                onSettings = onSettings
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "読了: ${uiState.totalFinished}冊",
                style = MaterialTheme.typography.titleLarge
            )

            if (uiState.monthlyData.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "読了した本がまだありません",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 }
                    ) {
                        Text("月別", modifier = Modifier.padding(vertical = 12.dp))
                    }
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    ) {
                        Text("年別", modifier = Modifier.padding(vertical = 12.dp))
                    }
                }

                val currentData = if (selectedTab == 0) uiState.monthlyData else uiState.yearlyData
                MonthlyBarChart(
                    data = currentData,
                    showCumulative = selectedTab == 0,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(
    data: List<MonthlyBookCount>,
    showCumulative: Boolean = false,
    modifier: Modifier = Modifier,
    barWidth: Dp = 36.dp,
    chartBarHeight: Dp = 160.dp
) {
    if (data.isEmpty()) return

    val maxCount = data.maxOf { it.count }.coerceAtLeast(1)
    val cumulativeData = data.runningFold(0) { acc, item -> acc + item.count }.drop(1)
    val maxCumulative = cumulativeData.maxOrNull()?.coerceAtLeast(1) ?: 1
    val gap = 8.dp
    val countTextHeight = 18.dp

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val totalWidth = barWidth * data.size.toFloat() + gap * maxOf(0, data.size - 1).toFloat()

    Box(modifier = modifier.horizontalScroll(rememberScrollState())) {
        // バーチャート（Composeレイアウト）
        Row(
            modifier = Modifier.padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { item ->
                val barFraction = item.count.toFloat() / maxCount
                val barHeight = (chartBarHeight * barFraction).coerceAtLeast(2.dp)
                val spacerHeight = (chartBarHeight * (1f - barFraction)).coerceAtLeast(0.dp)
                val shortLabel = if (item.month.length >= 7) item.month.substring(5, 7) + "月" else item.month

                Column(
                    modifier = Modifier.width(barWidth),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.count.toString(),
                        fontSize = 11.sp,
                        color = onSurfaceVariantColor
                    )
                    Spacer(modifier = Modifier.height(spacerHeight))
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(barHeight)
                            .background(primaryColor, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                    Text(
                        text = shortLabel,
                        fontSize = 10.sp,
                        color = onSurfaceVariantColor
                    )
                }
            }
        }

        // 累積折れ線グラフ（Canvas オーバーレイ）
        if (showCumulative && cumulativeData.size > 1) {
            Canvas(
                modifier = Modifier
                    .width(totalWidth)
                    .height(chartBarHeight + countTextHeight)
            ) {
                val barWidthPx = barWidth.toPx()
                val gapPx = gap.toPx()
                val chartHeightPx = chartBarHeight.toPx()
                val topOffsetPx = countTextHeight.toPx()

                val points = cumulativeData.mapIndexed { i, cumulative ->
                    val centerX = i * (barWidthPx + gapPx) + barWidthPx / 2
                    val fraction = cumulative.toFloat() / maxCumulative
                    val y = topOffsetPx + chartHeightPx * (1f - fraction)
                    Offset(centerX, y)
                }

                val path = Path()
                path.moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { path.lineTo(it.x, it.y) }
                drawPath(
                    path = path,
                    color = tertiaryColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                points.forEach { point ->
                    drawCircle(color = tertiaryColor, radius = 4.dp.toPx(), center = point)
                    drawCircle(color = surfaceColor, radius = 2.dp.toPx(), center = point)
                }
            }
        }
    }
}
