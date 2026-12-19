package com.example.doodlefrontend.configurations

import android.content.Context
import androidx.room3.Room
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.repository.PastDoodleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRoomDB(@ApplicationContext context: Context): RoomDB {
        return Room.databaseBuilder(
            context,
            RoomDB::class.java,
            "doodle_room_db"
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    @Singleton
    fun provideDaoRoom(roomDB: RoomDB): DAO_Room = roomDB.daoRoom()

    @Provides
    @Singleton
    fun providePastDoodleDao(roomDB: RoomDB): PastDoodleDao = roomDB.pastDoodleDao()
}
