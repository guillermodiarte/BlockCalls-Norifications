package com.guillehack.callblocker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndExportTest {

    @Test
    fun `AppDisguise fromId resolves all options and defaults safely`() {
        assertEquals(AppDisguise.DEFAULT, AppDisguise.fromId("default"))
        assertEquals(AppDisguise.CALCULATOR, AppDisguise.fromId("calculator"))
        assertEquals(AppDisguise.NOTES, AppDisguise.fromId("notes"))
        assertEquals(AppDisguise.GAME, AppDisguise.fromId("game"))
        assertEquals(AppDisguise.WEATHER, AppDisguise.fromId("weather"))
        assertEquals(AppDisguise.DEFAULT, AppDisguise.fromId("unknown"))
    }

    @Test
    fun `suggestedFileName returns valid json filename`() {
        val fileName = BlockedListExporter.suggestedFileName()
        assertTrue(fileName.startsWith("lista_bloqueados_"))
        assertTrue(fileName.endsWith(".json"))
    }

    @Test
    fun `AppLockCrypto hashes and verifies password securely`() {
        val hash = AppLockCrypto.hashPassword("MiClave1234")
        assertTrue(AppLockCrypto.verifyPassword("MiClave1234", hash))
        assertFalse(AppLockCrypto.verifyPassword("OtraClave", hash))
        assertFalse(AppLockCrypto.verifyPassword("", hash))
        assertFalse(AppLockCrypto.verifyPassword("MiClave1234", ""))
    }
}
