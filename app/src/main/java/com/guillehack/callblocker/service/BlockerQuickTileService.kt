package com.guillehack.callblocker.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.guillehack.callblocker.domain.repository.BlockerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class BlockerQuickTileService : TileService() {

    @Inject
    lateinit var repository: BlockerRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        serviceScope.launch {
            val enabled = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            withContext(Dispatchers.Main) {
                updateTileState(enabled)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        serviceScope.launch {
            val current = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            val next = !current
            repository.setMasterEnabled(next)
            withContext(Dispatchers.Main) {
                updateTileState(next)
            }
        }
    }

    private fun updateTileState(enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Bloqueo llamadas"
        tile.subtitle = if (enabled) "Activo" else "Pausado"
        tile.updateTile()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
