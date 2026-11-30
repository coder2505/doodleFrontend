package com.example.doodlefrontend.configurations

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.repository.DAO_Room

@Database(entities = [UserRoomEntity::class], version = 1, exportSchema = false)
abstract class RoomDB : RoomDatabase() {

    abstract fun daoRoom(): DAO_Room

}
