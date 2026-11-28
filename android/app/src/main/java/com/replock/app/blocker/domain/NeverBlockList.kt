package com.replock.app.blocker.domain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import android.telecom.TelecomManager

object NeverBlockList {

    val STATIC: Set<String> = setOf(
        // System
        "android",
        "com.android.settings",
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.miui.packageinstaller",
        // Phone, calls, emergency
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.incallui",
        "com.android.emergency",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.contacts",
        "com.google.android.contacts",
        // Messages
        "com.android.mms",
        "com.android.messaging",
        "com.google.android.apps.messaging",
        // Launchers
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        // MIUI security centre: needed to fix Autostart and battery settings
        "com.miui.securitycenter"
    )

    /** Static list plus this device's actual default dialer, SMS app and home launcher. */
    fun resolve(context: Context): Set<String> {
        val result = STATIC.toMutableSet()
        result.add(context.packageName)
        try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage?.let { result.add(it) }
        } catch (_: Exception) {}
        try {
            Telephony.Sms.getDefaultSmsPackage(context)?.let { result.add(it) }
        } catch (_: Exception) {}
        try {
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            context.packageManager
                .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
                ?.let { result.add(it) }
        } catch (_: Exception) {}
        return result
    }
}

/**
 * @param blocked package names the user chose to block
 * @param pendingRemovals package name -> trusted time (ms) when its removal takes effect
 */
