package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.LaunchProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LaunchProfileDao {
    @Query("SELECT * FROM launch_profiles ORDER BY isPinned DESC, COALESCE(lastLaunchedAt, 0) DESC, id ASC")
    fun observeAllProfiles(): Flow<List<LaunchProfileEntity>>

    @Query("SELECT COUNT(*) FROM launch_profiles")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LaunchProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(profiles: List<LaunchProfileEntity>)

    @Query("DELETE FROM launch_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE launch_profiles SET lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun markLaunched(id: Long, timestamp: Long)

    @Query("UPDATE launch_profiles SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)
}
