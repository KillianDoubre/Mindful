package com.mindful.android.helpers.usages

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent

object AppsUsageHelper {
    /// Keys for the map
    const val KEY_PACKAGE_NAME = "packageName"
    const val KEY_SCREEN_TIME = "screenTime"
    const val KEY_MOBILE_DATA = "mobileData"
    const val KEY_WIFI_DATA = "wifiData"

    private fun getAppInfoMap(
        packageName: String,
        screenTime: Long,
        mobileData: Long,
        wifiData: Long,
    ): Map<String, Any> = mapOf(
        KEY_PACKAGE_NAME to packageName,
        KEY_SCREEN_TIME to screenTime,
        KEY_MOBILE_DATA to mobileData,
        KEY_WIFI_DATA to wifiData,
    )

    /**
     * Retrieves a Map of app packages along with their usage statistics.
     *
     * @param context       The context to use for fetching app information.
     * @param startMsEpoch The start time of the interval in MS.
     * @param endMsEpoch The end time of the interval in MS.
     * @param onSuccess Callback which will be invoke after fetching usages.
     */
    fun getAppsUsageForInterval(
        context: Context,
        startMsEpoch: Long?,
        endMsEpoch: Long?,
        onSuccess: (MutableList<Map<String, Any>>) -> Unit,
    ) {
        if (startMsEpoch == null || endMsEpoch == null) {
            throw IllegalArgumentException("Either start or end time is null")
        }
        Thread {

            // Fetch usages for the date
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

            // Network (Wi-Fi / mobile) usage is no longer shown: skip those
            // NetworkStatsManager queries entirely and report zero data.
            val screenUsage = ScreenUsageHelper.fetchUsageForInterval(
                usageStatsManager = usageStatsManager,
                start = startMsEpoch,
                end = endMsEpoch
            )

            val packageManager = context.packageManager

            // Fetch set of all launchable apps
            val launchableApps = packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                0
            )

            val appsUsageMapList: MutableList<Map<String, Any>> = launchableApps
                .mapNotNull { info ->
                    val packageName = info.activityInfo.packageName
                    val screenTime = screenUsage.getOrDefault(packageName, 0L)

                    // Skip if app does not have any usage
                    if (screenTime <= 0L) {
                        null
                    } else {
                        getAppInfoMap(
                            packageName = packageName,
                            screenTime = screenTime,
                            mobileData = 0L,
                            wifiData = 0L,
                        )
                    }
                }.toMutableList()


            onSuccess(appsUsageMapList)
        }.start()
    }
}