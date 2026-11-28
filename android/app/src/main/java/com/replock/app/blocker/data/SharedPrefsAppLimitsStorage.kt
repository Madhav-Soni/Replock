package com.replock.app.blocker.data

import android.content.Context
import com.replock.app.blocker.domain.AppLimitsStorage
import com.replock.app.blocker.domain.AppUsage

class SharedPrefsAppLimitsStorage(context: Context) : AppLimitsStorage {

    private val prefs =
        context.applicationContext.getSharedPreferences("replock_app_limits", Context.MODE_PRIVATE)

    override fun load(): Map<String, AppUsage> =
        (prefs.getStringSet(KEY, emptySet()) ?: emptySet())
            .mapNotNull { entry ->
                val parts = entry.split('|')
                if (parts.size != 4) return@mapNotNull null
                val limit = parts[1].toIntOrNull() ?: return@mapNotNull null
                val used = parts[2].toIntOrNull() ?: return@mapNotNull null
                val dayStart = parts[3].toLongOrNull() ?: return@mapNotNull null
                parts[0] to AppUsage(limit, used, dayStart)
            }
            .toMap()

    override fun save(data: Map<String, AppUsage>) {
        prefs.edit()
            .putStringSet(
                KEY,
                data.map { "${it.key}|${it.value.limitSeconds}|${it.value.usedSeconds}|${it.value.dayStartMs}" }
                    .toSet()
            )
            .apply()
    }

    private companion object {
        const val KEY = "apps"
    }
}

/**
 * A free daily time allowance for each locked app. Free time is used first; after it runs out,
 * the app costs earned credits. The day is identified by its start time (use the ledger's
 * trusted time), so usage resets by itself when a new day begins.
 */
