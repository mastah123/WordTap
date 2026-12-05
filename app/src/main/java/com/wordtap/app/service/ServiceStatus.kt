package com.wordtap.app.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

fun isServiceEnabled(context: Context): Boolean {
    if (WordTapService.instance != null) return true
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    val component = ComponentName(context, WordTapService::class.java)
    val names = setOf(component.flattenToString(), component.flattenToShortString())
    return enabled.split(':').any { entry -> names.any { it.equals(entry, ignoreCase = true) } }
}
