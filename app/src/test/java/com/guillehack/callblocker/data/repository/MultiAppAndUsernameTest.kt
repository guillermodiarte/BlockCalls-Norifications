package com.guillehack.callblocker.data.repository

import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiAppAndUsernameTest {

    @Test
    fun `maps all supported app packages to BlockSource`() {
        assertEquals(BlockSource.WHATSAPP, BlockSource.fromPackageName("com.whatsapp"))
        assertEquals(BlockSource.WHATSAPP_BUSINESS, BlockSource.fromPackageName("com.whatsapp.w4b"))
        assertEquals(BlockSource.INSTAGRAM, BlockSource.fromPackageName("com.instagram.android"))
        assertEquals(BlockSource.FACEBOOK, BlockSource.fromPackageName("com.facebook.katana"))
        assertEquals(BlockSource.MESSENGER, BlockSource.fromPackageName("com.facebook.orca"))
        assertEquals(BlockSource.TELEGRAM, BlockSource.fromPackageName("org.telegram.messenger"))
        assertEquals(BlockSource.TELEGRAM, BlockSource.fromPackageName("org.telegram.messenger.web"))
        assertEquals(BlockSource.LINE, BlockSource.fromPackageName("jp.naver.line.android"))
        assertEquals(BlockSource.WECHAT, BlockSource.fromPackageName("com.tencent.mm"))
        assertEquals(BlockSource.VIBER, BlockSource.fromPackageName("com.viber.voip"))
    }

    @Test
    fun `encodes and decodes per-app usernames cleanly`() {
        val original = mapOf(
            BlockSource.INSTAGRAM to "@juan.perez",
            BlockSource.TELEGRAM to "spam_bot",
            BlockSource.LINE to "usuario_line",
            BlockSource.WHATSAPP to "should_be_ignored"
        )
        val encoded = BlockedNumberEntity.encodeAppUsernames(original)
        val decoded = BlockedNumberEntity.decodeAppUsernames(encoded)

        assertEquals("@juan.perez", decoded[BlockSource.INSTAGRAM])
        assertEquals("spam_bot", decoded[BlockSource.TELEGRAM])
        assertEquals("usuario_line", decoded[BlockSource.LINE])
        assertFalse(decoded.containsKey(BlockSource.WHATSAPP))
    }

    @Test
    fun `matchesUsername handles with and without at-sign and display text`() {
        assertTrue(BlockerRepositoryImpl.matchesUsername("@juan.perez", "juan.perez"))
        assertTrue(BlockerRepositoryImpl.matchesUsername("juan.perez", "@juan.perez"))
        assertTrue(BlockerRepositoryImpl.matchesUsername("Juan Pérez (@juan.perez)", "@juan.perez"))
        assertTrue(BlockerRepositoryImpl.matchesUsername("Llamada de spam_bot", "spam_bot"))
        assertFalse(BlockerRepositoryImpl.matchesUsername("juan.perez.otro", "juan.perez"))
        assertFalse(BlockerRepositoryImpl.matchesUsername("María Gómez", "@juan.perez"))
    }
}
