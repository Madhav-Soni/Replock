package com.fitness.squatcounter.ui

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.squatcounter.blocker.BlockerConfig
import com.fitness.squatcounter.blocker.BlocklistStore
import com.fitness.squatcounter.blocker.NeverBlockList
import com.fitness.squatcounter.blocker.SharedPrefsBlocklistStorage
import com.fitness.squatcounter.data.AndroidTimeProvider
import com.fitness.squatcounter.data.AppLimitsStore
import com.fitness.squatcounter.data.BaselineConfig
import com.fitness.squatcounter.data.BaselineStore
import com.fitness.squatcounter.data.RewardCalculator
import com.fitness.squatcounter.data.SharedPrefsAppLimitsStorage
import com.fitness.squatcounter.data.SharedPrefsBaselineStorage
import com.fitness.squatcounter.data.db.RepLockDatabase
import com.fitness.squatcounter.data.repository.CreditRepository
import com.fitness.squatcounter.domain.ExerciseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One locked app on the Today screen. */
data class TodayApp(
    val packageName: String,
    val label: String,
    val usedSeconds: Int,
    val limitSeconds: Int,
    val freeLeftSeconds: Int,
    val icon: ImageBitmap?
)

/** One exercise row: what a max-effort set is for this user, and what it pays. */
data class TodayWorkout(
    val type: ExerciseType,
    val subtitle: String,
    val rewardSeconds: Int
)

data class TodayUiState(
    val balanceSeconds: Int = 0,
    val dailyCapSeconds: Int = 1800,
    val apps: List<TodayApp> = emptyList(),
    val workouts: List<TodayWorkout> = emptyList()
)

/**
 * Data for the Today screen. Everything comes from the existing stores:
 * credits (CreditRepository), the locked apps (BlocklistStore), each app's free time
 * (AppLimitsStore) and the user's levels (BaselineStore + RewardCalculator).
 * Call [refresh] while the screen is visible, because the blocker service updates the
 * free-time numbers from another thread.
 */
class TodayViewModel(context: Context) : ViewModel() {

    private val appContext = context.applicationContext
    private val neverBlock = NeverBlockList.resolve(appContext)
    private val blocklistStore = BlocklistStore(
        storage = SharedPrefsBlocklistStorage(appContext),
        neverBlock = neverBlock,
        coolingOffMs = BlockerConfig().removalCoolingOffMs
    )
    private val limits = AppLimitsStore(SharedPrefsAppLimitsStorage(appContext))
    private val baseline = BaselineStore(
        storage = SharedPrefsBaselineStorage(appContext),
        lowerCoolingOffMs = BaselineConfig.LOWER_COOLING_OFF_MS
    )
    private val repository = CreditRepository(
        database = RepLockDatabase.getInstance(appContext),
        timeProvider = AndroidTimeProvider(appContext)
    )

    private val iconCache = HashMap<String, ImageBitmap?>()

    private val _uiState = MutableStateFlow(
        TodayUiState(dailyCapSeconds = repository.config.dailyTotalEarnCapSeconds)
    )
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.balanceFlow.collect { balance ->
                _uiState.update { it.copy(balanceSeconds = balance) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val nowMs = repository.getEffectiveTimeSnapshot().wallClockTimeMs
            val dayStartMs = repository.getStartOfDayMs(nowMs)

            val apps = (blocklistStore.effectiveBlocklist(nowMs) - neverBlock)
                .map { pkg ->
                    TodayApp(
                        packageName = pkg,
                        label = labelOf(pkg),
                        usedSeconds = limits.usedToday(pkg, dayStartMs),
                        limitSeconds = limits.limitFor(pkg),
                        freeLeftSeconds = limits.freeRemaining(pkg, dayStartMs),
                        icon = iconOf(pkg)
                    )
                }
                .sortedBy { it.label.lowercase() }

            val workouts = ExerciseType.values().map { type ->
                val max = baseline.maxFor(type.creditKey, nowMs)
                val perUnit = RewardCalculator.secondsPerUnit(type.isHold, max)
                val units = if (type.isHold) maxOf(1, max / 5) else max
                TodayWorkout(
                    type = type,
                    subtitle = if (type.isHold) {
                        "$max sec hold · Camera-guided"
                    } else {
                        "$max reps · Camera-guided"
                    },
                    rewardSeconds = perUnit * units
                )
            }

            _uiState.update { it.copy(apps = apps, workouts = workouts) }
        }
    }

    private fun labelOf(pkg: String): String = try {
        val pm = appContext.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    @Synchronized
    private fun iconOf(pkg: String): ImageBitmap? = iconCache.getOrPut(pkg) {
        try {
            appContext.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}