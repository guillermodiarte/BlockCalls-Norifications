package com.guillehack.callblocker.service

import org.junit.Assert.assertEquals
import org.junit.Test

class WhatsAppCallNotificationClassifierTest {

    @Test
    fun `detects incoming voice and video calls in spanish and english`() {
        assertEquals(
            CallNotificationType.INCOMING_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = "call",
                title = "+54 9 11 1234-5678",
                text = "Llamada entrante",
                subText = "",
                bigText = ""
            )
        )
        assertEquals(
            CallNotificationType.INCOMING_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = null,
                title = "Juan Pérez",
                text = "Videollamada entrante",
                subText = "",
                bigText = ""
            )
        )
        assertEquals(
            CallNotificationType.INCOMING_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = null,
                title = "Spam",
                text = "Incoming video call",
                subText = "",
                bigText = ""
            )
        )
    }

    @Test
    fun `detects missed voice and video calls in spanish and english`() {
        assertEquals(
            CallNotificationType.MISSED_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = "missed_call",
                title = "+54 9 11 1234-5678",
                text = "Llamada perdida",
                subText = "",
                bigText = ""
            )
        )
        assertEquals(
            CallNotificationType.MISSED_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = null,
                title = "WhatsApp",
                text = "Videollamada perdida de Juan Pérez",
                subText = "",
                bigText = ""
            )
        )
        assertEquals(
            CallNotificationType.MISSED_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = null,
                title = "Juan Pérez",
                text = "Missed voice call",
                subText = "",
                bigText = ""
            )
        )
        assertEquals(
            CallNotificationType.MISSED_CALL,
            WhatsAppCallNotificationClassifier.classify(
                category = null,
                title = "2 llamadas perdidas",
                text = "",
                subText = "",
                bigText = "",
                textLines = listOf("+54 9 11 1234-5678")
            )
        )
    }

    @Test
    fun `ignores regular chat message notifications`() {
        assertEquals(
            CallNotificationType.NONE,
            WhatsAppCallNotificationClassifier.classify(
                category = "msg",
                title = "Juan Pérez",
                text = "Hola, ¿cómo estás?",
                subText = "",
                bigText = ""
            )
        )
    }

    @Test
    fun `detects message notifications across any app`() {
        assertEquals(
            true,
            WhatsAppCallNotificationClassifier.isMessageNotification(
                category = "msg",
                hasMessagingExtras = false,
                isKnownMessagingApp = false
            )
        )
        assertEquals(
            true,
            WhatsAppCallNotificationClassifier.isMessageNotification(
                category = null,
                hasMessagingExtras = true,
                isKnownMessagingApp = false
            )
        )
        assertEquals(
            true,
            WhatsAppCallNotificationClassifier.isMessageNotification(
                category = null,
                hasMessagingExtras = false,
                isKnownMessagingApp = true
            )
        )
        assertEquals(
            false,
            WhatsAppCallNotificationClassifier.isMessageNotification(
                category = "alarm",
                hasMessagingExtras = false,
                isKnownMessagingApp = false
            )
        )
    }
}
