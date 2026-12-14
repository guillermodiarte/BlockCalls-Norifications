package com.guillehack.callblocker.service

import com.guillehack.callblocker.data.model.BlockSource
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates instant WhatsApp call rejection between [WhatsAppNotificationListener]
 * and [WhatsAppAccessibilityService], and prevents duplicate log entries for the same call.
 */
@Singleton
class WhatsAppCallBridge @Inject constructor() {

    @Volatile
    private var pendingBlockedCaller: String? = null

    @Volatile
    private var pendingSource: BlockSource? = null

    private val pendingTimestamp = AtomicLong(0L)
    private val lastLoggedTimestamp = AtomicLong(0L)

    @Volatile
    private var lastLoggedKey: String = ""

    fun markPendingReject(caller: String, source: BlockSource) {
        pendingBlockedCaller = caller
        pendingSource = source
        pendingTimestamp.set(System.currentTimeMillis())
    }

    fun consumePendingIfRecent(windowMs: Long = 10_000L): Pair<String, BlockSource>? {
        val elapsed = System.currentTimeMillis() - pendingTimestamp.get()
        if (elapsed > windowMs) {
            pendingBlockedCaller = null
            pendingSource = null
            return null
        }
        val caller = pendingBlockedCaller
        val source = pendingSource
        return if (caller != null && source != null) {
            caller to source
        } else {
            null
        }
    }

    fun clearPending() {
        pendingBlockedCaller = null
        pendingSource = null
        pendingTimestamp.set(0L)
    }

    fun shouldLogCall(caller: String, source: BlockSource, dedupWindowMs: Long = 5_000L): Boolean {
        val now = System.currentTimeMillis()
        val key = "${source.name}|$caller"
        val prevTime = lastLoggedTimestamp.get()
        if (key == lastLoggedKey && (now - prevTime) < dedupWindowMs) {
            return false
        }
        lastLoggedKey = key
        lastLoggedTimestamp.set(now)
        return true
    }
}
