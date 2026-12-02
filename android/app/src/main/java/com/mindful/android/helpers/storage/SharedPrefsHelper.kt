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
package com.mindful.android.helpers.storage

import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.util.Log
import com.mindful.android.enums.DndWakeLock
import com.mindful.android.models.Wellbeing
import com.mindful.android.utils.AppUtils
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.ImpulseStats
import com.mindful.android.utils.JsonUtils
import org.json.JSONArray
import org.json.JSONObject

/**
 * Helper class to manage SharedPreferences operations.
 * Provides methods to store and retrieve various application settings and data.
 */
object SharedPrefsHelper {
    private var mUniquePrefs: SharedPreferences? = null
    private const val UNIQUE_PREFS_BOX = "UniquePrefs"
    private const val PREF_KEY_NOTIFICATION_PERMISSION_COUNT = "notificationPermissionCount"
    private const val PREF_KEY_SHORTS_SCREEN_TIME = "shortsScreenTime"
    private const val PREF_KEY_DATING_SCREEN_TIMES = "datingScreenTimes"
    private const val PREF_KEY_DND_WAKE_LOCK = "dndWakeLock"
    private const val PREF_KEY_EXCLUDED_APPS = "excludedApps"
    private const val PREF_KEY_NOTIFICATION_SETTINGS = "notificationSettings"
    private const val PREF_KEY_TASK_REMINDER_CODES = "taskReminderCodes"
    private const val PREF_KEY_INTENTION_SUGGESTIONS = "intentionSuggestions"
    private const val PREF_KEY_IMPULSE_STATS = "impulseStats"

    private var mListenablePrefs: SharedPreferences? = null
    private const val LISTENABLE_PREFS_BOX = "UniquePrefs"
    const val PREF_KEY_WELLBEING_SETTINGS: String = "wellBeingSettings"

    private var mCrashLogPrefs: SharedPreferences? = null
    private const val CRASH_LOG_PREFS_BOX = "CrashLogPrefs"
    private const val PREF_KEY_CRASH_LOGS = "crashLogs"


    private fun checkAndInitializeUniquePrefs(context: Context) {
        if (mUniquePrefs != null) return
        mUniquePrefs =
            context.applicationContext.getSharedPreferences(UNIQUE_PREFS_BOX, Context.MODE_PRIVATE)
    }

    private fun checkAndInitializeListenablePrefs(context: Context) {
        if (mListenablePrefs != null) return
        mListenablePrefs =
            context.applicationContext.getSharedPreferences(
                LISTENABLE_PREFS_BOX,
                Context.MODE_PRIVATE
            )
    }

    private fun checkAndInitializeCrashLogPrefs(context: Context) {
        if (mCrashLogPrefs != null) return
        mCrashLogPrefs = context.applicationContext.getSharedPreferences(
            CRASH_LOG_PREFS_BOX,
            Context.MODE_PRIVATE
        )
    }


    /**
     * Registers or Unregister a listener to/from SharedPreferences changes.
     * To listenable prefs box
     *
     * @param context        The application context.
     * @param shouldRegister If TRUE the callback will be registered else unregistered.
     * @param callback       The listener to register.
     */
    fun registerUnregisterListenerToListenablePrefs(
        context: Context,
        shouldRegister: Boolean,
        callback: OnSharedPreferenceChangeListener?,
    ) {
        checkAndInitializeListenablePrefs(context)
        try {
            if (shouldRegister) {
                mListenablePrefs!!.registerOnSharedPreferenceChangeListener(callback)
            } else {
                mListenablePrefs!!.unregisterOnSharedPreferenceChangeListener(callback)
            }
        } catch (ignored: Exception) {
        }
    }

    /**
     * Fetches the well-being settings if jsonWellBeingSettings is null else store it's json.
     *
     * @param context               The application context.
     * @param jsonWellBeing The JSON string of well-being settings.
     */
    fun getSetWellBeingSettings(
        context: Context,
        jsonWellBeing: String?,
    ): Wellbeing {
        checkAndInitializeListenablePrefs(context)
        if (jsonWellBeing == null) {
            val json = mListenablePrefs!!.getString(PREF_KEY_WELLBEING_SETTINGS, "{}")!!
            return Wellbeing.fromJson(json)
        } else {
            mListenablePrefs!!.edit().putString(PREF_KEY_WELLBEING_SETTINGS, jsonWellBeing)
                .apply()
            return Wellbeing.fromJson(jsonWellBeing)
        }
    }


