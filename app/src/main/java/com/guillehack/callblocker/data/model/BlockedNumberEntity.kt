package com.guillehack.callblocker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_numbers")
data class BlockedNumberEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String = "",
    val rawNumber: String,
    val normalizedDigits: String,
    val regexPattern: String,
    val blockNetworkCalls: Boolean = true,
    val blockWhatsApp: Boolean = true,
    val blockInstagram: Boolean = false,
    val blockFacebook: Boolean = false,
    val blockMessenger: Boolean = false,
    val blockTelegram: Boolean = false,
    val blockLine: Boolean = false,
    val blockWeChat: Boolean = false,
    val blockViber: Boolean = false,
    /**
     * Nombres de usuario configurados por app, serializados como "APP:usuario|APP2:usuario2".
     */
    val appUsernames: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isEnabledFor(source: BlockSource): Boolean = when (source) {
        BlockSource.NETWORK_CALL -> blockNetworkCalls
        BlockSource.WHATSAPP, BlockSource.WHATSAPP_BUSINESS -> blockWhatsApp
        BlockSource.INSTAGRAM -> blockInstagram
        BlockSource.FACEBOOK -> blockFacebook
        BlockSource.MESSENGER -> blockMessenger
        BlockSource.TELEGRAM -> blockTelegram
        BlockSource.LINE -> blockLine
        BlockSource.WECHAT -> blockWeChat
        BlockSource.VIBER -> blockViber
        BlockSource.OTHER_MESSAGE -> true
    }

    fun getUsernameFor(source: BlockSource): String? =
        decodeAppUsernames(appUsernames)[source]?.takeIf { it.isNotBlank() }

    fun decodedUsernames(): Map<BlockSource, String> =
        decodeAppUsernames(appUsernames)

    fun enabledSources(): List<BlockSource> = buildList {
        if (blockNetworkCalls) add(BlockSource.NETWORK_CALL)
        if (blockWhatsApp) add(BlockSource.WHATSAPP)
        if (blockInstagram) add(BlockSource.INSTAGRAM)
        if (blockFacebook) add(BlockSource.FACEBOOK)
        if (blockMessenger) add(BlockSource.MESSENGER)
        if (blockTelegram) add(BlockSource.TELEGRAM)
        if (blockLine) add(BlockSource.LINE)
        if (blockWeChat) add(BlockSource.WECHAT)
        if (blockViber) add(BlockSource.VIBER)
    }

    companion object {
        private const val ENTRY_SEP = "\u001E"
        private const val KV_SEP = "\u001F"

        fun encodeAppUsernames(map: Map<BlockSource, String>): String =
            map.entries
                .mapNotNull { (source, value) ->
                    val cleaned = value.trim()
                    if (cleaned.isEmpty() || !source.supportsUsername) null
                    else "${source.name}$KV_SEP$cleaned"
                }
                .joinToString(ENTRY_SEP)

        fun decodeAppUsernames(raw: String): Map<BlockSource, String> {
            if (raw.isBlank()) return emptyMap()
            return raw.split(ENTRY_SEP)
                .mapNotNull { entry ->
                    val parts = entry.split(KV_SEP, limit = 2)
                    if (parts.size != 2) return@mapNotNull null
                    val source = runCatching { BlockSource.valueOf(parts[0]) }.getOrNull()
                        ?: return@mapNotNull null
                    val username = parts[1].trim()
                    if (username.isEmpty()) null else source to username
                }
                .toMap()
        }
    }
}
