package com.replock.app.settings.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.replock.app.blocker.data.SharedPrefsAppLimitsStorage
import com.replock.app.blocker.data.SharedPrefsBlocklistStorage
import com.replock.app.blocker.domain.AppLimitsStore
import com.replock.app.blocker.domain.BlockerConfig
import com.replock.app.blocker.domain.BlocklistStore
import com.replock.app.blocker.domain.NeverBlockList
import com.replock.app.blocker.service.BlockerAccessibilityService
import com.replock.app.core.time.AndroidTimeProvider
import com.replock.app.credits.data.CreditRepository
import com.replock.app.credits.data.local.RepLockDatabase
import com.replock.app.credits.domain.RewardCalculator
import com.replock.app.exercise.model.ExerciseType
import com.replock.app.personalization.data.SharedPrefsBaselineStorage
import com.replock.app.personalization.domain.BaselineConfig
import com.replock.app.personalization.domain.BaselineDefaults
import com.replock.app.personalization.domain.BaselineStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** An installed app that could be blocked. */
data class AvailableApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

/** A blocked app. [pendingRemovalDueMs] is set while its removal is waiting out the cooling-off. */
data class SettingsApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val limitSeconds: Int,
    val pendingRemovalDueMs: Long?
)

/** One exercise level (self-reported max) and what it pays. */
data class LevelRow(
    val type: ExerciseType,
    val value: Int,
    val min: Int,
    val max: Int,
    val pendingLowerTo: Int?,
    val secondsPerUnit: Int,
    val fullSetSeconds: Int
)

data class SettingsUiState(
    val blockedApps: List<SettingsApp> = emptyList(),
    val availableApps: List<AvailableApp> = emptyList(),
    val loadingApps: Boolean = true,
    val serviceEnabled: Boolean = false,
    val serviceConnected: Boolean = false,
    val levels: List<LevelRow> = emptyList(),
    val trustedNowMs: Long = 0L
)

/**
 * Everything the settings screens read and change:
 * the blocklist (BlocklistStore), each app's free daily minutes (AppLimitsStore) and the
 * user's levels (BaselineStore). Changes are applied through the same stores the blocker
 * service and the workouts use, so all screens stay consistent.
 */
class SettingsViewModel(context: Context) : ViewModel() {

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

    private val lock = Mutex()
    private var installed: List<AvailableApp>? = null

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Re-reads everything. Call when the screen opens or the app resumes. */
    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock { rebuild() }
        }
    }

    /** Switch for one blocked app. Turning off waits out the cooling-off; turning on again cancels it. */
    fun setBlocked(packageName: String, on: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                val nowMs = repository.getEffectiveTimeSnapshot().wallClockTimeMs
                val data = blocklistStore.snapshot()
                if (on) {
                    if (packageName in data.pendingRemovals) {
                        blocklistStore.cancelRemoval(packageName)
                    } else {
                        blocklistStore.add(packageName)
                    }
                } else {
                    blocklistStore.requestRemoval(packageName, nowMs)
                }
                rebuild()
            }
        }
    }

    /** Adds the chosen apps to the blocklist. Adding is instant. */
    fun addApps(packages: Set<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                for (pkg in packages) blocklistStore.add(pkg)
                rebuild()
            }
        }
    }

    fun setLimitMinutes(packageName: String, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                limits.setLimit(packageName, minutes * 60)
                rebuild()
            }
        }
    }

    /** The user reports a new max for an exercise. Lowering may wait for the cooling-off. */
    fun setLevel(type: ExerciseType, value: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                val nowMs = repository.getEffectiveTimeSnapshot().wallClockTimeMs
                baseline.setMax(type.creditKey, value, nowMs)
                baseline.confirm()
                rebuild()
            }
        }
    }

    private suspend fun rebuild() {
        val nowMs = repository.getEffectiveTimeSnapshot().wallClockTimeMs

        // Applies any removal whose wait is over.
        blocklistStore.effectiveBlocklist(nowMs)
        val data = blocklistStore.snapshot()

        val installedApps = installed ?: loadInstalled().also { installed = it }
        val byPackage = installedApps.associateBy { it.packageName }
        val blockedPackages = data.blocked - neverBlock

        val blockedApps = blockedPackages
            .map { pkg ->
                val info = byPackage[pkg]
                SettingsApp(
                    packageName = pkg,
                    label = info?.label ?: pkg,
                    icon = info?.icon,
                    limitSeconds = limits.limitFor(pkg),
                    pendingRemovalDueMs = data.pendingRemovals[pkg]
                )
            }
            .sortedBy { it.label.lowercase() }

        val available = installedApps.filter { it.packageName !in blockedPackages }

        val levels = ExerciseType.values().map { type ->
            val key = type.creditKey
            val rule = BaselineDefaults.rules[key]
            val value = baseline.maxFor(key, nowMs)
            val perUnit = RewardCalculator.secondsPerUnit(type.isHold, value)
            val units = if (type.isHold) maxOf(1, value / 5) else value
            LevelRow(
                type = type,
                value = value,
                min = rule?.min ?: 1,
                max = rule?.max ?: 500,
                pendingLowerTo = baseline.pendingLowerFor(key, nowMs)?.newMax,
                secondsPerUnit = perUnit,
                fullSetSeconds = perUnit * units
            )
        }

        _uiState.update {
            it.copy(
                blockedApps = blockedApps,
                availableApps = available,
                loadingApps = false,
                serviceEnabled = isServiceEnabled(),
                serviceConnected = BlockerAccessibilityService.isConnected,
                levels = levels,
                trustedNowMs = nowMs
            )
        }
    }

    private fun loadInstalled(): List<AvailableApp> {
        val pm = appContext.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcherIntent, 0)
            .filter { it.activityInfo.packageName !in neverBlock }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                AvailableApp(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = try {
                        info.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun isServiceEnabled(): Boolean {
        val component = ComponentName(appContext, BlockerAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == component }
    }
}
