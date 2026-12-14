package com.guillehack.callblocker.util

import com.guillehack.callblocker.data.model.BlockedNumberEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "lista_bloqueados_$stamp.json"
    }
}