    /**
     * Returns the stored notification settings JSON, storing [json] first when
     * it is not null. Lets the notification listener recover its settings
     * after the system restarts it without the app running.
     */
    fun getSetNotificationSettingsJson(context: Context, json: String?): String {
        checkAndInitializeUniquePrefs(context)
        if (json != null) {
            mUniquePrefs!!.edit().putString(PREF_KEY_NOTIFICATION_SETTINGS, json).apply()
            return json
        }
        return mUniquePrefs!!.getString(PREF_KEY_NOTIFICATION_SETTINGS, "{}") ?: "{}"
    }


    /**
     * Task and systems offered on the conscious-opening prompt, as JSON.
     * Stores [json] first when it is not null.
     */
    fun getSetIntentionSuggestionsJson(context: Context, json: String?): String {
        checkAndInitializeUniquePrefs(context)
        if (json != null) {
            mUniquePrefs!!.edit().putString(PREF_KEY_INTENTION_SUGGESTIONS, json).apply()
            return json
        }
        return mUniquePrefs!!.getString(PREF_KEY_INTENTION_SUGGESTIONS, "{}") ?: "{}"
    }

    /**
     * Counts [event] for today in the mindful-pause stats and returns the
     * updated raw rows (see [ImpulseStats]). Reads only when [event] is null.
     */
    @Synchronized
    fun recordImpulse(context: Context, event: ImpulseStats.Event?): String {
        checkAndInitializeUniquePrefs(context)
        val raw = mUniquePrefs!!.getString(PREF_KEY_IMPULSE_STATS, "") ?: ""
        if (event == null) return raw
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val updated = ImpulseStats.record(raw, today, event)
        mUniquePrefs!!.edit().putString(PREF_KEY_IMPULSE_STATS, updated).apply()
        return updated
    }

