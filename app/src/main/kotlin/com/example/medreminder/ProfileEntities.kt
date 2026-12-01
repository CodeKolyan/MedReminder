package com.example.medreminder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "well_being")
data class WellBeingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val timestamp: Long,
    val rating: Int,
    val note: String
)

@Entity(tableName = "medical_profile")
data class MedicalProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val fullName: String = "",
    val birthDate: String = "",
    val bloodType: String = "",
    val allergies: String = "",
    val chronicDiseases: String = "",
    val weight: String = "",
    val height: String = "",
    val gender: String = "",
    val emergencyContact: String = "",
    val emergencyContactName: String = "" // Кем приходится (например, Сын, Жена)
)
