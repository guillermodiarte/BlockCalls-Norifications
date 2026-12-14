package com.guillehack.callblocker.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.domain.repository.BlockerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NativeCallScreeningService : CallScreeningService() {

    @Inject
    lateinit var repository: BlockerRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val handleNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val callerDisplay = callDetails.callerDisplayName.orEmpty()
        val candidate = handleNumber.ifBlank { callerDisplay }

        serviceScope.launch {
            val isEnabled = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            if (!isEnabled || candidate.isBlank()) {
                respondToCall(callDetails, CallResponse.Builder().build())
                return@launch
            }

            val matched = runCatching {
                repository.findMatchingBlockedNumber(candidate, BlockSource.NETWORK_CALL)
            }.getOrNull()

            if (matched != null) {
                runCatching {
                    repository.logBlockedAttempt(
                        callerIdentifier = candidate,
                        matchedNumber = matched.rawNumber,
                        source = BlockSource.NETWORK_CALL
                    )
                }
                val response = CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSilenceCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(true)
                    .build()
                respondToCall(callDetails, response)
            } else {
                respondToCall(callDetails, CallResponse.Builder().build())
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
