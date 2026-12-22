package com.example.kbt_kval_darbs.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cbt_entries")
data class CbtEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val situation: String,
    val prediction: String,
    val initialAnxiety: Int = 50,
    val bodyParts: Set<Body> = emptySet(),
    val isPending: Boolean = true,
    val safetyBehaviors: Set<SafetyBehavior> = emptySet(),
    val otherBehavior: String = "",
    val actualOutcome: String = "",
    val learnedLesson: String = "",
    val finalAnxiety: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)
