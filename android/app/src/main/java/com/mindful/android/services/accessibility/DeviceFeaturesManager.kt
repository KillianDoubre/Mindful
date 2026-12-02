package com.mindful.android.services.accessibility

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import com.mindful.android.AppConstants.SYSTEM_SETTINGS_PACKAGE
import com.mindful.android.R
import com.mindful.android.helpers.device.PermissionsHelper
import com.mindful.android.models.Wellbeing

class DeviceFeaturesManager(
    private val context: Context,
    private val blockedContentGoBack: (targetPackage: String) -> Unit,
) {

    /**
     * Checks if a blocked feature is open and applies restrictions.
     *
     * @param packageName The package name of the current app in focus.
     * @param node The root `AccessibilityNodeInfo` of the current screen.
     * @param wellbeing The user's `WellBeingSettings`.
     */
    fun blockFeatures(
        packageName: String,
        node: AccessibilityNodeInfo,
        wellbeing: Wellbeing,
    ) {

        /// Check if blocking is enabled for platforms
        val isFeatureOpen = when (packageName) {
            SYSTEM_SETTINGS_PACKAGE -> isSettingsTamperFeatureOpen(context, node) ||
                    isMindfulAppInfoOrNotificationAccessOpen(node)

            else -> false
        }

        if (isFeatureOpen) {
            blockedContentGoBack.invoke(packageName)
        }
    }

    /// Labels of the Settings app, resolved once in the device language
    private val forceStopLabels: Set<String> by lazy {
        settingsLabels(context, "force_stop") + FORCE_STOP_FALLBACK
    }
    private val notificationAccessLabels: Set<String> by lazy {
        settingsLabels(
            context,
            "manage_notification_access_title",
            "notification_access_detail_switch",
            "notification_listener_security_warning_title",
        ) + NOTIFICATION_ACCESS_FALLBACK
    }

    /**
     * Mindful's App info page (where "Force stop" kills every protection) and
     * the Notification access page (where batching can be switched off).
     * Only enforced while tamper protection (device admin) is on: the admin is
     * removed from Mindful during the modification window, which is the way out.
     */
    private fun isMindfulAppInfoOrNotificationAccessOpen(node: AccessibilityNodeInfo): Boolean {
        val appName = context.getString(R.string.app_name)
        val showsMindful = node.findAccessibilityNodeInfosByText(appName)
            .any { it.text?.toString()?.trim() == appName }
        if (!showsMindful) return false

        val isTamperPage =
            node.showsAny(forceStopLabels) || node.showsAny(notificationAccessLabels)
        return isTamperPage && PermissionsHelper.getAndAskAdminPermission(context, false)
    }

    companion object {
        private val FORCE_STOP_FALLBACK =
            setOf("Force stop", "Forcer l'arrêt", "Forcer l’arrêt", "Arrêt forcé")
        private val NOTIFICATION_ACCESS_FALLBACK = setOf(
            "Notification access", "Accès aux notifications",
            "Allow notification access", "Autoriser l'accès aux notifications",
            "Autoriser l’accès aux notifications",
        )

        /** Strings of the Settings app by resource name; missing ones are skipped. */
        private fun settingsLabels(context: Context, vararg names: String): Set<String> =
            runCatching {
                val res = context.packageManager
                    .getResourcesForApplication(SYSTEM_SETTINGS_PACKAGE)
                names.mapNotNull { name ->
                    val id = res.getIdentifier(name, "string", SYSTEM_SETTINGS_PACKAGE)
                    if (id == 0) null else res.getString(id)
                }.toSet()
            }.getOrDefault(emptySet())

        private fun AccessibilityNodeInfo.showsAny(labels: Set<String>): Boolean =
            labels.any { label ->
                findAccessibilityNodeInfosByText(label).any {
                    it.text?.toString()?.trim()?.equals(label, ignoreCase = true) == true
                }
            }

        /**
         * Checks if Device Settings features (Admin or Accessibility) are open for mindful.
         */
        private fun isSettingsTamperFeatureOpen(
            context: Context,
            node: AccessibilityNodeInfo,
        ): Boolean {
            val appName: String = context.getString(R.string.app_name)

            // Check for Admin section
            val isAdminSectionOpen =
                node.findAccessibilityNodeInfosByViewId("com.android.settings:id/admin_name")
                    .firstOrNull()?.text == appName


            // Check for Accessibility section
            val isAccessibilitySectionOpen =
                node.findAccessibilityNodeInfosByText(context.getString(R.string.accessibility_description))
                    .isNotEmpty() &&
                        node.findAccessibilityNodeInfosByText(appName)
                            .any { it.text == appName }



            return (isAdminSectionOpen || isAccessibilitySectionOpen) &&
                    PermissionsHelper.getAndAskAdminPermission(context, false)
        }
    }
}