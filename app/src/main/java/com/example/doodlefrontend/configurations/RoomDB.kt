package com.example.doodlefrontend.configurations

import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.repository.DAO_Room
import com.google.gson.Gson

@Database(entities = [UserRoomEntity::class], version = 3, exportSchema = false)
@ColumnTypeConverters(RoomConverters::class)
abstract class RoomDB : RoomDatabase() {
    abstract fun daoRoom(): DAO_Room
}

object RoomConverters {
    private val gson = Gson()

    @ColumnTypeConverter
    fun fromElements(elements: List<CanvasElement>?): String =
        gson.toJson(elements.orEmpty().filter { it.type == ElementType.TEXT })

    @ColumnTypeConverter
    fun toElements(json: String?): List<CanvasElement> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            gson.fromJson(json, Array<CanvasElement>::class.java)?.toList()
        }.getOrNull().orEmpty().filter { it.type == ElementType.TEXT }
    }
}
