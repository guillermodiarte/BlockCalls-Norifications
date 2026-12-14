package com.guillehack.callblocker.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.guillehack.callblocker.ui.components.PermissionCard
import com.guillehack.callblocker.util.PermissionStatus

@Composable
fun PermissionsSetupScreen(
    status: PermissionStatus,
    onRequestCallScreening: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Configuración de permisos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Para bloquear llamadas en Android 10+ sin que suene el teléfono, habilitá los siguientes permisos del sistema:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            PermissionCard(
                title = "1. Identificador y bloqueo de llamadas",
                description = "Rol oficial de Android (CallScreeningService) para rechazar llamadas de la red móvil antes de que suenen o enciendan la pantalla.",
                isGranted = status.isCallScreeningGranted,
                actionLabel = "Otorgar rol",
                onActionClick = onRequestCallScreening
            )
        }

        item {
            PermissionCard(
                title = "2. Acceso a notificaciones",
                description = "Detecta y rechaza llamadas de WhatsApp, Business, Instagram, Facebook, Messenger, Telegram, LINE, WeChat y Viber, y elimina sus notificaciones.",
                isGranted = status.isNotificationListenerEnabled,
                actionLabel = "Habilitar",
                onActionClick = onOpenNotificationListenerSettings
            )
        }

        item {
            PermissionCard(
                title = "3. Servicio de accesibilidad",
                description = "Respaldo automático para presionar el botón de rechazar en pantalla en WhatsApp y las demás apps soportadas.",
                isGranted = status.isAccessibilityEnabled,
                isOptional = true,
                actionLabel = "Configurar",
                onActionClick = onOpenAccessibilitySettings
            )
        }

        item {
            PermissionCard(
                title = "4. Acceso a contactos",
                description = "Permite elegir contactos desde la agenda y reconocer llamadas de WhatsApp cuando muestran el nombre del contacto en lugar del número.",
                isGranted = status.isContactsGranted,
                isOptional = true,
                actionLabel = "Permitir",
                onActionClick = onRequestContactsPermission
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionCard(
                    title = "5. Notificaciones del sistema",
                    description = "Permite mostrar avisos al exportar datos o actualizar el estado del servicio.",
                    isGranted = status.isPostNotificationsGranted,
                    isOptional = true,
                    actionLabel = "Permitir",
                    onActionClick = onRequestPostNotificationsPermission
                )
            }
        }
    }
}
