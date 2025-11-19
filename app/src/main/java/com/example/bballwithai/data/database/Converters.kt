package com.example.bballwithai.data.database

import androidx.room.TypeConverter
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType

class Converters {
    @TypeConverter
    fun fromShotResult(value: ShotResult): String {
        return value.name
    }

    @TypeConverter
    fun toShotResult(value: String): ShotResult {
        return ShotResult.valueOf(value)
    }

    @TypeConverter
    fun fromShotType(value: ShotType): String {
        return value.name
    }

    @TypeConverter
    fun toShotType(value: String): ShotType {
        return ShotType.valueOf(value)
    }
}
