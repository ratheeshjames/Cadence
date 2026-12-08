package com.studio.cadence.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.studio.cadence.data.local.CadenceDatabase
import com.studio.cadence.data.local.dao.FocusDao
import com.studio.cadence.data.local.dao.HabitDao
import com.studio.cadence.data.local.dao.PlaceDao
import com.studio.cadence.data.local.dao.ProjectDao
import com.studio.cadence.data.local.dao.TaskDao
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
    fun provideCadenceDatabase(
        @ApplicationContext context: Context,
    ): CadenceDatabase = Room.databaseBuilder(
        context,
        CadenceDatabase::class.java,
        CadenceDatabase.DATABASE_NAME,
    )
        .addCallback(CadenceDatabase.createInboxSeedCallback())
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    fun provideProjectDao(database: CadenceDatabase): ProjectDao = database.projectDao()

    @Provides
    fun provideTaskDao(database: CadenceDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideHabitDao(database: CadenceDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideFocusDao(database: CadenceDatabase): FocusDao = database.focusDao()

    @Provides
    fun providePlaceDao(database: CadenceDatabase): PlaceDao = database.placeDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("cadence_user_preferences") },
    )
}
