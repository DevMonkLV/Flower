package com.example.kbt_kval_darbs.data.transfer

import com.example.kbt_kval_darbs.data.models.Body
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.SafetyBehavior
import java.io.Reader
import com.example.kbt_kval_darbs.data.models.hasOversizedText

internal class DiaryCsvLimitException : IllegalArgumentException()

internal object DiaryCsv {
    private val header = listOf(
        "id", "situation", "prediction", "initialAnxiety", "bodyParts", "isPending",
        "safetyBehaviors", "otherBehavior", "actualOutcome", "learnedLesson",
        "finalAnxiety", "createdAt", "completedAt"
    )
    internal const val MAX_CHARACTERS = 8 * 1024 * 1024

    fun encode(entries: List<CbtEntry>): String = buildString {
        append(header.joinToString(","))
        append("\r\n")
        for (entry in entries) {
            if (entry.hasOversizedText()) throw DiaryCsvLimitException()
            validateEntry(entry)
            val fields = listOf(
                entry.id.toString(), entry.situation, entry.prediction, entry.initialAnxiety.toString(),
                entry.bodyParts.map { it.name }.sorted().joinToString("|"), entry.isPending.toString(),
                entry.safetyBehaviors.map { it.name }.sorted().joinToString("|"), entry.otherBehavior,
                entry.actualOutcome, entry.learnedLesson, entry.finalAnxiety.toString(),
                entry.createdAt.toString(), entry.completedAt?.toString().orEmpty()
            )
            val row = fields.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }
            if (row.length + 2 > MAX_CHARACTERS - length) throw DiaryCsvLimitException()
            append(row)
            append("\r\n")
        }
    }

    fun read(reader: Reader): List<CbtEntry> {
        val text = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) break
            if (count > MAX_CHARACTERS - text.length) throw DiaryCsvLimitException()
            text.appendRange(buffer, 0, count)
        }
        val rows = parse(text.toString().removePrefix("\uFEFF"))
        require(rows.firstOrNull() == header)
        return rows.drop(1).map(::decode)
    }

    private fun decode(row: List<String>): CbtEntry {
        require(row.size == header.size)
        require(row[0].toLong() >= 0)
        val pending = row[5].toBooleanStrict()
        val createdAt = row[11].toLong()
        val completedAt = row[12].takeIf(String::isNotEmpty)?.toLong()
        val body = enumSet<Body>(row[4])
        return CbtEntry(
            situation = row[1],
            prediction = row[2],
            initialAnxiety = row[3].toInt(),
            bodyParts = body,
            isPending = pending,
            safetyBehaviors = enumSet<SafetyBehavior>(row[6]),
            otherBehavior = row[7],
            actualOutcome = row[8],
            learnedLesson = row[9],
            finalAnxiety = row[10].toInt(),
            createdAt = createdAt,
            completedAt = completedAt
        ).also {
            if (it.hasOversizedText()) throw DiaryCsvLimitException()
            validateEntry(it)
        }
    }

    private fun validateEntry(entry: CbtEntry) {
        require(entry.id >= 0 && entry.createdAt >= 0 && (entry.completedAt == null || entry.completedAt >= 0))
        require(!entry.isPending || entry.completedAt == null)
        require(entry.initialAnxiety in 0..100 && entry.finalAnxiety in 0..100)
        require(entry.situation.isNotBlank() || entry.prediction.isNotBlank() || entry.bodyParts.isNotEmpty())
    }

    private inline fun <reified E : Enum<E>> enumSet(value: String): Set<E> =
        if (value.isEmpty()) emptySet() else value.split('|').map { enumValueOf<E>(it) }.toSet()

    private fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var quoteClosed = false
        var index = 0

        fun endField() {
            row.add(field.toString())
            field.clear()
            quoteClosed = false
        }

        fun endRow() {
            endField()
            rows.add(row.toList())
            row.clear()
        }

        while (index < text.length) {
            val character = text[index++]
            if (quoted) {
                if (character != '"') {
                    field.append(character)
                } else if (text.getOrNull(index) == '"') {
                    field.append('"')
                    index++
                } else {
                    quoted = false
                    quoteClosed = true
                }
                continue
            }
            when (character) {
                '"' -> {
                    require(field.isEmpty() && !quoteClosed)
                    quoted = true
                }
                ',' -> endField()
                '\r', '\n' -> {
                    if (character == '\r' && text.getOrNull(index) == '\n') index++
                    endRow()
                }
                else -> {
                    require(!quoteClosed)
                    field.append(character)
                }
            }
        }
        require(!quoted)
        if (row.isNotEmpty() || field.isNotEmpty() || quoteClosed) endRow()
        return rows
    }
}
