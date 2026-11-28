package com.replock.app.blocker.data

import android.content.Context
import com.replock.app.blocker.domain.BlocklistData
import com.replock.app.blocker.domain.BlocklistStorage

class SharedPrefsBlocklistStorage(context: Context) : BlocklistStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    override fun load(): BlocklistData {
        val blocked = (prefs.getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()).toSet()
        val pending = (prefs.getStringSet(KEY_PENDING, emptySet()) ?: emptySet())
            .mapNotNull { entry ->
                val sep = entry.lastIndexOf('|')
                if (sep <= 0) return@mapNotNull null
                val due = entry.substring(sep + 1).toLongOrNull() ?: return@mapNotNull null
                entry.substring(0, sep) to due
            }
            .toMap()
        return BlocklistData(blocked, pending)
    }
    override fun save(data: BlocklistData) {
        prefs.edit()
            .putStringSet(KEY_BLOCKED, data.blocked.toSet())
            .putStringSet(KEY_PENDING, data.pendingRemovals.map { "${it.key}|${it.value}" }.toSet())
            .apply()
    }
    private companion object {
        const val PREFS_NAME = "replock_blocklist"
        const val KEY_BLOCKED = "blocked"
        const val KEY_PENDING = "pending_removals"
    }
}

/**
 * The user's blocklist. Adding an app is instant. Removing one waits for the cooling-off period.
 */
