package com.guillehack.callblocker.domain.repository

import com.guillehack.callblocker.data.local.AppLockConfig
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedLogEntity
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import com.guillehack.callblocker.util.AppDisguise
import kotlinx.coroutines.flow.Flow

data class ImportSummary(
    val importedCount: Int,
    val skippedDuplicates: Int
)

interface BlockerRepository {
    val isMasterEnabled: Flow<Boolean>
    val appDisguise: Flow<AppDisguise>
    val appLockConfig: Flow<AppLockConfig>
    val blockedNumbers: Flow<List<BlockedNumberEntity>>
    val blockedLogs: Flow<List<BlockedLogEntity>>
    val blockedLogsCount: Flow<Int>

    suspend fun getMasterEnabled(): Boolean
    suspend fun setMasterEnabled(enabled: Boolean)
    suspend fun getAppDisguise(): AppDisguise
    suspend fun setAppDisguise(disguise: AppDisguise)
    suspend fun getAppLockConfig(): AppLockConfig
    suspend fun setAppLockPassword(password: String)
    suspend fun clearAppLock()
    suspend fun setBiometricEnabled(enabled: Boolean)
    suspend fun verifyAppLockPassword(input: String): Boolean

    suspend fun addBlockedNumber(
        rawNumber: String,
        displayName: String = "",
        enabledSources: Set<BlockSource> = setOf(BlockSource.NETWORK_CALL, BlockSource.WHATSAPP),
        appUsernames: Map<BlockSource, String> = emptyMap()
    ): Result<BlockedNumberEntity>

    suspend fun updateBlockedNumber(entity: BlockedNumberEntity)
    suspend fun removeBlockedNumber(entity: BlockedNumberEntity)

    suspend fun findMatchingBlockedNumber(
        callerIdentifier: String,
        source: BlockSource
    ): BlockedNumberEntity?

    suspend fun findMatchingBlockedForMessage(
        senderIdentifier: String,
        knownSource: BlockSource?
    ): BlockedNumberEntity?

    suspend fun logBlockedAttempt(
        callerIdentifier: String,
        matchedNumber: String,
        source: BlockSource
    )

    suspend fun clearLogs()

    suspend fun importBlockedRules(jsonString: String): Result<ImportSummary>
}
