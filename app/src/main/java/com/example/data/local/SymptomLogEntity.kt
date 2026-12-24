package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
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

@Entity(tableName = "daily_signals")
data class DailySignalEntity(
    @PrimaryKey val cycleDayKey: String, // e.g. "day_14" or ISO date for deterministic per-day signal storage
    val dateIso: String,
    val cycleDay: Int,
    val bbtCelsius: Double? = null,
    val cervicalFluidName: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface SymptomLogDao {
    @Query("SELECT * FROM symptom_logs ORDER BY createdAtMillis DESC")
    fun observeAllLogs(): Flow<List<SymptomLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SymptomLogEntity)

    @Query(
        "SELECT * FROM symptom_logs WHERE dateIso = :dateIso AND matchedSymptomTitle = :title " +
            "ORDER BY createdAtMillis DESC"
    )
    suspend fun logsForDateAndTitle(dateIso: String, title: String): List<SymptomLogEntity>

    @Query("DELETE FROM symptom_logs WHERE dateIso = :dateIso AND matchedSymptomTitle = :title")
    suspend fun deleteLogsForDateAndTitle(dateIso: String, title: String)

    @Query("DELETE FROM symptom_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM symptom_logs")
    suspend fun clearAll()
}

@Dao
interface DailySignalDao {
    @Query("SELECT * FROM daily_signals ORDER BY dateIso ASC")
    fun observeAllSignals(): Flow<List<DailySignalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSignal(signal: DailySignalEntity)

    @Query("DELETE FROM daily_signals WHERE cycleDayKey = :key")
    suspend fun deleteSignal(key: String)

    @Query("DELETE FROM daily_signals WHERE dateIso = :dateIso")
    suspend fun deleteSignalsForDate(dateIso: String)

    /**
     * One row per calendar date: clears any legacy day-keyed row for that date
     * before writing the date-keyed row.
     */
    @Transaction
    suspend fun replaceSignal(signal: DailySignalEntity) {
        deleteSignalsForDate(signal.dateIso)
        upsertSignal(signal)
    }
}
