package com.guillehack.callblocker.service

import android.app.Notification
import android.app.Person
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.domain.repository.BlockerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CallNotificationType {
    NONE,
    INCOMING_CALL,
    MISSED_CALL
}

object WhatsAppCallNotificationClassifier {

    private const val CATEGORY_MISSED_CALL_COMPAT = "missed_call"

    private val incomingCallKeywords = listOf(
        "llamada entrante",
        "videollamada entrante",
        "llamada de whatsapp",
        "videollamada de whatsapp",
        "llamada de audio",
        "llamada de voz",
        "te está llamando",
        "te esta llamando",
        "incoming voice call",
        "incoming video call",
        "incoming call",
        "calling you",
        "audio call",
        "video call",
        "voice call",
        "voice chat",
        "whatsapp call",
        "whatsapp video call"
    )

    private val missedCallKeywords = listOf(
        "llamada perdida",
        "llamadas perdidas",
        "llamada de voz perdida",
        "llamada de audio perdida",
        "videollamada perdida",
        "videollamadas perdidas",
        "missed voice call",
        "missed audio call",
        "missed video call",
        "missed call",
        "missed calls"
    )

    fun classify(
        category: String?,
        title: String,
        text: String,
        subText: String,
        bigText: String,
        textLines: List<String> = emptyList()
    ): CallNotificationType {
        if (category == Notification.CATEGORY_CALL) {
            return CallNotificationType.INCOMING_CALL
        }
        if (category == CATEGORY_MISSED_CALL_COMPAT) {
            return CallNotificationType.MISSED_CALL
        }

        val combined = buildString {
            append(title)
            append(' ')
            append(text)
            append(' ')
            append(subText)
            append(' ')
            append(bigText)
            if (textLines.isNotEmpty()) {
                append(' ')
                append(textLines.joinToString(" "))
            }
        }.lowercase()

        if (missedCallKeywords.any { combined.contains(it) }) {
            return CallNotificationType.MISSED_CALL
        }
        if (incomingCallKeywords.any { combined.contains(it) }) {
            return CallNotificationType.INCOMING_CALL
        }
        return CallNotificationType.NONE
    }

    fun isMessageNotification(
        category: String?,
        hasMessagingExtras: Boolean,
        isKnownMessagingApp: Boolean
    ): Boolean {
        if (category == Notification.CATEGORY_MESSAGE || category == Notification.CATEGORY_EMAIL) {
            return true
        }
        if (hasMessagingExtras) return true
        return isKnownMessagingApp
    }
}

