package com.replock.app.personalization.domain

interface BaselineStorage {
    fun load(): BaselineData
    fun save(data: BaselineData)
}
