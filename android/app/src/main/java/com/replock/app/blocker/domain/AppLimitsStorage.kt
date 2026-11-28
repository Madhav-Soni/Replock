package com.replock.app.blocker.domain


interface AppLimitsStorage {
    fun load(): Map<String, AppUsage>
    fun save(data: Map<String, AppUsage>)
}
