package com.example.kbt_kval_darbs.data.models

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class StatsTimeframe(val days: Long?) { WEEK(7), MONTH(30), ALL(null) }

data class DiaryStatistics(
    val todayCount: Int,
    val inPeriod: Int,
    val completed: Int,
    val averageBefore: Double?,
    val averageAfter: Double?,
    val bodyAreas: List<Pair<Body, Int>>,
    val activity: List<Pair<LocalDate, Int>>
)

fun diaryStatistics(
    entries: List<CbtEntry>,
    timeframe: StatsTimeframe,
    today: LocalDate,
    zone: ZoneId
): DiaryStatistics {
    val dates = entries.map { entry ->
        entry to Instant.ofEpochMilli(entry.createdAt).atZone(zone).toLocalDate()
    }
    val start = timeframe.days?.let { today.minusDays(it - 1) }
    val period = dates.filter { (_, date) -> date <= today && (start == null || date >= start) }
    val completed = period.map { it.first }.filterNot { it.isPending }
    val bodies = period.flatMap { it.first.bodyParts }.groupingBy { it }.eachCount().toList()
        .sortedWith(compareByDescending<Pair<Body, Int>> { it.second }.thenBy { it.first.ordinal })
        .take(3)

    val buckets = if (period.isEmpty()) {
        emptyList()
    } else if (start != null) {
        val daily = period.groupingBy { it.second }.eachCount()
        generateSequence(start) { day -> day.plusDays(1).takeUnless { it > today } }
            .map { it to daily.getOrDefault(it, 0) }.toList()
    } else {
        val monthly = period.groupingBy { YearMonth.from(it.second) }.eachCount()
        val firstMonth = monthly.keys.minOrNull() ?: YearMonth.from(today)
        val lastMonth = YearMonth.from(today)
        generateSequence(firstMonth) { month -> month.plusMonths(1).takeUnless { it > lastMonth } }
            .map { it.atDay(1) to monthly.getOrDefault(it, 0) }.toList()
    }

    return DiaryStatistics(
        todayCount = dates.count { (_, date) -> date == today },
        inPeriod = period.size,
        completed = completed.size,
        averageBefore = completed.takeIf { it.isNotEmpty() }?.map { it.initialAnxiety }?.average(),
        averageAfter = completed.takeIf { it.isNotEmpty() }?.map { it.finalAnxiety }?.average(),
        bodyAreas = bodies,
        activity = buckets
    )
}
