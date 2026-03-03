package com.yondalog.ui.screen.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MonthlyBookCount
import com.yondalog.ui.screen.common.BottomNavBar
import com.yondalog.ui.screen.common.BottomTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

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
                val selectedPeriodForTab = uiState.selectedPeriodKey?.takeIf {
                    (selectedTab == 0 && isYearMonthKey(it)) || (selectedTab == 1 && isYearKey(it))
                }
                if (selectedTab == 0) {
                    Text(
                        text = "表示期間: ${buildMonthlyPeriodLabel(currentData)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MonthlyBarChart(
                    data = currentData,
                    isMonthly = selectedTab == 0,
                    selectedPeriod = selectedPeriodForTab,
                    onPeriodTap = { period -> viewModel.selectPeriod(period.month, selectedTab == 0) },
                    showCumulative = selectedTab == 0,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedPeriodForTab != null) {
                    Text(
                        text = "${uiState.selectedPeriodLabel ?: selectedPeriodForTab} の読了本 (${uiState.selectedFinishedBooks.size}冊)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (uiState.selectedFinishedBooks.isEmpty()) {
                        Text(
                            text = "この期間に読了した本はありません",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.selectedFinishedBooks, key = { it.id }) { book ->
                                FinishedBookRow(book = book)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(
    data: List<MonthlyBookCount>,
    isMonthly: Boolean,
    selectedPeriod: String? = null,
    onPeriodTap: (MonthlyBookCount) -> Unit = {},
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
    val yearLabelHeight = 14.dp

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
            data.forEachIndexed { index, item ->
                val barFraction = item.count.toFloat() / maxCount
                val barHeight = (chartBarHeight * barFraction).coerceAtLeast(2.dp)
                val spacerHeight = (chartBarHeight * (1f - barFraction)).coerceAtLeast(0.dp)
                val isSelected = selectedPeriod == item.month
                val previousMonth = data.getOrNull(index - 1)?.month
                val yearMarker = if (isMonthly) buildYearMarkerLabel(item.month, previousMonth) else null
                val shortLabel = when {
                    isMonthly -> buildMonthlyTickLabel(item.month)
                    item.month.length == 4 -> "${item.month}年"
                    else -> item.month
                }

                Column(
                    modifier = Modifier
                        .width(barWidth)
                        .clickable { onPeriodTap(item) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = yearMarker ?: "",
                        fontSize = 9.sp,
                        color = onSurfaceVariantColor,
                        modifier = Modifier.height(yearLabelHeight)
                    )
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
                            .background(
                                color = if (isSelected) tertiaryColor else primaryColor,
                                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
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
                    .pointerInput(data, barWidth, gap) {
                        val barWidthPx = barWidth.toPx()
                        val gapPx = gap.toPx()
                        detectTapGestures { tapOffset ->
                            val tappedIndex = data.indices.minByOrNull { i ->
                                val centerX = i * (barWidthPx + gapPx) + barWidthPx / 2f
                                abs(tapOffset.x - centerX)
                            } ?: return@detectTapGestures
                            onPeriodTap(data[tappedIndex])
                        }
                    }
            ) {
                val barWidthPx = barWidth.toPx()
                val gapPx = gap.toPx()
                val chartHeightPx = chartBarHeight.toPx()
                val topOffsetPx = countTextHeight.toPx() + yearLabelHeight.toPx()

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

@Composable
private fun FinishedBookRow(book: BookEntity) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = book.title, style = MaterialTheme.typography.bodyLarge)
        if (!book.author.isNullOrBlank()) {
            Text(
                text = book.author.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "読了日: ${book.finishedAt?.let(::formatStatsDate) ?: "-"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildMonthlyPeriodLabel(data: List<MonthlyBookCount>): String {
    val first = data.firstOrNull()?.month ?: return "-"
    val last = data.lastOrNull()?.month ?: return "-"
    val start = formatYearMonthSlash(first)
    val end = formatYearMonthSlash(last)
    return if (start == end) start else "$start〜$end"
}

private fun buildMonthlyTickLabel(month: String): String {
    val parsed = parseYearMonth(month) ?: return month
    val (_, monthNumber) = parsed
    return "${monthNumber.toIntOrNull() ?: monthNumber}月"
}

private fun buildYearMarkerLabel(month: String, previousMonth: String?): String? {
    val parsed = parseYearMonth(month) ?: return null
    val (year, _) = parsed
    val previousYear = parseYearMonth(previousMonth ?: "")?.first
    return if (previousYear != year) year else null
}

private fun formatYearMonthSlash(value: String): String {
    val parsed = parseYearMonth(value) ?: return value
    val (year, monthNumber) = parsed
    return "$year/$monthNumber"
}

private fun parseYearMonth(value: String): Pair<String, String>? {
    if (value.length != 7 || value[4] != '-') return null
    val year = value.substring(0, 4)
    val month = value.substring(5, 7)
    return if (year.all(Char::isDigit) && month.all(Char::isDigit)) year to month else null
}

private fun isYearMonthKey(value: String): Boolean {
    return parseYearMonth(value) != null
}

private fun isYearKey(value: String): Boolean {
    return value.length == 4 && value.all(Char::isDigit)
}

private val statsDateFormatter = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

private fun formatStatsDate(timestamp: Long): String {
    return statsDateFormatter.format(Date(timestamp))
}
