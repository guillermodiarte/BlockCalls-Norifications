package com.guillehack.callblocker.data.repository

import com.guillehack.callblocker.data.local.AppLockConfig
import com.guillehack.callblocker.data.local.BlockedLogDao
import com.guillehack.callblocker.data.local.BlockedNumberDao
import com.guillehack.callblocker.data.local.SettingsDataStore
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.data.model.BlockedLogEntity
import com.guillehack.callblocker.data.model.BlockedNumberEntity
import com.guillehack.callblocker.domain.repository.BlockerRepository
import com.guillehack.callblocker.domain.repository.ImportSummary
import com.guillehack.callblocker.domain.util.ContactResolver
import com.guillehack.callblocker.domain.util.PhoneNumberNormalizer
import com.guillehack.callblocker.util.AppDisguise
import com.guillehack.callblocker.util.BlockedListExporter
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockerRepositoryImpl @Inject constructor(
    private val blockedNumberDao: BlockedNumberDao,
    private val blockedLogDao: BlockedLogDao,
    private val settingsDataStore: SettingsDataStore,
    private val normalizer: PhoneNumberNormalizer,
    private val contactResolver: ContactResolver
) : BlockerRepository {

    override val isMasterEnabled: Flow<Boolean> = settingsDataStore.isMasterEnabled
    override val appDisguise: Flow<AppDisguise> = settingsDataStore.appDisguise
    override val appLockConfig: Flow<AppLockConfig> = settingsDataStore.appLockConfig
    override val blockedNumbers: Flow<List<BlockedNumberEntity>> = blockedNumberDao.observeAll()
    override val blockedLogs: Flow<List<BlockedLogEntity>> = blockedLogDao.observeAll()
    override val blockedLogsCount: Flow<Int> = blockedLogDao.observeCount()

    override suspend fun getMasterEnabled(): Boolean = settingsDataStore.getMasterEnabled()

    override suspend fun setMasterEnabled(enabled: Boolean) {
        settingsDataStore.setMasterEnabled(enabled)
    }

    override suspend fun getAppDisguise(): AppDisguise = settingsDataStore.getAppDisguise()

    override suspend fun setAppDisguise(disguise: AppDisguise) {
        settingsDataStore.setAppDisguise(disguise)
    }

    override suspend fun getAppLockConfig(): AppLockConfig =
        settingsDataStore.getAppLockConfig()

    override suspend fun setAppLockPassword(password: String) {
        settingsDataStore.setAppLockPassword(password)
    }

    override suspend fun clearAppLock() {
        settingsDataStore.clearAppLock()
    }

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        settingsDataStore.setBiometricEnabled(enabled)
    }

    override suspend fun verifyAppLockPassword(input: String): Boolean =
        settingsDataStore.verifyAppLockPassword(input)

    override suspend fun addBlockedNumber(
        rawNumber: String,
        displayName: String,
        enabledSources: Set<BlockSource>,
        appUsernames: Map<BlockSource, String>
    ): Result<BlockedNumberEntity> {
        val trimmedNumber = rawNumber.trim()
        val cleanedUsernames = appUsernames
            .filter { (source, value) -> source in enabledSources && source.supportsUsername && value.isNotBlank() }
            .mapValues { (_, value) -> value.trim() }

        if (enabledSources.isEmpty()) {
            return Result.failure(IllegalArgumentException("Seleccioná al menos un canal o aplicación."))
        }

        val isUsernameOnly = trimmedNumber.isEmpty()
        if (isUsernameOnly && cleanedUsernames.isEmpty()) {
            return Result.failure(IllegalArgumentException("Ingresá un número o al menos un nombre de usuario."))
        }

        val normalizedDigits: String
        val regexPattern: String
        val displayRaw: String

        if (isUsernameOnly) {
            val primaryUsername = cleanedUsernames.values.first()
            normalizedDigits = "USER:${cleanedUsernames.entries.sortedBy { it.key.name }.joinToString(",") { "${it.key.name}=${it.value.lowercase().removePrefix("@")}" }}"
            regexPattern = ""
            displayRaw = primaryUsername
        } else {
            val normalized = normalizer.normalize(trimmedNumber)
                ?: return Result.failure(IllegalArgumentException("Número inválido. Ingresá al menos 6 dígitos."))
            normalizedDigits = normalized.normalizedDigits
            regexPattern = normalized.regexPattern
            displayRaw = normalized.rawInput
        }

        val existing = blockedNumberDao.findByNormalizedDigits(normalizedDigits)
        if (existing != null) {
            return Result.failure(IllegalStateException("Esta regla ya está en la lista de bloqueo."))
        }

        val resolvedName = displayName.trim().ifBlank {
            if (!isUsernameOnly) contactResolver.resolveDisplayName(trimmedNumber).orEmpty() else ""
        }

        val entity = BlockedNumberEntity(
            displayName = resolvedName,
            rawNumber = displayRaw,
            normalizedDigits = normalizedDigits,
            regexPattern = regexPattern,
            blockNetworkCalls = BlockSource.NETWORK_CALL in enabledSources && !isUsernameOnly,
            blockWhatsApp = (BlockSource.WHATSAPP in enabledSources || BlockSource.WHATSAPP_BUSINESS in enabledSources) && !isUsernameOnly,
            blockInstagram = BlockSource.INSTAGRAM in enabledSources,
            blockFacebook = BlockSource.FACEBOOK in enabledSources,
            blockMessenger = BlockSource.MESSENGER in enabledSources,
            blockTelegram = BlockSource.TELEGRAM in enabledSources,
            blockLine = BlockSource.LINE in enabledSources,
            blockWeChat = BlockSource.WECHAT in enabledSources,
            blockViber = BlockSource.VIBER in enabledSources && !isUsernameOnly,
            appUsernames = BlockedNumberEntity.encodeAppUsernames(cleanedUsernames)
        )
        val insertedId = blockedNumberDao.insert(entity)
        return Result.success(entity.copy(id = insertedId))
    }

    override suspend fun updateBlockedNumber(entity: BlockedNumberEntity) {
        blockedNumberDao.update(entity)
    }

    override suspend fun removeBlockedNumber(entity: BlockedNumberEntity) {
        blockedNumberDao.delete(entity)
    }

    override suspend fun findMatchingBlockedNumber(
        callerIdentifier: String,
        source: BlockSource
    ): BlockedNumberEntity? {
        if (callerIdentifier.isBlank()) return null
        val candidates = blockedNumberDao.getAll().filter { entity ->
            entity.isEnabledFor(source)
        }

        // 1. Direct regex match on phone digits (for rules with a phone number)
        val regexMatch = candidates.firstOrNull { entity ->
            entity.regexPattern.isNotBlank() && normalizer.matches(callerIdentifier, entity.regexPattern)
        }
        if (regexMatch != null) return regexMatch

        // 2. Per-app username match (Instagram, Facebook, Messenger, Telegram, LINE, WeChat)
        if (source.supportsUsername) {
            val usernameMatch = candidates.firstOrNull { entity ->
                val configured = entity.getUsernameFor(source)
                !configured.isNullOrBlank() && matchesUsername(callerIdentifier, configured)
            }
            if (usernameMatch != null) return usernameMatch
        }

        // 3. For VoIP app notifications where callerIdentifier may be a saved contact name
        if (source.isVoipApp) {
            val cleanedCaller = callerIdentifier.trim()
            val nameMatch = candidates.firstOrNull { entity ->
                val storedName = entity.displayName.trim()
                storedName.isNotEmpty() && storedName.equals(cleanedCaller, ignoreCase = true)
            }
            if (nameMatch != null) return nameMatch

            // 4. Dynamically resolve contact name if READ_CONTACTS is granted
            for (entity in candidates) {
                if (entity.regexPattern.isBlank()) continue
                val resolved = contactResolver.resolveDisplayName(entity.rawNumber)?.trim()
                if (!resolved.isNullOrEmpty() && resolved.equals(cleanedCaller, ignoreCase = true)) {
                    return entity
                }
            }
        }

        return null
    }

    override suspend fun findMatchingBlockedForMessage(
        senderIdentifier: String,
        knownSource: BlockSource?
    ): BlockedNumberEntity? {
        if (senderIdentifier.isBlank()) return null

        if (knownSource != null) {
            return findMatchingBlockedNumber(senderIdentifier, knownSource)
        }

        // For any other app (SMS, Signal, Discord, email, etc.), check all blocked rules
        val allRules = blockedNumberDao.getAll()
        if (allRules.isEmpty()) return null

        // 1. Phone regex match
        val regexMatch = allRules.firstOrNull { entity ->
            entity.regexPattern.isNotBlank() && normalizer.matches(senderIdentifier, entity.regexPattern)
        }
        if (regexMatch != null) return regexMatch

        // 2. Any configured username across apps
        val usernameMatch = allRules.firstOrNull { entity ->
            entity.decodedUsernames().values.any { configured ->
                matchesUsername(senderIdentifier, configured)
            }
        }
        if (usernameMatch != null) return usernameMatch

        // 3. Stored display name (exact case-insensitive match)
        val cleanedSender = senderIdentifier.trim()
        val nameMatch = allRules.firstOrNull { entity ->
            val storedName = entity.displayName.trim()
            storedName.isNotEmpty() && storedName.equals(cleanedSender, ignoreCase = true)
        }
        if (nameMatch != null) return nameMatch

        // 4. Resolved device contact name if READ_CONTACTS is granted
        for (entity in allRules) {
            if (entity.regexPattern.isBlank()) continue
            val resolved = contactResolver.resolveDisplayName(entity.rawNumber)?.trim()
            if (!resolved.isNullOrEmpty() && resolved.equals(cleanedSender, ignoreCase = true)) {
                return entity
            }
        }

        return null
    }

    override suspend fun logBlockedAttempt(
        callerIdentifier: String,
        matchedNumber: String,
        source: BlockSource
    ) {
        blockedLogDao.insert(
            BlockedLogEntity(
                callerIdentifier = callerIdentifier,
                matchedNumber = matchedNumber,
                source = source
            )
        )
    }

    override suspend fun clearLogs() {
        blockedLogDao.clearAll()
    }

    override suspend fun importBlockedRules(jsonString: String): Result<ImportSummary> {
        val parsed = BlockedListExporter.parseRules(jsonString)
            .getOrElse { return Result.failure(IllegalArgumentException("Archivo JSON inválido o incompatible.")) }

        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("El archivo no contiene reglas válidas para importar."))
        }

        var imported = 0
        var skipped = 0

        for (rule in parsed) {
            val isUsernameOnly = rule.regexPattern.isBlank() && rule.normalizedDigits.startsWith("USER:")
            val normalizedDigits: String
            val regexPattern: String
            val rawNumber: String

            if (isUsernameOnly) {
                normalizedDigits = rule.normalizedDigits
                regexPattern = ""
                rawNumber = rule.rawNumber.ifBlank { rule.appUsernames.values.firstOrNull().orEmpty() }
            } else {
                val normalized = normalizer.normalize(rule.rawNumber)
                if (normalized != null) {
                    normalizedDigits = normalized.normalizedDigits
                    regexPattern = normalized.regexPattern
                    rawNumber = normalized.rawInput
                } else if (rule.normalizedDigits.isNotBlank()) {
                    normalizedDigits = rule.normalizedDigits
                    regexPattern = rule.regexPattern
                    rawNumber = rule.rawNumber
                } else {
                    continue
                }
            }

            if (blockedNumberDao.findByNormalizedDigits(normalizedDigits) != null) {
                skipped++
                continue
            }

            val entity = BlockedNumberEntity(
                displayName = rule.displayName,
                rawNumber = rawNumber,
                normalizedDigits = normalizedDigits,
                regexPattern = regexPattern,
                blockNetworkCalls = rule.blockNetworkCalls,
                blockWhatsApp = rule.blockWhatsApp,
                blockInstagram = rule.blockInstagram,
                blockFacebook = rule.blockFacebook,
                blockMessenger = rule.blockMessenger,
                blockTelegram = rule.blockTelegram,
                blockLine = rule.blockLine,
                blockWeChat = rule.blockWeChat,
                blockViber = rule.blockViber,
                appUsernames = BlockedNumberEntity.encodeAppUsernames(rule.appUsernames)
            )
            blockedNumberDao.insert(entity)
            imported++
        }

        return Result.success(ImportSummary(importedCount = imported, skippedDuplicates = skipped))
    }

    companion object {
        fun matchesUsername(callerIdentifier: String, configuredUsername: String): Boolean {
            val cleanConfigured = configuredUsername.trim().removePrefix("@").lowercase()
            val cleanCaller = callerIdentifier.trim().removePrefix("@").lowercase()
            if (cleanConfigured.isEmpty() || cleanCaller.isEmpty()) return false
            if (cleanCaller == cleanConfigured) return true
            if (cleanCaller.contains("@$cleanConfigured")) return true
            return if (cleanConfigured.length >= 3) {
                Regex("(?:^|[^a-z0-9._])@?${Regex.escape(cleanConfigured)}(?:$|[^a-z0-9._])")
                    .containsMatchIn(cleanCaller)
            } else {
                false
            }
        }
    }
}