    /**
     * Request codes of the task reminder alarms currently scheduled. Stores
     * [codes] first when it is not null.
     */
    fun getSetTaskReminderCodes(context: Context, codes: Set<Int>?): Set<Int> {
        checkAndInitializeUniquePrefs(context)
        if (codes != null) {
            mUniquePrefs!!.edit()
                .putString(PREF_KEY_TASK_REMINDER_CODES, codes.joinToString(","))
                .apply()
            return codes
        }
        return mUniquePrefs!!.getString(PREF_KEY_TASK_REMINDER_CODES, "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
    }


    /**
     * Get the wake lock set for the dnd to modify it if lock is null else store it.
     *
     * @param context The application context.
     * @param lock   The lock type for dnd.
     */
    fun getSetDndWakeLock(context: Context, lock: DndWakeLock?): DndWakeLock {
        checkAndInitializeUniquePrefs(context)
        // store it
        lock?.let {
            mUniquePrefs!!.edit().putInt(PREF_KEY_DND_WAKE_LOCK, it.ordinal)
                .apply()
            return it
        }

        // fetch it
        return DndWakeLock.values()[mUniquePrefs!!.getInt(PREF_KEY_DND_WAKE_LOCK, 0)]
    }

    /**
     * Get the notification permission request count if count is null else store it.
     *
     * @param context The application context.
     * @param count   The number of requests.
     */
    fun getSetNotificationAskCount(context: Context, count: Int?): Int {
        checkAndInitializeUniquePrefs(context)
        // store it
        count?.let {
            mUniquePrefs!!.edit().putInt(PREF_KEY_NOTIFICATION_PERMISSION_COUNT, it).apply()
            return it
        }

        // fetch it
        return mUniquePrefs!!.getInt(PREF_KEY_NOTIFICATION_PERMISSION_COUNT, 0)
    }


    /**
     * Fetches the hashset of excluded apps if jsonExcludedApps is null else store it's json.
     *
     * @param context          The application context.
     * @param jsonExcludedApps The JSON string of excluded apps.
     */
    fun getSetExcludedApps(context: Context, jsonExcludedApps: String?): Set<String> {
        checkAndInitializeUniquePrefs(context)
        if (jsonExcludedApps == null) {
            return JsonUtils.parseStringSet(
                mUniquePrefs!!.getString(PREF_KEY_EXCLUDED_APPS, "")
            )
        } else {
            mUniquePrefs!!.edit().putString(PREF_KEY_EXCLUDED_APPS, jsonExcludedApps).apply()
            return JsonUtils.parseStringSet(jsonExcludedApps)
        }
    }

    /**
     * Fetches the short content's screen time if screenTime is null else store it's json.
     *
     * @param context    The application context.
     * @param screenTime The short content's screen time.
     */
    fun getSetShortsScreenTimeMs(context: Context, screenTime: Long?): Long {
        checkAndInitializeUniquePrefs(context)

        // store it
        screenTime?.let {
            mUniquePrefs!!.edit().putLong(PREF_KEY_SHORTS_SCREEN_TIME, it).apply()
            return it

        }

        // fetch it
        return mUniquePrefs!!.getLong(PREF_KEY_SHORTS_SCREEN_TIME, 0L)
    }

    /**
     * Gets or sets the per-app dating screen times as a JSON string.
     *
     * The JSON shape is `{ "day": Int, "times": { "<package>": Long(ms) } }`,
     * where `day` is the day-of-year used to reset the counters daily.
     *
     * @param context  The application context.
     * @param jsonTimes When non-null, persists this JSON and returns it.
     */
    fun getSetDatingScreenTimes(context: Context, jsonTimes: String?): String {
        checkAndInitializeUniquePrefs(context)

        jsonTimes?.let {
            mUniquePrefs!!.edit().putString(PREF_KEY_DATING_SCREEN_TIMES, it).apply()
            return it
        }

        return mUniquePrefs!!.getString(PREF_KEY_DATING_SCREEN_TIMES, "{}")!!
    }

    /** Returns the current Dating period's per-app usage in milliseconds. */
    fun getDatingScreenTimesMs(context: Context): Map<String, Long> {
        return runCatching {
            val json = JSONObject(getSetDatingScreenTimes(context, null))
            val resetTime = getSetWellBeingSettings(context, null).datingResetTimeMinutes
            val currentPeriod = DateTimeUtils.dailyPeriodKey(resetTime)
            if (json.optInt("day", -1) != currentPeriod) return emptyMap()

            val times = json.optJSONObject("times") ?: return emptyMap()
            buildMap {
                times.keys().forEach { packageName ->
                    put(packageName, times.optLong(packageName, 0L).coerceAtLeast(0L))
                }
            }
        }.getOrDefault(emptyMap())
    }

    /**
     * Creates and Inserts a new crash log into SharedPreferences based on the passed exception.
     *
     * @param context   The application context used to retrieve app version and store the log.
     * @param exception The exception that was thrown, which will be logged in the crash log.
     */
    fun insertCrashLogToPrefs(context: Context, exception: Throwable) {
        checkAndInitializeCrashLogPrefs(context)

        // Create new object
        val currentLog = JSONObject()
        try {
            currentLog.put("appVersion", AppUtils.getAppVersion(context))
            currentLog.put("timeStamp", System.currentTimeMillis())
            currentLog.put("error", exception.toString())
            currentLog.put("stackTrace", Log.getStackTraceString(exception))
        } catch (ignored: Exception) {
        }

        // Get existing crash logs
        val crashLogsJson = mCrashLogPrefs!!.getString(PREF_KEY_CRASH_LOGS, "[]")
        val crashLogsArray = try {
            JSONArray(crashLogsJson)
        } catch (e1: Exception) {
            JSONArray()
        }

        // Insert current log and update prefs
        crashLogsArray.put(currentLog)

        mCrashLogPrefs!!.edit().putString(PREF_KEY_CRASH_LOGS, crashLogsArray.toString()).apply()
    }


    /**
     * Retrieves the crash logs from SharedPreferences as a JSON Array string.
     *
     * @param context The application context used to access SharedPreferences.
     * @return A JSON string representing the stored crash logs array.
     */
    fun getCrashLogsArrayJsonString(context: Context): String {
        checkAndInitializeCrashLogPrefs(context)
        return mCrashLogPrefs!!.getString(PREF_KEY_CRASH_LOGS, "[]")!!
    }

    /**
     * Clears all the stored crash logs from shared prefs.
     *
     * @param context The application context used to access SharedPreferences.
     */
    fun clearCrashLogs(context: Context) {
        checkAndInitializeCrashLogPrefs(context)
        mCrashLogPrefs!!.edit().putString(PREF_KEY_CRASH_LOGS, "[]").apply()
    }
}
