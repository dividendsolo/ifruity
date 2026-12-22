package com.dividendsolo.ifruity

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class IfruityAccessibilityService : AccessibilityService() {

    companion object {
        var instance: IfruityAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun openNotificationShade(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
}
