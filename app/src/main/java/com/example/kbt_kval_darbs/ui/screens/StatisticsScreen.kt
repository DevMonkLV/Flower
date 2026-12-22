package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.DiaryStatistics
import com.example.kbt_kval_darbs.data.models.StatsTimeframe
import com.example.kbt_kval_darbs.data.models.diaryStatistics
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatisticsScreen(modifier: Modifier = Modifier, entries: List<CbtEntry>) {
    var timeframe by rememberSaveable { mutableStateOf(StatsTimeframe.ALL) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val stats by produceState<DiaryStatistics?>(null, entries, timeframe, today) {
        value = withContext(Dispatchers.Default) { diaryStatistics(entries, timeframe, today, zone) }
    }
    val locale = LocalConfiguration.current.locales[0]
    val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }
    val monthly = timeframe == StatsTimeframe.ALL
    val date = if (monthly) DateTimeFormatter.ofPattern("MMM uuuu", locale)
        else DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.nav_stats), style = MaterialTheme.typography.headlineMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((option, caption) in listOf(
                StatsTimeframe.WEEK to R.string.filter_week,
                StatsTimeframe.MONTH to R.string.filter_month,
                StatsTimeframe.ALL to R.string.filter_all
            )) {
                FilterChip(timeframe == option, { timeframe = option }, { Text(stringResource(caption)) })
            }
        }
        val summary = stats
        if (summary == null) {
            CircularProgressIndicator()
            return@Column
        }
        StatCard(R.string.stats_proportion_title) {
            StatLine(stringResource(R.string.stats_today), number.format(summary.todayCount))
            StatLine(stringResource(R.string.stats_filtered_total), number.format(summary.inPeriod))
            StatLine(stringResource(R.string.stats_filled_entries), number.format(summary.completed))
        }
        StatCard(R.string.stats_anxiety) {
            val before = summary.averageBefore
            val after = summary.averageAfter
            if (before == null || after == null) {
                Text(stringResource(R.string.no_completed_measurements))
            } else {
                StatLine(stringResource(R.string.initial_anxiety_level), number.format(before))
                StatLine(stringResource(R.string.current_anxiety_level), number.format(after))
            }
        }
        StatCard(if (monthly) R.string.chart_monthly else R.string.chart_daily) {
            if (summary.activity.isEmpty()) {
                Text(stringResource(R.string.stats_no_data))
            } else {
                val bars = summary.activity
                val ink = MaterialTheme.colorScheme.primary
                val baseline = MaterialTheme.colorScheme.outlineVariant
                Canvas(Modifier.fillMaxWidth().height(100.dp)) {
                    val peak = bars.maxOf { it.second }.coerceAtLeast(1)
                    val barWidth = size.width / bars.size
                    drawLine(baseline, Offset(0f, size.height), Offset(size.width, size.height))
                    bars.forEachIndexed { index, (_, count) ->
                        if (count > 0) {
                            val x = barWidth * (index + 0.5f)
                            drawLine(ink, Offset(x, size.height), Offset(x, size.height * (1f - count.toFloat() / peak)),
                                strokeWidth = (barWidth * 0.7f).coerceIn(1f, 20.dp.toPx()))
                        }
                    }
                }
                StatLine(date.format(bars.first().first), date.format(bars.last().first))
                TextButton(onClick = { showResults = !showResults }) {
                    Text(stringResource(if (showResults) R.string.hide_chart_values else R.string.show_chart_values))
                }
                if (showResults) bars.filter { it.second > 0 }.forEach { (period, count) ->
                    StatLine(date.format(period), number.format(count))
                }
            }
        }
        StatCard(R.string.stats_top_regions) {
            if (summary.bodyAreas.isEmpty()) Text(stringResource(R.string.stats_no_data))
            summary.bodyAreas.forEach { (region, count) ->
                StatLine(stringResource(region.labelRes), number.format(count))
            }
        }
    }
}

@Composable
private fun StatCard(title: Int, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Text(value)
    }
}
