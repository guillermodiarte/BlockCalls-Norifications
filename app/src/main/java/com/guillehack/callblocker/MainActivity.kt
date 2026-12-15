package com.guillehack.callblocker

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.guillehack.callblocker.ui.navigation.AppNavigation
import com.guillehack.callblocker.ui.screens.DisguiseAppHost
import com.guillehack.callblocker.ui.screens.LockScreen
import com.guillehack.callblocker.ui.theme.CallBlockerTheme
import com.guillehack.callblocker.ui.viewmodel.MainViewModel
import com.guillehack.callblocker.util.AppDisguise
import com.guillehack.callblocker.util.BiometricHelper
import com.guillehack.callblocker.util.BlockedListExporter
import com.guillehack.callblocker.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var permissionHelper: PermissionHelper

    @Inject
    lateinit var biometricHelper: BiometricHelper

    private val viewModel: MainViewModel by viewModels()

    private val callScreeningLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    private val postNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    private val exportDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val json = viewModel.buildExportJson()
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("No se pudo abrir el archivo de destino.")
        }.onSuccess {
            viewModel.notifyMessage("Lista exportada correctamente.")
        }.onFailure { error ->
            viewModel.notifyMessage(error.message ?: "Error al exportar la lista.")
        }
    }

    private val importDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("No se pudo leer el archivo seleccionado.")
        }.onSuccess { json ->
            viewModel.importBlockedJson(json)
        }.onFailure { error ->
            viewModel.notifyMessage(error.message ?: "Error al leer el archivo.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CallBlockerTheme {
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissions()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val activeDisguise by viewModel.activeAppDisguise.collectAsStateWithLifecycle()
                val showHiddenBlocker by viewModel.showHiddenBlocker.collectAsStateWithLifecycle()
                val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
                val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
                val lockError by viewModel.lockError.collectAsStateWithLifecycle()

                if (showHiddenBlocker == null || isAppUnlocked == null) {
                    Box(modifier = Modifier.fillMaxSize())
                } else if (activeDisguise != AppDisguise.DEFAULT && showHiddenBlocker == false) {
                    DisguiseAppHost(
                        disguise = activeDisguise,
                        onOpenHiddenBlocker = viewModel::openHiddenBlockerFromDisguise
                    )
                } else if (isAppUnlocked == false) {
                    if (activeDisguise != AppDisguise.DEFAULT) {
                        BackHandler { viewModel.returnToDisguiseApp() }
                    }
                    LockScreen(
                        isBiometricAvailable = viewModel.isBiometricAvailable,
                        isBiometricEnabled = appLockConfig.isBiometricEnabled,
                        errorMessage = lockError,
                        onUnlockWithPassword = viewModel::unlockWithPassword,
                        onRequestBiometric = {
                            biometricHelper.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { viewModel.unlockWithBiometric() },
                                onError = { err -> viewModel.setLockError(err) }
                            )
                        },
                        onClearError = { viewModel.setLockError(null) },
                        onBackToDisguise = if (activeDisguise != AppDisguise.DEFAULT) {
                            viewModel::returnToDisguiseApp
                        } else null
                    )
                } else {
                    if (activeDisguise != AppDisguise.DEFAULT) {
                        BackHandler { viewModel.returnToDisguiseApp() }
                    }
                    AppNavigation(
                        viewModel = viewModel,
                        onRequestCallScreening = {
                            val intent = permissionHelper.createCallScreeningRoleIntent()
                            if (intent != null) {
                                callScreeningLauncher.launch(intent)
                            }
                        },
                        onOpenNotificationListenerSettings = {
                            startActivity(permissionHelper.createNotificationListenerSettingsIntent())
                        },
                        onOpenAccessibilitySettings = {
                            startActivity(permissionHelper.createAccessibilitySettingsIntent())
                        },
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onRequestPostNotificationsPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onExportBlockedList = {
                            exportDocumentLauncher.launch(BlockedListExporter.suggestedFileName())
                        },
                        onImportBlockedList = {
                            importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }
            }
        }
    }
}
