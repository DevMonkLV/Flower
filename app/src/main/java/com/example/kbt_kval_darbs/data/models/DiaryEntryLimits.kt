package com.example.kbt_kval_darbs.data.models

internal const val DIARY_FIELD_CHARACTER_LIMIT = 8_000

internal fun CbtEntry.hasOversizedText(): Boolean =
    listOf(situation, prediction, otherBehavior, actualOutcome, learnedLesson)
        .any { it.length > DIARY_FIELD_CHARACTER_LIMIT }
