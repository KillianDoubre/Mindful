package com.mindful.android.services.tracking

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.WorkerThread
import com.mindful.android.AppConstants
import com.mindful.android.R
import com.mindful.android.generics.ServiceBinder
import com.mindful.android.helpers.device.NotificationHelper
import com.mindful.android.helpers.device.ServiceAccessGuard
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.services.notification.MindfulNotificationListenerService
import com.mindful.android.enums.RestrictionType
import com.mindful.android.utils.ForegroundAppResolver
import java.util.concurrent.ConcurrentHashMap

class MindfulTrackerService : Service() {
    companion object {
        private const val TAG = "Mindful.MindfulTrackerService"

        // Returning to an app within this window counts as resuming from the
        // background (not a fresh open), so the intention prompt is not shown
        // again. A real open — first time, or after a longer absence — still prompts.
        private const val RESUME_WINDOW_MS = 5 * 60 * 1000L

        /// How often the system-bound services are checked (see [ServiceAccessGuard]).
        private const val HEAL_INTERVAL_MS = 60 * 1000L
    }

    private val mBinder = ServiceBinder(this@MindfulTrackerService)

    /// Foreground bookkeeping used to tell a fresh app open apart from a quick
    /// background -> foreground return (see [onNewAppLaunch]).
    private var lastForegroundPkg: String? = null
    private val leftBackgroundAtMillis = HashMap<String, Long>()

    /// Packages whose conscious-opening prompt was actually passed (Continue after
    /// the countdown). Only these may skip the prompt on a background return:
    /// cancelling the prompt, then reopening the app, must show it again in full.
    private val confirmedIntentPkgs = ConcurrentHashMap.newKeySet<String>()

    private lateinit var overlayManager: OverlayManager
    private lateinit var reminderManager: ReminderManager

    private lateinit var restrictionManager: RestrictionManager
    val getRestrictionManager get() = restrictionManager

    private lateinit var launchTrackingManager: LaunchTrackingManager
    val getLaunchTrackingManager get() = launchTrackingManager

    override fun onCreate() {
        overlayManager = OverlayManager(this)
        reminderManager = ReminderManager(overlayManager, ::onNewAppLaunch)
        restrictionManager = RestrictionManager(this, ::stopIfNoUsage)
        launchTrackingManager = LaunchTrackingManager(
            context = this,
            onNewAppLaunched = ::onNewAppLaunch,
            dismissOverlay = { overlayManager.dismissSheetOverlay() },
            cancelReminders = { reminderManager.cancelReminders() },
        )
        super.onCreate()
        // The tracker is restarted after the process is killed; the
        // notification listener and accessibility are not, so bring them back,
        // then keep checking: they can also be turned off while we keep running.
        healHandler.post(healRunnable)
        // A killed process may have left the screen gray: the next app
        // change turns it back on if a distracting app is still in front.
        GrayscaleManager.restore(this)
    }

