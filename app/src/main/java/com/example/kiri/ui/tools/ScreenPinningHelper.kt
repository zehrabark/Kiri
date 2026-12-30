package com.example.kiri.ui.tools

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun Context.isScreenPinned(): Boolean {
    val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    } else {
        @Suppress("DEPRECATION")
        activityManager.isInLockTaskMode
    }
}

fun Activity.startScreenPinningSafely(): Boolean {
    return try {
        startLockTask()
        true
    } catch (_: Exception) {
        false
    }
}

fun Activity.stopScreenPinningSafely() {
    try {
        stopLockTask()
    } catch (_: Exception) {
        // Zaten sabitli değilse sessizce geç
    }
}