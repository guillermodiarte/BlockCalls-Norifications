package com.guillehack.callblocker.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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
class WhatsAppAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var repository: BlockerRepository

    @Inject
    lateinit var callBridge: WhatsAppCallBridge

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val source = BlockSource.fromPackageName(pkg) ?: return

        val root = rootInActiveWindow ?: return
        val declineNode = findDeclineButton(root) ?: return

        val pending = callBridge.consumePendingIfRecent()
        if (pending != null) {
            clickNode(declineNode)
            callBridge.clearPending()
            return
        }

        // Inspect visible text nodes on the incoming call screen to see if the caller is blocked
        val visibleTexts = collectVisibleTexts(root)
        if (visibleTexts.isEmpty()) return

        serviceScope.launch {
            val isEnabled = runCatching { repository.getMasterEnabled() }.getOrDefault(true)
            if (!isEnabled) return@launch

            for (text in visibleTexts) {
                val matched = runCatching {
                    repository.findMatchingBlockedNumber(text, source)
                }.getOrNull()

                if (matched != null) {
                    clickNode(declineNode)
                    if (callBridge.shouldLogCall(text, source)) {
                        runCatching {
                            repository.logBlockedAttempt(
                                callerIdentifier = text,
                                matchedNumber = matched.rawNumber,
                                source = source
                            )
                        }
                    }
                    break
                }
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun findDeclineButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val declineKeywords = listOf(
            "rechazar",
            "declinar",
            "decline",
            "reject"
        )
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            val text = node.text?.toString()?.lowercase().orEmpty()
            val viewId = node.viewIdResourceName?.lowercase().orEmpty()

            val matchesKeyword = declineKeywords.any { kw ->
                desc.contains(kw) || text.contains(kw) || viewId.contains(kw)
            }
            if (matchesKeyword && node.isClickable) {
                return node
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun collectVisibleTexts(root: AccessibilityNodeInfo): List<String> {
        val result = mutableListOf<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrBlank() && text.length >= 2) {
                result.add(text)
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return result
    }

    private fun clickNode(node: AccessibilityNodeInfo) {
        if (node.isClickable) {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } else {
            var parent = node.parent
            while (parent != null) {
                if (parent.isClickable) {
                    parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    break
                }
                parent = parent.parent
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
