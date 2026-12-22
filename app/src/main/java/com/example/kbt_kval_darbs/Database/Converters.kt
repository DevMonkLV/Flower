package com.example.kbt_kval_darbs.database

import androidx.room.TypeConverter
import com.example.kbt_kval_darbs.data.models.Body
import com.example.kbt_kval_darbs.data.models.SafetyBehavior

class Converters {

    @TypeConverter
    fun fromBodyParts(parts: Set<Body>): String {
        return parts.joinToString(",") { it.name }
    }

    @TypeConverter
    fun toBodyParts(value: String): Set<Body> {
        if (value.isBlank()) {
            return emptySet()
        }

        return value
            .split(",")
            .filter { it.isNotBlank() }
            .map { Body.valueOf(it) }
            .toSet()
    }

    @TypeConverter
    fun fromSafetyBehaviors(behaviors: Set<SafetyBehavior>): String {
        return behaviors.joinToString(",") { it.name }
    }

    @TypeConverter
    fun toSafetyBehaviors(value: String): Set<SafetyBehavior> {
        if (value.isBlank()) {
            return emptySet()
        }

        return value
            .split(",")
            .filter { it.isNotBlank() }
            .map { SafetyBehavior.valueOf(it) }
            .toSet()
    }
}
