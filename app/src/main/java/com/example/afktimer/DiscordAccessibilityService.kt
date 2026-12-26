package com.example.afktimer

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class DiscordAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val discordPackage = "com.discord"

        if (event.packageName?.toString() == discordPackage) {
            OverlayService.showPanel(this)
        } else {
            OverlayService.hidePanel(this)
        }
    }

    override fun onInterrupt() {}
}
