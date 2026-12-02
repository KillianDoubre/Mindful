/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar/Mindful)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android.services.tracking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log

/**
 * Turns the system color correction to monochrome while a distracting app is
 * in the foreground, and back to color when it is left.
 *
 * Writes secure settings, so it needs WRITE_SECURE_SETTINGS (granted over adb,
 * see ServiceAccessGuard); without it this is a no-op. Only undoes what it
 * did itself: a grayscale the user turned on by hand is never touched.
 */
object GrayscaleManager {
    private const val TAG = "Mindful.GrayscaleManager"
    private const val KEY_DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val KEY_DALTONIZER_MODE = "accessibility_display_daltonizer"
    private const val MODE_MONOCHROME = 0

    private const val PREFS = "GrayscalePrefs"
    private const val PREF_OWNED = "owned"
    private const val PREF_PREVIOUS_MODE = "previousMode"

    /** Grayscale on when [wanted], restored otherwise. Safe to call on every app change. */
    fun apply(context: Context, wanted: Boolean) {
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching { if (wanted) enable(context) else restore(context) }
            .onFailure { Log.e(TAG, "apply: Unable to switch grayscale", it) }
    }

    /** Puts colors back if Mindful turned them off (service stopping, crash recovery). */
    fun restore(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(PREF_OWNED, false)) return
        runCatching {
            val resolver = context.contentResolver
            Settings.Secure.putInt(resolver, KEY_DALTONIZER_ENABLED, 0)
            val previousMode = prefs.getInt(PREF_PREVIOUS_MODE, -1)
            if (previousMode >= 0) {
                Settings.Secure.putInt(resolver, KEY_DALTONIZER_MODE, previousMode)
            }
        }.onFailure { Log.e(TAG, "restore: Unable to restore colors", it) }
        prefs.edit().putBoolean(PREF_OWNED, false).apply()
    }

    private fun enable(context: Context) {
        val resolver = context.contentResolver
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val isOn = Settings.Secure.getInt(resolver, KEY_DALTONIZER_ENABLED, 0) == 1
        val mode = Settings.Secure.getInt(resolver, KEY_DALTONIZER_MODE, -1)
        if (isOn && mode == MODE_MONOCHROME) return // already gray (ours or the user's)
        if (isOn) return // the user runs another color correction: leave it alone

        prefs.edit()
            .putBoolean(PREF_OWNED, true)
            .putInt(PREF_PREVIOUS_MODE, mode)
            .apply()
        Settings.Secure.putInt(resolver, KEY_DALTONIZER_MODE, MODE_MONOCHROME)
        Settings.Secure.putInt(resolver, KEY_DALTONIZER_ENABLED, 1)
        Log.d(TAG, "enable: Screen switched to grayscale")
    }
}
