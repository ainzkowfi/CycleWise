package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.SimpleDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cycleDataStore: DataStore<Preferences> by preferencesDataStore(name = "cyclewise_prefs")

class CyclePreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_PERIOD_START_ISO = stringPreferencesKey("last_period_start_iso")
        val AVERAGE_CYCLE_LENGTH = intPreferencesKey("average_cycle_length")
        val AVERAGE_LUTEAL_LENGTH = intPreferencesKey("average_luteal_length")
    }

    // Default to 13 days prior to today on a 29-day cycle so the user opens around Day 14 (Ovulatory)
    // and can freely scrub to any cycle day or set her real last period date.
    private val defaultLastPeriodStart: SimpleDate
        get() = SimpleDate.today().plusDays(-13)

    val configurationFlow: Flow<CycleConfiguration> = context.cycleDataStore.data.map { prefs ->
        val savedDate = prefs[Keys.LAST_PERIOD_START_ISO]?.let { SimpleDate.parseIso(it) }
            ?: defaultLastPeriodStart
        val cycleLen = (prefs[Keys.AVERAGE_CYCLE_LENGTH] ?: 29)
            .coerceIn(CycleEngine.MIN_CYCLE_LENGTH, CycleEngine.MAX_CYCLE_LENGTH)
        val lutealLen = (prefs[Keys.AVERAGE_LUTEAL_LENGTH] ?: 14)
            .coerceIn(CycleEngine.MIN_LUTEAL_LENGTH, CycleEngine.MAX_LUTEAL_LENGTH)

        CycleConfiguration(
            lastPeriodStartDate = savedDate,
            averageCycleLength = cycleLen,
            averageLutealLength = lutealLen
        )
    }

    suspend fun updateConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        averageLutealLength: Int
    ) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.LAST_PERIOD_START_ISO] = lastPeriodStartDate.toIsoString()
            prefs[Keys.AVERAGE_CYCLE_LENGTH] = averageCycleLength.coerceIn(
                CycleEngine.MIN_CYCLE_LENGTH,
                CycleEngine.MAX_CYCLE_LENGTH
            )
            prefs[Keys.AVERAGE_LUTEAL_LENGTH] = averageLutealLength.coerceIn(
                CycleEngine.MIN_LUTEAL_LENGTH,
                CycleEngine.MAX_LUTEAL_LENGTH
            )
        }
    }
}
