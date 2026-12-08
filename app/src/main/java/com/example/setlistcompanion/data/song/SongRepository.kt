package com.example.setlistcompanion.data.song

import kotlinx.coroutines.flow.Flow

class SongRepository(private val dao: SongDao) {


    val songs: Flow<List<SongEntity>> = dao.observeAll()

    suspend fun getSong(id: Long): SongEntity? = dao.getById(id)

    suspend fun save(song: SongEntity) = dao.upsert(song)

    suspend fun delete(song: SongEntity) = dao.delete(song)
}