@AndroidEntryPoint
class WhatsAppNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var repository: BlockerRepository

    @Inject
    lateinit var callBridge: WhatsAppCallBridge

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            activeNotifications?.forEach { sbn ->
                processNotification(sbn)
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        processNotification(sbn)
    }

    private fun processNotification(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return

        val knownSource = BlockSource.fromPackageName(pkg)
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim().orEmpty()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()

        val callType = WhatsAppCallNotificationClassifier.classify(
            category = notification.category,
            title = title,
            text = text,
            subText = subText,
            bigText = bigText,
            textLines = textLines
        )

        if (callType != CallNotificationType.NONE && knownSource != null) {
            handleCallNotification(
                sbn = sbn,
                notification = notification,
                source = knownSource,
                callType = callType,
                title = title,
                text = text,
                bigText = bigText,
                textLines = textLines
            )
            return
        }

        val messageSenders = extractMessageSenders(
            extras = extras,
            title = title,
            conversationTitle = conversationTitle,
            textLines = textLines
        )
        val hasMessagingExtras = extras.containsKey(Notification.EXTRA_MESSAGES) ||
            conversationTitle.isNotBlank()

        val isMessage = WhatsAppCallNotificationClassifier.isMessageNotification(
            category = notification.category,
            hasMessagingExtras = hasMessagingExtras,
            isKnownMessagingApp = knownSource != null
        )
        if (!isMessage || messageSenders.isEmpty()) return

        handleMessageNotification(
            sbn = sbn,
            knownSource = knownSource,
            senderCandidates = messageSenders
        )
    }

    private fun handleCallNotification(
        sbn: StatusBarNotification,
        notification: Notification,
        source: BlockSource,
        callType: CallNotificationType,
        title: String,
        text: String,
        bigText: String,
        textLines: List<String>
    ) {
        val candidates = buildList {
            if (title.isNotBlank()) add(title)
            if (text.isNotBlank() && text != title) add(text)
            if (bigText.isNotBlank() && bigText != title && bigText != text) add(bigText)
            addAll(textLines)
        }.distinct()
        if (candidates.isEmpty()) return

        serviceScope.launch {
            val isEnabled = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            if (!isEnabled) return@launch

            var matchedCaller: String? = null
            var matchedEntityNumber: String? = null
            for (candidate in candidates) {
                val matched = runCatching {
                    repository.findMatchingBlockedNumber(candidate, source)
                }.getOrNull()
                if (matched != null) {
                    matchedCaller = candidate
                    matchedEntityNumber = matched.rawNumber
                    break
                }
            }

            if (matchedCaller == null || matchedEntityNumber == null) return@launch

            when (callType) {
                CallNotificationType.INCOMING_CALL -> {
                    callBridge.markPendingReject(matchedCaller, source)
                    triggerDeclineAction(notification)
                    runCatching { cancelNotification(sbn.key) }
                }
                CallNotificationType.MISSED_CALL -> {
                    runCatching { cancelNotification(sbn.key) }
                }
                CallNotificationType.NONE -> return@launch
            }

            if (callBridge.shouldLogCall(matchedCaller, source)) {
                runCatching {
                    repository.logBlockedAttempt(
                        callerIdentifier = matchedCaller,
                        matchedNumber = matchedEntityNumber,
                        source = source
                    )
                }
            }
        }
    }

    private fun handleMessageNotification(
        sbn: StatusBarNotification,
        knownSource: BlockSource?,
        senderCandidates: List<String>
    ) {
        serviceScope.launch {
            val isEnabled = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            if (!isEnabled) return@launch

            var matchedSender: String? = null
            var matchedRuleNumber: String? = null
            for (sender in senderCandidates) {
                val matched = runCatching {
                    repository.findMatchingBlockedForMessage(sender, knownSource)
                }.getOrNull()
                if (matched != null) {
                    matchedSender = sender
                    matchedRuleNumber = matched.rawNumber
                    break
                }
            }

            if (matchedSender == null || matchedRuleNumber == null) return@launch

            // Eliminar la notificación del mensaje sin importar la aplicación
            runCatching { cancelNotification(sbn.key) }

            val logSource = knownSource ?: BlockSource.OTHER_MESSAGE
            if (callBridge.shouldLogCall("MSG|$matchedSender", logSource)) {
                runCatching {
                    repository.logBlockedAttempt(
                        callerIdentifier = matchedSender,
                        matchedNumber = matchedRuleNumber,
                        source = logSource
                    )
                }
            }
        }
    }

    private fun extractMessageSenders(
        extras: Bundle,
        title: String,
        conversationTitle: String,
        textLines: List<String>
    ): List<String> {
        val senders = mutableListOf<String>()
        if (title.isNotBlank()) senders.add(title)
        if (conversationTitle.isNotBlank()) senders.add(conversationTitle)

        // Extraer remitentes de notificaciones MessagingStyle (SMS, WhatsApp, Telegram, etc.)
        @Suppress("DEPRECATION")
        val messagesArray = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        messagesArray?.forEach { item ->
            val bundle = item as? Bundle ?: return@forEach
            val personName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getParcelable("sender_person", Person::class.java)?.name?.toString()
            } else {
                @Suppress("DEPRECATION")
                bundle.getParcelable<Person>("sender_person")?.name?.toString()
            }
            if (!personName.isNullOrBlank()) {
                senders.add(personName.trim())
            }
            val legacySender = bundle.getCharSequence("sender")?.toString()?.trim()
            if (!legacySender.isNullOrBlank()) {
                senders.add(legacySender)
            }
        }

        // Extraer el remitente antes de ":" en líneas agrupadas (ej: "Juan: Hola")
        textLines.forEach { line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx > 1) {
                val possibleSender = line.substring(0, colonIdx).trim()
                if (possibleSender.isNotBlank()) {
                    senders.add(possibleSender)
                }
            }
        }

        return senders.distinct()
    }

    private fun triggerDeclineAction(notification: Notification): Boolean {
        val actions = notification.actions ?: return false
        val declineKeywords = listOf(
            "rechazar",
            "declinar",
            "colgar",
            "decline",
            "reject",
            "hang up",
            "dismiss"
        )
        val declineAction = actions.firstOrNull { action ->
            val title = action.title?.toString()?.lowercase().orEmpty()
            declineKeywords.any { title.contains(it) }
        }
        return if (declineAction?.actionIntent != null) {
            runCatching {
                declineAction.actionIntent.send()
                true
            }.getOrDefault(false)
        } else {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val WHATSAPP_PACKAGE = "com.whatsapp"
        const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    }
}
