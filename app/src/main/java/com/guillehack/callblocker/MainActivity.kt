package com.guillehack.callblocker

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.guillehack.callblocker.ui.navigation.AppNavigation
import com.guillehack.callblocker.ui.theme.CallBlockerTheme
import com.guillehack.callblocker.ui.viewmodel.MainViewModel
import com.guillehack.callblocker.util.BlockedListExporter
import com.guillehack.callblocker.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var permissionHelper: PermissionHelper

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
                    onExportBlockedList = {
                        exportDocumentLauncher.launch(BlockedListExporter.suggestedFileName())
                    }
                )
            }
        }
    }
}
