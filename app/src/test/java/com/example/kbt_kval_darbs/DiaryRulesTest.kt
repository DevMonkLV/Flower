package com.example.kbt_kval_darbs

import com.example.kbt_kval_darbs.data.models.Body
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.DIARY_FIELD_CHARACTER_LIMIT
import com.example.kbt_kval_darbs.data.transfer.DiaryCsvLimitException
import com.example.kbt_kval_darbs.data.models.SafetyBehavior
import com.example.kbt_kval_darbs.data.models.StatsTimeframe
import com.example.kbt_kval_darbs.data.models.diaryStatistics
import com.example.kbt_kval_darbs.data.transfer.DiaryCsv
import com.example.kbt_kval_darbs.reminders.ReflectionReminder
import com.example.kbt_kval_darbs.ui.screens.EntriesTab
import com.example.kbt_kval_darbs.ui.screens.filterEntries
import java.io.StringReader
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class DiaryRulesTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 8)

    @Test
    fun currentCsvRoundTripsQuotedMultilineLatvianTextAndZeroAnxiety() {
        val entry = CbtEntry(
            id = 12, situation = "Pārbaude \"ABC\"\r\nOtrā rinda", prediction = "Pirmā, otrā",
            initialAnxiety = 95, bodyParts = setOf(Body.CHEST, Body.HEAD), isPending = false,
            safetyBehaviors = setOf(SafetyBehavior.OTHER), otherBehavior = "Izvēle",
            actualOutcome = "Viss kārtībā", learnedLesson = "Piezīme\nTurpinājums",
            finalAnxiety = 0, createdAt = 10, completedAt = 20
        )
        assertEquals(listOf(entry.copy(id = 0)), DiaryCsv.read(StringReader(DiaryCsv.encode(listOf(entry)))))
    }

    @Test
    fun csvRejectsWrongHeaderAndUnclosedQuote() {
        assertThrows(IllegalArgumentException::class.java) {
            DiaryCsv.read(StringReader("legacy,header\n"))
        }
        val header = DiaryCsv.encode(emptyList())
        assertThrows(IllegalArgumentException::class.java) {
            DiaryCsv.read(StringReader(header + "\"unfinished"))
        }
    }

    @Test
    fun csvEnforcesTheSameFieldLimitInBothDirections() {
        val atLimit = "ā".repeat(DIARY_FIELD_CHARACTER_LIMIT)
        val entry = CbtEntry(situation = atLimit, prediction = "", createdAt = 42)
        val encoded = DiaryCsv.encode(listOf(entry))
        assertEquals(listOf(entry), DiaryCsv.read(StringReader(encoded)))
        assertThrows(DiaryCsvLimitException::class.java) {
            DiaryCsv.encode(listOf(entry.copy(situation = atLimit + "ā")))
        }
        assertThrows(DiaryCsvLimitException::class.java) {
            DiaryCsv.read(StringReader(encoded.replace(atLimit, atLimit + "ā")))
        }
    }

    @Test
    fun csvRejectsAnOversizedTransferOnBothExportAndImport() {
        val field = "\"".repeat(DIARY_FIELD_CHARACTER_LIMIT)
        val entry = CbtEntry(situation = field, prediction = "", createdAt = 42)
        val header = DiaryCsv.encode(emptyList())
        val row = DiaryCsv.encode(listOf(entry)).removePrefix(header)
        val countOverLimit = (DiaryCsv.MAX_CHARACTERS - header.length) / row.length + 1
        assertThrows(DiaryCsvLimitException::class.java) {
            DiaryCsv.encode(List(countOverLimit) { entry })
        }
        assertThrows(DiaryCsvLimitException::class.java) {
            DiaryCsv.read(StringReader(header + row.repeat(countOverLimit)))
        }
    }

    @Test
    fun averagesUseCompletedEntriesAndAllTimeGraphKeepsOlderMonths() {
        val pending = entry(today, initial = 100)
        val complete = entry(today.minusDays(1), initial = 80).copy(isPending = false, finalAnxiety = 20)
        val older = entry(today.minusMonths(4), initial = 60)
        val week = diaryStatistics(listOf(pending, complete, older), StatsTimeframe.WEEK, today, zone)
        assertEquals(2, week.inPeriod)
        assertEquals(1, week.completed)
        assertEquals(80.0, checkNotNull(week.averageBefore), 0.0)
        assertEquals(20.0, checkNotNull(week.averageAfter), 0.0)
        assertEquals(7, week.activity.size)
        val all = diaryStatistics(listOf(pending, complete, older), StatsTimeframe.ALL, today, zone)
        assertEquals(3, all.activity.sumOf { it.second })
        assertEquals(today.minusMonths(4).withDayOfMonth(1), all.activity.first().first)
    }

    @Test
    fun reminderUsesNextLocalDayAfterTheSelectedTime() {
        val now = ZonedDateTime.of(2026, 12, 8, 20, 1, 0, 0, ZoneId.of("Europe/Riga"))
        assertEquals(now.toLocalDate().plusDays(1), ReflectionReminder.nextReminder(now, 20 * 60).toLocalDate())
        assertEquals(now.toLocalDate(), ReflectionReminder.nextReminder(now, 21 * 60).toLocalDate())
    }

    private fun entry(date: LocalDate, initial: Int) = CbtEntry(
        situation = "Synthetic", prediction = "", initialAnxiety = initial,
        createdAt = date.atStartOfDay(zone).toInstant().toEpochMilli()
    )

    @Test
    fun todayCountsAllStatusesByDeviceDate() {
        val localZone = ZoneId.of("Europe/Riga")
        val midnight = today.atStartOfDay(localZone).toInstant().toEpochMilli()
        val entry = CbtEntry(situation = "Synthetic diary entry", prediction = "", createdAt = midnight)
        val records = listOf(
            entry,
            entry.copy(createdAt = midnight + 1, isPending = false),
            entry.copy(createdAt = midnight - 1)
        )
        for (frame in StatsTimeframe.entries) {
            assertEquals(2, diaryStatistics(records, frame, today, localZone).todayCount)
        }
    }

    private val pendingEntry = CbtEntry(id = 1, situation = "Tilts", prediction = "Nokavēšu")
    private val completedEntry = CbtEntry(
        id = 2,
        situation = "Autobuss",
        prediction = "Apstāšos",
        safetyBehaviors = setOf(SafetyBehavior.OTHER),
        otherBehavior = "Piezvanīju draugam",
        actualOutcome = "Pasākums izdevās",
        learnedLesson = "Varu mēģināt vēlreiz",
        isPending = false
    )
    private val searchEntries = listOf(completedEntry, pendingEntry)

    @Test
    fun eachTextFieldCanBeTheOnlyMatch() {
        assertEquals(listOf(pendingEntry), filterEntries(searchEntries, EntriesTab.ALL, "tilt"))
        assertEquals(listOf(pendingEntry), filterEntries(searchEntries, EntriesTab.ALL, "KAVĒ"))
        assertEquals(listOf(completedEntry), filterEntries(searchEntries, EntriesTab.ALL, "  ZVANĪJU  "))
        assertEquals(listOf(completedEntry), filterEntries(searchEntries, EntriesTab.ALL, "izdevās"))
        assertEquals(listOf(completedEntry), filterEntries(searchEntries, EntriesTab.ALL, "MĒĢINĀT"))
        assertEquals(emptyList<CbtEntry>(), filterEntries(searchEntries, EntriesTab.ALL, "Vilciens"))
    }

    @Test
    fun statusAndTextMustBothMatch() {
        assertEquals(listOf(completedEntry), filterEntries(searchEntries, EntriesTab.COMPLETED, "draugam"))
        assertEquals(emptyList<CbtEntry>(), filterEntries(searchEntries, EntriesTab.PENDING, "draugam"))
        assertEquals(listOf(pendingEntry), filterEntries(searchEntries, EntriesTab.PENDING, "tilts"))
        assertEquals(emptyList<CbtEntry>(), filterEntries(searchEntries, EntriesTab.COMPLETED, "tilts"))
    }
}
