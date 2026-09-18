package com.agasthiyar.guard.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromAppMode(mode: AppMode): String = mode.name

    @TypeConverter
    fun toAppMode(value: String): AppMode = AppMode.valueOf(value)
}