    private val healHandler = Handler(Looper.getMainLooper())
    private val healRunnable = object : Runnable {
        override fun run() {
            ServiceAccessGuard.heal(this@MindfulTrackerService)
            healHandler.postDelayed(this, HEAL_INTERVAL_MS)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        if (intent?.action == ServiceBinder.ACTION_START_MINDFUL_SERVICE) {
            startFgService()
            return START_STICKY
        }

        stopIfNoUsage()
        return START_NOT_STICKY
    }

    private fun startFgService() {
        try {
            val notification = NotificationHelper.buildFgServiceNotification(
                this,
                getString(R.string.app_blocker_running_notification_info)
            )
            startForeground(AppConstants.TRACKER_SERVICE_NOTIFICATION_ID, notification)
            Log.d(TAG, "startFgService: TRACKER service started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "startFgService: Failed to start TRACKER service", e)
            SharedPrefsHelper.insertCrashLogToPrefs(this, e)
            stopIfNoUsage()
        }
    }

    fun onMidnightReset() {
        restrictionManager.resetCache()
        overlayManager.dismissSheetOverlay()
        val reminderAwaiting = reminderManager.cancelReminders()

        // Means app is active but timer is not over and now it is reset so re-launch same event again
        if (reminderAwaiting) launchTrackingManager.reInvokeLastLaunchEvent()
    }


    @WorkerThread
    private fun onNewAppLaunch(packageName: String) {
        try {
            // Gray while a distracting app is in front, colors back anywhere
            // else. Our own overlay sits on top of that app: it changes nothing.
            if (packageName != this.packageName) {
                GrayscaleManager.apply(this, restrictionManager.isGrayscaleApp(packageName))
            }

            // Accessibility events emitted by our own overlay, or by the app it
            // covers, must never dismiss or recreate it while the user is
            // choosing an intention. Any other app in front means the user
            // left (home button, app switch): the overlay must go with it,
            // otherwise it lingers on the home screen with its countdown
            // already over, and the next opening skips the pause entirely.
            if (overlayManager.hasSheetOverlay) {
                val coveredPackage = overlayManager.sheetPackage
                if (packageName == this.packageName || packageName == coveredPackage) return
                overlayManager.dismissSheetOverlay()
            }

            // Tell a fresh open apart from a quick background -> foreground return.
            // The same package re-firing (e.g. unlocking back into it) or coming
            // back within RESUME_WINDOW_MS counts as a resume, not a new open.
            val nowMs = SystemClock.elapsedRealtime()
            val previousPkg = lastForegroundPkg
            if (previousPkg != null && previousPkg != packageName) {
                leftBackgroundAtMillis[previousPkg] = nowMs
            }
            val awayMs =
                leftBackgroundAtMillis[packageName]?.let { nowMs - it } ?: Long.MAX_VALUE
            val isReturningFromBackground =
                confirmedIntentPkgs.contains(packageName) &&
                        (previousPkg == packageName || awayMs < RESUME_WINDOW_MS)
            lastForegroundPkg = packageName

            reminderManager.cancelReminders()

            val isIntentPromptEnabled =
                restrictionManager.getIntentPromptGroup(packageName) != null

            // Skip the intention prompt on a background return; enforcement
            // (block overlay + reminders) still runs via the normal path below.
            var isFreshOpen = isIntentPromptEnabled && !isReturningFromBackground

            // Opening an app that has a notification waiting is a reply, not a
            // browse: taxing it with the conscious-opening delay only punishes
            // the legitimate use. Checked before the foreground confirmation
            // below, which is the expensive one.
            if (isFreshOpen &&
                MindfulNotificationListenerService.hasPendingNotification(packageName)
            ) {
                Log.d(TAG, "onNewAppLaunch: $packageName has a pending notification, no delay")
                confirmedIntentPkgs.add(packageName)
                isFreshOpen = false
            }

            // A launch event does not prove the app reached the foreground, so
            // confirm against the usage events before interrupting the user.
            // Phantom events leave the bookkeeping untouched, otherwise the real
            // open that follows would look like a background return and skip the
            // prompt. Enforcement is deliberately left on its normal path below.
            if (isFreshOpen && !ForegroundAppResolver.isForegroundConfirmed(this, packageName)) {
                Log.d(TAG, "onNewAppLaunch: Ignoring phantom launch event of $packageName")
                lastForegroundPkg = previousPkg
                isFreshOpen = false
            }

            if (isFreshOpen) {
                // Resolve inexpensive restrictions first, then cover the target app
                // before querying the heavier UsageEvents history.
                val immediateState = restrictionManager.isAppRestricted(
                    packageName = packageName,
                    includeScreenTime = false,
                )
                if (immediateState != null && immediateState.timeLeftMillis <= 0L) {
                    if (immediateState.type == RestrictionType.APP_TIMER ||
                        immediateState.type == RestrictionType.GROUP_TIMER
                    ) {
                        showIntentionPrompt(packageName, true)
                    } else {
                        overlayManager.showSheetOverlay(packageName, immediateState)
                    }
                    return
                }

                showIntentionPrompt(
                    packageName = packageName,
                    isLimitExhausted = false,
                    isLimitCheckPending = true,
                )

                val evaluatedState = restrictionManager.isAppRestricted(
                    packageName = packageName,
                    incrementLaunchCount = false,
                )
                Log.d(TAG, "onNewAppLaunch: $packageName's evaluated state => $evaluatedState")

                if (evaluatedState != null && evaluatedState.timeLeftMillis > 0L) {
                    reminderManager.scheduleReminders(packageName, evaluatedState)
                }
                val isTimerExhausted = evaluatedState != null &&
                        evaluatedState.timeLeftMillis <= 0L &&
                        (evaluatedState.type == RestrictionType.APP_TIMER ||
                                evaluatedState.type == RestrictionType.GROUP_TIMER)
                overlayManager.resolveIntentionLimit(isTimerExhausted)
                return
            }

            /// No conscious-opening prompt (or a background return): evaluate
            /// restrictions normally — shows the block overlay if the limit is
            /// exhausted and schedules reminders otherwise.
            val currentOrFutureState = restrictionManager.isAppRestricted(packageName)
            Log.d(TAG, "onNewAppLaunch: $packageName's evaluated state => $currentOrFutureState")

            currentOrFutureState?.let {
                /// Already restricted
                if (it.timeLeftMillis <= 0L) {
                    overlayManager.showSheetOverlay(
                        packageName = packageName,
                        restrictionState = it,
                    )
                    return
                }
                /// Under limit but will be exhausted in some time
                else {
                    reminderManager.scheduleReminders(
                        packageName = packageName,
                        state = it,
                    )
                }
            }

        } catch (e: Exception) {
            SharedPrefsHelper.insertCrashLogToPrefs(this, e)
            Log.e(TAG, "onNewAppLaunch: Failed to process new app launch event", e)
        }
    }

    private fun showIntentionPrompt(
        packageName: String,
        isLimitExhausted: Boolean,
        isLimitCheckPending: Boolean = false,
    ) {
        confirmedIntentPkgs.remove(packageName)
        overlayManager.showIntentionOverlay(
            packageName = packageName,
            isLimitExhausted = isLimitExhausted,
            isLimitCheckPending = isLimitCheckPending,
            onIntentionConfirmed = { confirmedIntentPkgs.add(packageName) },
        )
    }

    private fun stopIfNoUsage() {
        if (restrictionManager.isIdle) {
            Log.d(TAG, "Service no longer needed, stopping")
            launchTrackingManager.dispose()
            reminderManager.cancelReminders()
            overlayManager.dismissSheetOverlay()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        // Also clears the shared blocking-overlay state, which the accessibility
        // service reads: leaving it set would mute the content blockers for good.
        overlayManager.dismissSheetOverlay()
        healHandler.removeCallbacks(healRunnable)
        GrayscaleManager.restore(this)
        Log.d(TAG, "onDestroy: TRACKER service destroyed successfully")
        super.onDestroy()
    }


    override fun onBind(intent: Intent): IBinder? {
        return if (intent.action == ServiceBinder.ACTION_BIND_TO_MINDFUL) mBinder else null
    }
}
