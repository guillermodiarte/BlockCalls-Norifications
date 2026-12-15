package com.guillehack.callblocker.util

import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportedRule(
    val displayName: String,
    val rawNumber: String,
    val normalizedDigits: String,
    val regexPattern: String,
    val blockNetworkCalls: Boolean,
    val blockWhatsApp: Boolean,
    val blockInstagram: Boolean,
    val blockFacebook: Boolean,
    val blockMessenger: Boolean,
    val blockTelegram: Boolean,
    val blockLine: Boolean,
    val blockWeChat: Boolean,
    val blockViber: Boolean,
    val appUsernames: Map<BlockSource, String>
)

object BlockedListExporter {

    fun toJson(entries: List<BlockedNumberEntity>): String {
        val root = JSONObject()
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        root.put("version", 1)
        root.put("exportedAt", isoFormatter.format(Date()))
        root.put("count", entries.size)

        val array = JSONArray()
        entries.forEach { item ->
            val obj = JSONObject()
            obj.put("displayName", item.displayName)
            obj.put("rawNumber", item.rawNumber)
            obj.put("normalizedDigits", item.normalizedDigits)
            obj.put("regexPattern", item.regexPattern)
            obj.put("blockNetworkCalls", item.blockNetworkCalls)
            obj.put("blockWhatsApp", item.blockWhatsApp)
            obj.put("blockInstagram", item.blockInstagram)
            obj.put("blockFacebook", item.blockFacebook)
            obj.put("blockMessenger", item.blockMessenger)
            obj.put("blockTelegram", item.blockTelegram)
            obj.put("blockLine", item.blockLine)
            obj.put("blockWeChat", item.blockWeChat)
            obj.put("blockViber", item.blockViber)

            val usernamesObj = JSONObject()
            item.decodedUsernames().forEach { (source, username) ->
                usernamesObj.put(source.name, username)
            }
            obj.put("appUsernames", usernamesObj)
            obj.put("createdAt", item.createdAt)
            array.put(obj)
        }
        root.put("blockedRules", array)
        return root.toString(2)
    }

    fun parseRules(jsonString: String): Result<List<ImportedRule>> = runCatching {
        val root = JSONObject(jsonString)
        val array = root.optJSONArray("blockedRules")
            ?: throw IllegalArgumentException("El archivo no contiene el campo 'blockedRules'.")

        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val rawNumber = obj.optString("rawNumber", "").trim()
                val normalizedDigits = obj.optString("normalizedDigits", "").trim()
                if (rawNumber.isEmpty() && normalizedDigits.isEmpty()) continue

                val usernamesMap = mutableMapOf<BlockSource, String>()
                val usernamesObj = obj.optJSONObject("appUsernames")
                if (usernamesObj != null) {
                    val keys = usernamesObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val source = runCatching { BlockSource.valueOf(key) }.getOrNull()
                        val username = usernamesObj.optString(key, "").trim()
                        if (source != null && source.supportsUsername && username.isNotEmpty()) {
                            usernamesMap[source] = username
                        }
                    }
                }

                add(
                    ImportedRule(
                        displayName = obj.optString("displayName", "").trim(),
                        rawNumber = rawNumber,
                        normalizedDigits = normalizedDigits,
                        regexPattern = obj.optString("regexPattern", "").trim(),
                        blockNetworkCalls = obj.optBoolean("blockNetworkCalls", false),
                        blockWhatsApp = obj.optBoolean("blockWhatsApp", false),
                        blockInstagram = obj.optBoolean("blockInstagram", false),
                        blockFacebook = obj.optBoolean("blockFacebook", false),
                        blockMessenger = obj.optBoolean("blockMessenger", false),
                        blockTelegram = obj.optBoolean("blockTelegram", false),
                        blockLine = obj.optBoolean("blockLine", false),
                        blockWeChat = obj.optBoolean("blockWeChat", false),
                        blockViber = obj.optBoolean("blockViber", false),
                        appUsernames = usernamesMap
                    )
                )
            }
        }
    }

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "lista_bloqueados_$stamp.json"
    }
}
