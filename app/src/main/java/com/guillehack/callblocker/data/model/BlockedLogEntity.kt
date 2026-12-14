package com.guillehack.callblocker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BlockSource(
    val labelEs: String,
    val supportsUsername: Boolean = false,
    val packageNames: List<String> = emptyList()
) {
    NETWORK_CALL("Llamada móvil", supportsUsername = false, packageNames = emptyList()),
    WHATSAPP("WhatsApp", supportsUsername = false, packageNames = listOf("com.whatsapp")),
    WHATSAPP_BUSINESS("WhatsApp Business", supportsUsername = false, packageNames = listOf("com.whatsapp.w4b")),
    INSTAGRAM("Instagram", supportsUsername = true, packageNames = listOf("com.instagram.android")),
    FACEBOOK("Facebook", supportsUsername = true, packageNames = listOf("com.facebook.katana")),
    MESSENGER("Messenger", supportsUsername = true, packageNames = listOf("com.facebook.orca")),
    TELEGRAM(
        "Telegram",
        supportsUsername = true,
        packageNames = listOf("org.telegram.messenger", "org.telegram.messenger.web")
    ),
    LINE("LINE", supportsUsername = true, packageNames = listOf("jp.naver.line.android")),
    WECHAT("WeChat", supportsUsername = true, packageNames = listOf("com.tencent.mm")),
    VIBER("Viber", supportsUsername = false, packageNames = listOf("com.viber.voip")),
    OTHER_MESSAGE("Mensaje / Otra app", supportsUsername = false, packageNames = emptyList());

    val isVoipApp: Boolean
        get() = this != NETWORK_CALL && this != OTHER_MESSAGE

    companion object {
        fun fromPackageName(packageName: String): BlockSource? =
            entries.firstOrNull { packageName in it.packageNames }

        val configurableApps: List<BlockSource> = listOf(
            WHATSAPP,
            INSTAGRAM,
            FACEBOOK,
            MESSENGER,
            TELEGRAM,
            LINE,
            WECHAT,
            VIBER
        )
    }
}

@Entity(tableName = "blocked_logs")
data class BlockedLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val callerIdentifier: String,
    val matchedNumber: String,
    val source: BlockSource,
    val timestamp: Long = System.currentTimeMillis()
)
