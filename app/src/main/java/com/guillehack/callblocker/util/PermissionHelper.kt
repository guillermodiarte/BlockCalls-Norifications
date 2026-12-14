package com.guillehack.callblocker.util

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.guillehack.callblocker.service.WhatsAppAccessibilityService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class PermissionStatus(
    val isCallScreeningGranted: Boolean = false,
    val isNotificationListenerEnabled: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isContactsGranted: Boolean = false,
    val isPostNotificationsGranted: Boolean = true
) {
    val allCoreGranted: Boolean
        get() = isCallScreeningGranted && isNotificationListenerEnabled
}

@Singleton
class PermissionHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun checkStatus(): PermissionStatus {
        return PermissionStatus(
            isCallScreeningGranted = isCallScreeningRoleHeld(),
            isNotificationListenerEnabled = isNotificationListenerEnabled(),
            isAccessibilityEnabled = isAccessibilityServiceEnabled(),
            isContactsGranted = isContactsPermissionGranted(),
            isPostNotificationsGranted = isPostNotificationsGranted()
        )
    }

    fun isCallScreeningRoleHeld(): Boolean {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    fun createCallScreeningRoleIntent(): Intent? {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        return if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        } else {
            null
        }
    }

    fun isNotificationListenerEnabled(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun createNotificationListenerSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun isAccessibilityServiceEnabled(): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val expectedComponent = ComponentName(context, WhatsAppAccessibilityService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any { serviceInfo ->
            val id = serviceInfo.resolveInfo?.serviceInfo?.let {
                ComponentName(it.packageName, it.name)
            }
            id == expectedComponent
        }
    }

    fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun isContactsPermissionGranted(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    fun isPostNotificationsGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
