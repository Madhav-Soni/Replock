package com.replock.app.credits.domain


/**
 * Append-only ledger entry types.
 */
enum class LedgerEntryType {
    EARN,
    SPEND,
    EXPIRE,
    ADJUST
}
