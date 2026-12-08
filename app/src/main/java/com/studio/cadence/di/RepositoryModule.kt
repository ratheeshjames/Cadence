package com.studio.cadence.di

import com.studio.cadence.data.repository.DefaultFocusRepository
import com.studio.cadence.data.repository.DefaultHabitRepository
import com.studio.cadence.data.repository.DefaultPlaceRepository
import com.studio.cadence.data.repository.DefaultProjectRepository
import com.studio.cadence.data.repository.DefaultTaskRepository
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.HabitRepository
import com.studio.cadence.data.repository.PlaceRepository
import com.studio.cadence.data.repository.ProjectRepository
import com.studio.cadence.data.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindProjectRepository(impl: DefaultProjectRepository): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: DefaultTaskRepository): TaskRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(impl: DefaultHabitRepository): HabitRepository

    @Binds
    @Singleton
    abstract fun bindFocusRepository(impl: DefaultFocusRepository): FocusRepository

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(impl: DefaultPlaceRepository): PlaceRepository
}
