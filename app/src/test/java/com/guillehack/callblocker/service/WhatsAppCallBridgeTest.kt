package com.guillehack.callblocker.service

import com.guillehack.callblocker.data.model.BlockSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppCallBridgeTest {

    @Test
    fun `markPendingReject and consumePendingIfRecent work within window`() {
        val bridge = WhatsAppCallBridge()
        bridge.markPendingReject("+54 9 11 1234-5678", BlockSource.WHATSAPP)

        val pending = bridge.consumePendingIfRecent(windowMs = 5_000L)
        assertNotNull(pending)
        assertEquals("+54 9 11 1234-5678", pending!!.first)
        assertEquals(BlockSource.WHATSAPP, pending.second)

        bridge.clearPending()
        assertNull(bridge.consumePendingIfRecent())
    }

    @Test
    fun `shouldLogCall deduplicates repeated events within window`() {
        val bridge = WhatsAppCallBridge()
        assertTrue(bridge.shouldLogCall("Juan", BlockSource.WHATSAPP, dedupWindowMs = 5_000L))
        assertFalse(bridge.shouldLogCall("Juan", BlockSource.WHATSAPP, dedupWindowMs = 5_000L))
        assertTrue(bridge.shouldLogCall("Maria", BlockSource.WHATSAPP, dedupWindowMs = 5_000L))
    }
}
