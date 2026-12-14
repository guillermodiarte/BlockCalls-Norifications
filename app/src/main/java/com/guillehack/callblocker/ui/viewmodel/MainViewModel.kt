package com.guillehack.callblocker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedLogEntity
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import com.guillehack.callblocker.domain.repository.BlockerRepository
import com.guillehack.callblocker.domain.util.ContactResolver
import com.guillehack.callblocker.domain.util.DeviceContact
import com.guillehack.callblocker.util.AppDisguise
import com.guillehack.callblocker.util.AppIconAliasManager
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
    private val appIconAliasManager: AppIconAliasManager
) : ViewModel() {

    val isMasterEnabled: StateFlow<Boolean> = repository.isMasterEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val activeAppDisguise: StateFlow<AppDisguise> = repository.appDisguise
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDisguise.DEFAULT)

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

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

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
