package com.replock.app.blocker.domain


interface BlocklistStorage {
    fun load(): BlocklistData
    fun save(data: BlocklistData)
}
