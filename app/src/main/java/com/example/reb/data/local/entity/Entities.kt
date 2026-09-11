package com.example.reb.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class MoodLevel {
    MANIA_SEVERA,
    MANIA_MARCADA,
    MANIA_MODERADA,
    MANIA_LEVE,
    ESTABLE,
    DEPRESION_LEVE,
    DEPRESION_MODERADA,
    DEPRESION_MARCADA,
    DEPRESION_SEVERA
}

@Serializable
@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey
    @SerialName("user_id")
    val userId: String = "guest",
    val id: Int = 1,
    @SerialName("patient_name")
    val patientName: String,
    @SerialName("patient_phone")
    val patientPhone: String,
    @SerialName("doctor_name")
    val doctorName: String,
    @SerialName("therapist_name")
    val therapistName: String,
    @SerialName("pharmacy_name")
    val pharmacyName: String,
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "daily_records", primaryKeys = ["userId", "date"])
data class DailyRecord(
    @SerialName("user_id")
    val userId: String = "guest",
    val date: String, // format YYYY-MM-DD
    @SerialName("sleep_hours")
    val sleepHours: Int? = null,
    @SerialName("mood_level")
    val moodLevel: MoodLevel? = null,
    @SerialName("irritable_mania")
    val irritableMania: Boolean? = null,
    @SerialName("mood_fluctuations")
    val moodFluctuations: Int? = null,
    val weight: Float? = null,
    @SerialName("menstrual_period")
    val menstrualPeriod: Boolean? = null,
    @SerialName("additional_comments")
    val additionalComments: String? = null,
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @SerialName("user_id")
    val userId: String = "guest",
    val name: String,
    @SerialName("daily_dose")
    val dailyDose: String,
    @SerialName("frequency_hours")
    val frequencyHours: Int? = null,
    @SerialName("pills_per_dose")
    val pillsPerDose: Double? = null,
    @SerialName("start_date")
    val startDate: Long = System.currentTimeMillis(),
    @SerialName("end_date")
    val endDate: Long? = null,
    @SerialName("is_suspended")
    val isSuspended: Boolean = false,
    @SerialName("target_pills_per_day")
    val targetPillsPerDay: Double = 1.0,
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "medication_logs",
    foreignKeys = [
        ForeignKey(
            entity = Medication::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("dailyRecordDate"),
        Index("medicationId"),
        Index(value = ["userId", "dailyRecordDate", "medicationId"], unique = true)
    ]
)
data class MedicationLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @SerialName("user_id")
    val userId: String = "guest",
    @SerialName("daily_record_date")
    val dailyRecordDate: String,
    @SerialName("medication_id")
    val medicationId: Long,
    @SerialName("pills_taken")
    val pillsTaken: Double = 0.0,
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "security_plans")
data class SecurityPlan(
    @PrimaryKey
    @SerialName("user_id")
    val userId: String = "guest",
    val id: Int = 1,
    @SerialName("warning_signs")
    val warningSigns: List<String>? = emptyList(),
    val distractions: List<String>? = emptyList(),
    @SerialName("reasons_to_live")
    val reasonsToLive: List<String>? = emptyList(),
    @SerialName("safe_environment")
    val safeEnvironment: List<String>? = emptyList(),
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "emergency_contacts")
data class EmergencyContact(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @SerialName("user_id")
    val userId: String = "guest",
    val name: String,
    val phone: String,
    val role: String,
    @SerialName("is_synced")
    val isSynced: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
