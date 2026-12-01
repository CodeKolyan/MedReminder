package com.example.medreminder

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM medical_profile WHERE id = 1")
    fun getMedicalProfile(): Flow<MedicalProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: MedicalProfileEntity)

    @Query("SELECT * FROM well_being ORDER BY timestamp DESC")
    fun getAllWellBeingEntries(): Flow<List<WellBeingEntity>>

    @Insert
    suspend fun insertWellBeing(entry: WellBeingEntity)
}