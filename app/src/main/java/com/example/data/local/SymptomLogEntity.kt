package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "symptom_logs")
data class SymptomLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val cycleDay: Int,
    val phaseId: String,
    val subPhaseLabel: String,
    val symptomQuery: String,
    val matchedSymptomTitle: String,
    val tailoredExplanation: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface SymptomLogDao {
    @Query("SELECT * FROM symptom_logs ORDER BY createdAtMillis DESC")
    fun observeAllLogs(): Flow<List<SymptomLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SymptomLogEntity)

    @Query("DELETE FROM symptom_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM symptom_logs")
    suspend fun clearAll()
}
