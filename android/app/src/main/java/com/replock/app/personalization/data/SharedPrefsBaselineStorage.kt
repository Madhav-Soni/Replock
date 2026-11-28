package com.replock.app.personalization.data

import android.content.Context
import com.replock.app.personalization.domain.BaselineData
import com.replock.app.personalization.domain.BaselineStorage
import com.replock.app.personalization.domain.PendingLower

class SharedPrefsBaselineStorage(context: Context) : BaselineStorage {

    private val prefs =
        context.applicationContext.getSharedPreferences("replock_baseline", Context.MODE_PRIVATE)

    override fun load(): BaselineData {
        val max = (prefs.getStringSet(KEY_MAX, emptySet()) ?: emptySet())
            .mapNotNull { entry ->
                val parts = entry.split('|')
                if (parts.size != 2) return@mapNotNull null
                val value = parts[1].toIntOrNull() ?: return@mapNotNull null
                parts[0] to value
            }
            .toMap()

        val pending = (prefs.getStringSet(KEY_PENDING, emptySet()) ?: emptySet())
            .mapNotNull { entry ->
                val parts = entry.split('|')
                if (parts.size != 3) return@mapNotNull null
                val newMax = parts[1].toIntOrNull() ?: return@mapNotNull null
                val due = parts[2].toLongOrNull() ?: return@mapNotNull null
                parts[0] to PendingLower(newMax, due)
            }
            .toMap()

        return BaselineData(max, pending, prefs.getBoolean(KEY_CONFIRMED, false))
    }

    override fun save(data: BaselineData) {
        prefs.edit()
            .putStringSet(KEY_MAX, data.max.map { "${it.key}|${it.value}" }.toSet())
            .putStringSet(
                KEY_PENDING,
                data.pendingLower.map { "${it.key}|${it.value.newMax}|${it.value.dueMs}" }.toSet()
            )
            .putBoolean(KEY_CONFIRMED, data.confirmed)
            .apply()
    }

    private companion object {
        const val KEY_MAX = "max"
        const val KEY_PENDING = "pending_lower"
        const val KEY_CONFIRMED = "confirmed"
    }
}
