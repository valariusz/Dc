package com.example.afktimer

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class DiscordAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        Log.d("AFK_TIMER_ACCESS", "Paket: $packageName, olay: ${event.eventType}")

        if (packageName == "com.discord") {
            OverlayService.showPanel(this)
        } else {
            OverlayService.hidePanel(this)
        }
    }

    override fun onInterrupt() {}
}
