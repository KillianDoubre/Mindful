/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android.helpers.device

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.models.NotificationSettings
import com.mindful.android.services.accessibility.MindfulAccessibilityService
import com.mindful.android.services.notification.MindfulNotificationListenerService
import com.mindful.android.utils.Utils

/**
 * Brings Mindful's system-bound services back after an OEM cleaner kills the
 * process (Honor iAware SmartClean does it daily).
 *
 * Such a kill leaves the notification listener granted but unbound, and can
 * remove the accessibility service from the enabled ones. The app cannot
 * re-enable accessibility through the public API, so that part only works
 * once WRITE_SECURE_SETTINGS has been granted over adb:
 *
 *   adb shell pm grant com.mindful.android android.permission.WRITE_SECURE_SETTINGS
 *
 * Without it, only the listener is recovered.
 */
object ServiceAccessGuard {
    private const val TAG = "Mindful.ServiceAccessGuard"

    /** Recovers every service it can. Cheap enough to call on each process start. */
    fun heal(context: Context) {
        MindfulNotificationListenerService.ensureConnected(context)
        ensureAccessibilityEnabled(context)
    }

    /**
     * State of the protections after a repair attempt, for the dashboard
     * banner. `notificationsNeeded` tells whether a broken listener matters
     * (batching or history configured).
     */
    fun health(context: Context): Map<String, Boolean> {
        heal(context)
        val notificationSettings = runCatching {
            NotificationSettings.fromJson(
                SharedPrefsHelper.getSetNotificationSettingsJson(context, null)
            )
        }.getOrNull()

        return mapOf(
            "accessibility" to Utils.isServiceRunning(
                context, MindfulAccessibilityService::class.java
            ),
            "notificationAccess" to NotificationManagerCompat
                .getEnabledListenerPackages(context).contains(context.packageName),
            "notificationListener" to MindfulNotificationListenerService.isConnected,
            "notificationsNeeded" to (notificationSettings != null &&
                    (notificationSettings.batchedApps.isNotEmpty() ||
                            notificationSettings.storeNonBatchedToo)),
            "secureSettings" to (context.checkSelfPermission(
                Manifest.permission.WRITE_SECURE_SETTINGS
            ) == PackageManager.PERMISSION_GRANTED),
        )
    }

    private fun ensureAccessibilityEnabled(context: Context) = runCatching {
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
            != PackageManager.PERMISSION_GRANTED
        ) return@runCatching

        val resolver = context.contentResolver
        val component = ComponentName(context, MindfulAccessibilityService::class.java)
            .flattenToString()
        val current = Settings.Secure.getString(
            resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )

        val updated = withService(current, component)
        if (updated != null) {
            Settings.Secure.putString(
                resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated
            )
            Log.d(TAG, "ensureAccessibilityEnabled: Accessibility service was off, re-enabled")
        }
        if (Settings.Secure.getInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) {
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        }
    }.onFailure {
        Log.e(TAG, "ensureAccessibilityEnabled: Unable to re-enable accessibility", it)
    }

    /**
     * The colon separated [enabled] list with [component] added, or null when
     * it is already there (in its full or `pkg/.Class` short form).
     */
    fun withService(enabled: String?, component: String): String? {
        val entries = enabled
            ?.takeUnless { it == "null" }
            ?.split(':')
            ?.filter { it.isNotBlank() }
            .orEmpty()

        val target = expand(component)
        if (entries.any { expand(it) == target }) return null
        return (entries + component).joinToString(":")
    }

    /** `pkg/.Class` -> `pkg/pkg.Class`, so both forms compare equal. */
    private fun expand(component: String): String {
        val pkg = component.substringBefore('/')
        val cls = component.substringAfter('/')
        return if (cls.startsWith('.')) "$pkg/$pkg$cls" else component
    }
}
