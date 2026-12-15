package com.guillehack.callblocker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guillehack.callblocker.data.local.AppLockConfig
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedLogEntity
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import com.guillehack.callblocker.domain.repository.BlockerRepository
import com.guillehack.callblocker.domain.util.ContactResolver
import com.guillehack.callblocker.domain.util.DeviceContact
import com.guillehack.callblocker.util.AppDisguise
import com.guillehack.callblocker.util.AppIconAliasManager
import com.guillehack.callblocker.util.BiometricHelper
import com.guillehack.callblocker.util.BlockedListExporter
import com.guillehack.callblocker.util.PermissionHelper
import com.guillehack.callblocker.util.PermissionStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: BlockerRepository,
    private val permissionHelper: PermissionHelper,
    private val contactResolver: ContactResolver,
    private val appIconAliasManager: AppIconAliasManager,
    private val biometricHelper: BiometricHelper
) : ViewModel() {

    val isMasterEnabled: StateFlow<Boolean> = repository.isMasterEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val activeAppDisguise: StateFlow<AppDisguise> = repository.appDisguise
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDisguise.DEFAULT)

    val appLockConfig: StateFlow<AppLockConfig> = repository.appLockConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppLockConfig())

    val blockedNumbers: StateFlow<List<BlockedNumberEntity>> = repository.blockedNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedLogs: StateFlow<List<BlockedLogEntity>> = repository.blockedLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedLogsCount: StateFlow<Int> = repository.blockedLogsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _permissionStatus = MutableStateFlow(permissionHelper.checkStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow<Boolean?>(null)
    val isAppUnlocked: StateFlow<Boolean?> = _isAppUnlocked.asStateFlow()

    private val _showHiddenBlocker = MutableStateFlow<Boolean?>(null)
    val showHiddenBlocker: StateFlow<Boolean?> = _showHiddenBlocker.asStateFlow()

    private val _lockError = MutableStateFlow<String?>(null)
    val lockError: StateFlow<String?> = _lockError.asStateFlow()

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    val isBiometricAvailable: Boolean
        get() = biometricHelper.isBiometricAvailable()

    init {
        viewModelScope.launch {
            val disguise = repository.getAppDisguise()
            val config = repository.getAppLockConfig()
            _isAppUnlocked.value = !config.isLockEnabled
            _showHiddenBlocker.value = (disguise == AppDisguise.DEFAULT)
        }
    }

    fun openHiddenBlockerFromDisguise() {
        viewModelScope.launch {
            val config = repository.getAppLockConfig()
            _lockError.value = null
            _isAppUnlocked.value = !config.isLockEnabled
            _showHiddenBlocker.value = true
        }
    }

    fun returnToDisguiseApp() {
        viewModelScope.launch {
            val disguise = repository.getAppDisguise()
            if (disguise != AppDisguise.DEFAULT) {
                val config = repository.getAppLockConfig()
                _isAppUnlocked.value = !config.isLockEnabled
                _showHiddenBlocker.value = false
            }
        }
    }

    fun unlockWithPassword(input: String) {
        viewModelScope.launch {
            if (repository.verifyAppLockPassword(input)) {
                _lockError.value = null
                _isAppUnlocked.value = true
            } else {
                _lockError.value = "Contraseña incorrecta"
            }
        }
    }

    fun unlockWithBiometric() {
        _lockError.value = null
        _isAppUnlocked.value = true
    }

    fun setLockError(message: String?) {
        _lockError.value = message
    }

    fun setAppLockPassword(password: String) {
        viewModelScope.launch {
            repository.setAppLockPassword(password)
            _isAppUnlocked.value = true
            _uiMessage.emit("Contraseña de acceso configurada.")
        }
    }

    fun disableAppLock(currentPassword: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (repository.verifyAppLockPassword(currentPassword)) {
                repository.clearAppLock()
                _isAppUnlocked.value = true
                _uiMessage.emit("Contraseña eliminada.")
                onResult(true)
            } else {
                _uiMessage.emit("La contraseña actual es incorrecta.")
                onResult(false)
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
            _uiMessage.emit(
                if (enabled) "Desbloqueo biométrico activado."
                else "Desbloqueo biométrico desactivado."
            )
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = permissionHelper.checkStatus()
        if (_permissionStatus.value.isContactsGranted && _contacts.value.isEmpty()) {
            loadContacts()
        }
    }

    fun loadContacts() {
        viewModelScope.launch {
            _contacts.value = contactResolver.getAllContacts()
        }
    }

    fun toggleMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMasterEnabled(enabled)
        }
    }

    fun selectAppDisguise(disguise: AppDisguise) {
        viewModelScope.launch {
            runCatching {
                appIconAliasManager.applyDisguise(disguise)
                repository.setAppDisguise(disguise)
            }.onSuccess {
                _uiMessage.emit("Apariencia cambiada a \"${disguise.labelEs}\". Puede tardar unos segundos en actualizarse en la pantalla de inicio.")
            }.onFailure {
                _uiMessage.emit("No se pudo cambiar el icono de la app.")
            }
        }
    }

    fun buildExportJson(): String = BlockedListExporter.toJson(blockedNumbers.value)

    fun importBlockedJson(jsonString: String) {
        viewModelScope.launch {
            repository.importBlockedRules(jsonString)
                .onSuccess { summary ->
                    val msg = when {
                        summary.importedCount == 0 && summary.skippedDuplicates > 0 ->
                            "Todas las reglas del archivo (${summary.skippedDuplicates}) ya estaban agregadas."
                        summary.skippedDuplicates > 0 ->
                            "Se importaron ${summary.importedCount} reglas (${summary.skippedDuplicates} duplicadas omitidas)."
                        else ->
                            "Se importaron ${summary.importedCount} reglas correctamente."
                    }
                    _uiMessage.emit(msg)
                }
                .onFailure { error ->
                    _uiMessage.emit(error.message ?: "No se pudo importar el archivo.")
                }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _uiMessage.emit(message)
        }
    }

    fun addBlockedNumber(
        rawNumber: String,
        displayName: String,
        enabledSources: Set<BlockSource>,
        appUsernames: Map<BlockSource, String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addBlockedNumber(
                rawNumber = rawNumber,
                displayName = displayName,
                enabledSources = enabledSources,
                appUsernames = appUsernames
            )
            result.onSuccess {
                _uiMessage.emit("Regla agregada a la lista de bloqueo.")
                onSuccess()
            }.onFailure { error ->
                _uiMessage.emit(error.message ?: "No se pudo agregar la regla.")
            }
        }
    }

    fun toggleSource(entity: BlockedNumberEntity, source: BlockSource) {
        viewModelScope.launch {
            val updated = when (source) {
                BlockSource.NETWORK_CALL -> entity.copy(blockNetworkCalls = !entity.blockNetworkCalls)
                BlockSource.WHATSAPP, BlockSource.WHATSAPP_BUSINESS -> entity.copy(blockWhatsApp = !entity.blockWhatsApp)
                BlockSource.INSTAGRAM -> entity.copy(blockInstagram = !entity.blockInstagram)
                BlockSource.FACEBOOK -> entity.copy(blockFacebook = !entity.blockFacebook)
                BlockSource.MESSENGER -> entity.copy(blockMessenger = !entity.blockMessenger)
                BlockSource.TELEGRAM -> entity.copy(blockTelegram = !entity.blockTelegram)
                BlockSource.LINE -> entity.copy(blockLine = !entity.blockLine)
                BlockSource.WECHAT -> entity.copy(blockWeChat = !entity.blockWeChat)
                BlockSource.VIBER -> entity.copy(blockViber = !entity.blockViber)
                BlockSource.OTHER_MESSAGE -> entity
            }
            repository.updateBlockedNumber(updated)
        }
    }

    fun removeBlockedNumber(entity: BlockedNumberEntity) {
        viewModelScope.launch {
            repository.removeBlockedNumber(entity)
            _uiMessage.emit("Regla eliminada de la lista.")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
            _uiMessage.emit("Historial eliminado.")
        }
    }
}
