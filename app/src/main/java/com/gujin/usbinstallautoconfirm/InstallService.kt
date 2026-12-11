package com.gujin.usbinstallautoconfirm

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class InstallService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastClickAt = 0L
    private val scan = Runnable { scanDialog() }

    override fun onServiceConnected() {
        publishConnection(true)
        Log.i(TAG, "connected version=${BuildConfig.VERSION_NAME}")
        scheduleScan()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.packageName?.toString() == PopupRule.PACKAGE ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) scheduleScan()
    }

    private fun scheduleScan() {
        // Coalesce events, but do not postpone an already scheduled scan.
        if (!handler.hasCallbacks(scan)) handler.postDelayed(scan, 100)
    }

    private fun scanDialog() {
        if (SystemClock.uptimeMillis() - lastClickAt < 800) return
        try {
            val roots = mutableListOf<AccessibilityNodeInfo>()
            rootInActiveWindow?.let(roots::add)
            for (window in windows) {
                window.root?.let { root ->
                    if (roots.none { it.windowId == root.windowId }) roots.add(root)
                }
            }
            for (root in roots) {
                if (root.packageName?.toString() != PopupRule.PACKAGE) continue
                if (root.findAccessibilityNodeInfosByViewId(PopupRule.PANEL).isEmpty()) continue
                val nodes = collect(root) ?: continue
                if (!PopupRule.matches(root.packageName?.toString(), nodes.map(::element))) continue
                // Query a fresh window and match its readable descendants before acting.
                val latest = rootInActiveWindow?.takeIf {
                    it.windowId == root.windowId && it.packageName?.toString() == PopupRule.PACKAGE
                } ?: windows.firstOrNull { it.id == root.windowId }?.root ?: continue
                val fresh = collect(latest) ?: continue
                if (!PopupRule.matches(latest.packageName?.toString(), fresh.map(::element))) continue
                val button = fresh.firstOrNull {
                    it.viewIdResourceName == PopupRule.CONTINUE && it.isVisibleToUser
                } ?: continue
                val clicked = button.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                Log.i(TAG, "usb_install action_click=$clicked window=${root.windowId}")
                if (clicked) lastClickAt = SystemClock.uptimeMillis()
                return
            }
        } catch (error: Exception) {
            Log.w(TAG, "dialog changed during scan", error)
        }
    }

    private fun collect(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo>? {
        val result = mutableListOf<AccessibilityNodeInfo>()
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            if (result.size >= 128) return null
            val node = pending.removeFirst()
            result.add(node)
            if (node.childCount > 128) return null
            for (index in 0 until node.childCount) node.getChild(index)?.let(pending::addLast)
        }
        return result
    }

    private fun element(node: AccessibilityNodeInfo) = PopupRule.Element(
        node.viewIdResourceName, node.text?.toString().orEmpty(),
        node.isVisibleToUser, node.isEnabled, node.isClickable
    )

    override fun onInterrupt() { handler.removeCallbacks(scan) }
    override fun onUnbind(intent: Intent?): Boolean {
        publishConnection(false)
        handler.removeCallbacks(scan)
        return super.onUnbind(intent)
    }
    override fun onDestroy() {
        publishConnection(false)
        handler.removeCallbacks(scan)
        super.onDestroy()
    }

    private fun publishConnection(value: Boolean) {
        if (value) activeService = this
        else if (activeService === this) activeService = null
        else return
        Log.i(TAG, "connection=$value instance=${hashCode()}")
        sendBroadcast(Intent(ACTION_CONNECTION).setPackage(packageName))
    }

    companion object {
        const val TAG = "UsbInstallAutoConfirm"
        const val ACTION_CONNECTION = "com.gujin.usbinstallautoconfirm.CONNECTION_CHANGED"
        @Volatile private var activeService: InstallService? = null
        val connected: Boolean get() = activeService != null
    }
}
