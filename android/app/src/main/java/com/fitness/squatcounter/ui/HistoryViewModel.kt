package com.fitness.squatcounter.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.squatcounter.data.AndroidTimeProvider
import com.fitness.squatcounter.data.LedgerEntryType
import com.fitness.squatcounter.data.db.LedgerEntryEntity
import com.fitness.squatcounter.data.db.RepLockDatabase
import com.fitness.squatcounter.data.repository.CreditRepository
import com.fitness.squatcounter.domain.ExerciseType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** What one exercise earned on one day. [units] is reps, or 5-second units for a hold. */
data class HistoryWorkout(
    val type: ExerciseType,
    val units: Int,
    val earnedSeconds: Int
)

data class HistoryDay(
    val dayStartMs: Long,
    val weekdayLabel: String,
    val dayOfMonth: Int,
    val fullLabel: String,
    val shortLabel: String,
    val isFuture: Boolean,
    /** Verified reps credited that day (holds are not counted here). */
    val reps: Int,
    val earnedSeconds: Int,
    val workouts: List<HistoryWorkout>
)

data class HistoryUiState(
    val days: List<HistoryDay> = emptyList(),
    val selectedDayStartMs: Long = 0L
)

/**
 * The History tab: this week (Monday to Sunday), built from the credits ledger.
 * Only credited reps appear, so reps beyond a daily earn cap are not shown.
 * The list updates by itself whenever the ledger changes.
 */
class HistoryViewModel(context: Context) : ViewModel() {

    private val appContext = context.applicationContext
    private val database = RepLockDatabase.getInstance(appContext)
    private val repository = CreditRepository(
        database = database,
        timeProvider = AndroidTimeProvider(appContext)
    )

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private var selectedDayStartMs: Long? = null

    init {
        viewModelScope.launch {
            database.ledgerDao().getAllEntriesFlow().collect { entries ->
                rebuild(entries)
            }
        }
    }

    fun selectDay(dayStartMs: Long) {
        selectedDayStartMs = dayStartMs
        _uiState.update { it.copy(selectedDayStartMs = dayStartMs) }
    }

    private suspend fun rebuild(entries: List<LedgerEntryEntity>) {
        val nowMs = repository.getEffectiveTimeSnapshot().wallClockTimeMs
        val todayStart = repository.getStartOfDayMs(nowMs)

        // Monday of this week. Calendar: SUNDAY = 1, MONDAY = 2 ... SATURDAY = 7.
        val monday = Calendar.getInstance().apply { timeInMillis = todayStart }
        val sinceMonday = (monday.get(Calendar.DAY_OF_WEEK) + 5) % 7
        monday.add(Calendar.DAY_OF_YEAR, -sinceMonday)

        val starts = (0 until 7).map { i ->
            val c = Calendar.getInstance().apply {
                timeInMillis = monday.timeInMillis
                add(Calendar.DAY_OF_YEAR, i)
            }
            repository.getStartOfDayMs(c.timeInMillis)
        }
        val weekEnd = repository.getEndOfDayMs(starts.last())

        val earns = entries.filter {
            it.entryType == LedgerEntryType.EARN &&
                it.wallClockTimeMs >= starts.first() &&
                it.wallClockTimeMs <= weekEnd
        }

        val weekdayLabels = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        val fullFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
        val shortFormat = SimpleDateFormat("MMM d", Locale.getDefault())

        val days = starts.mapIndexed { i, start ->
            val end = if (i < 6) starts[i + 1] else weekEnd + 1L
            val dayEntries = earns.filter { it.wallClockTimeMs >= start && it.wallClockTimeMs < end }

            val workouts = dayEntries
                .groupBy { it.exerciseType }
                .mapNotNull { (key, list) ->
                    val type = ExerciseType.values().firstOrNull { t -> t.creditKey == key }
                        ?: return@mapNotNull null
                    HistoryWorkout(
                        type = type,
                        units = list.size,
                        earnedSeconds = list.sumOf { e -> e.amountSeconds }
                    )
                }
                .sortedBy { it.type.ordinal }

            val date = Date(start)
            val dayCal = Calendar.getInstance().apply { timeInMillis = start }

            HistoryDay(
                dayStartMs = start,
                weekdayLabel = weekdayLabels[i],
                dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH),
                fullLabel = fullFormat.format(date),
                shortLabel = shortFormat.format(date).uppercase(Locale.getDefault()),
                isFuture = start > todayStart,
                reps = workouts.filter { !it.type.isHold }.sumOf { it.units },
                earnedSeconds = workouts.sumOf { it.earnedSeconds },
                workouts = workouts
            )
        }

        val chosen = selectedDayStartMs?.takeIf { it in starts } ?: todayStart
        _uiState.update { it.copy(days = days, selectedDayStartMs = chosen) }
    }
}