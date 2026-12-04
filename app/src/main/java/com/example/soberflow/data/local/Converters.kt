
package com.example.soberflow.data.local

import androidx.room.TypeConverter
import com.example.soberflow.data.local.entity.TrackingType

class Converters {

    @TypeConverter
    fun fromTrackingType(type: TrackingType): String {
        return type.name
    }

    @TypeConverter
    fun toTrackingType(value: String): TrackingType {
        return TrackingType.valueOf(value)
    }
}
