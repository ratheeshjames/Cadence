package com.studio.cadence.data.repository

import com.studio.cadence.data.local.dao.PlaceDao
import com.studio.cadence.data.local.entity.PlaceEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface PlaceRepository {
    fun observeAllPlaces(): Flow<List<PlaceEntity>>
    suspend fun upsertPlace(place: PlaceEntity)
    suspend fun deletePlace(placeId: String)
}

@Singleton
class DefaultPlaceRepository @Inject constructor(
    private val placeDao: PlaceDao,
) : PlaceRepository {

    override fun observeAllPlaces(): Flow<List<PlaceEntity>> = placeDao.observeAllPlaces()

    override suspend fun upsertPlace(place: PlaceEntity) {
        placeDao.upsertPlace(place)
    }

    override suspend fun deletePlace(placeId: String) {
        placeDao.deletePlaceById(placeId)
    }
}
