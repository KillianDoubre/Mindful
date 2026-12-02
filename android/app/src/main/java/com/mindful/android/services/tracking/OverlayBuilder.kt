package com.mindful.android.services.tracking

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.MainThread
import com.mindful.android.R
import com.mindful.android.enums.RestrictionType
import com.mindful.android.models.RestrictionState
import com.mindful.android.utils.AppUtils
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.ImpulseStats
import com.mindful.android.utils.ThreadUtils
import com.mindful.android.helpers.storage.SharedPrefsHelper
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object OverlayBuilder {
    private const val TASKS_DEEP_LINK = "com.mindful.android://open/tasks"

    /// Fallback pause length when the countdown state cannot be read.
    /// The real one grows with each opening of the day (see [ImpulseStats]).
    private const val UNLOCK_DELAY_SECONDS = 15

    @MainThread
    fun buildFullScreenOverlay(
        context: Context,
        packageName: String,
        state: RestrictionState,
        dismissOverlay: () -> Unit,
        addReminderDelay: ((futureMinutes: Int) -> Unit)? = null,
    ): View {
        // Inflate the custom layout for the dialog
        val inflater = LayoutInflater.from(context)
        val sheetView = inflater.inflate(R.layout.overlay_full_screen_layout, null)

        // Resolve app icon and label
        val (appName, appIcon) = getAppLabelAndIcon(context, packageName)

        // App infos
        val appNameTxt = sheetView.findViewById<TextView>(R.id.overlay_sheet_app_name)
        val appIconImg = sheetView.findViewById<ImageView>(R.id.overlay_sheet_app_icon)
        appNameTxt.text = appName
        appIconImg.setImageDrawable(appIcon)

        // Emergency button (Visible only if limit is exhausted)
        if (state.screenTimeUsed >= state.screenTimeLimit) {
            val emergencyBtn = sheetView.findViewById<Button>(R.id.overlay_sheet_btn_emergency)
            emergencyBtn.visibility = View.VISIBLE
            emergencyBtn.setOnClickListener {
                ThreadUtils.runOnMainThread {
                    /// Open mindful
                    context.applicationContext.startActivity(
                        AppUtils.getIntentForMindfulUri(
                            context,
                            "com.mindful.android://open/appDashboard?package=$packageName"
                        )
                    )

                    /// Remove overlay
                    dismissOverlay.invoke()
                }
            }
        }

        // Limit type
        val limitType = sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_type)
        limitType.text = context.getString(
            when (state.type) {
                RestrictionType.FOCUS -> R.string.app_paused_restriction_focus_mode
                RestrictionType.LAUNCH_COUNT -> R.string.app_paused_restriction_launch_count
                RestrictionType.APP_TIMER -> R.string.app_paused_restriction_app_timer
                RestrictionType.APP_ACTIVE_PERIOD -> R.string.app_paused_restriction_app_active_period
                RestrictionType.GROUP_TIMER -> R.string.app_paused_restriction_group_timer
                RestrictionType.GROUP_ACTIVE_PERIOD -> R.string.app_paused_restriction_group_active_period
            }
        )

        // Limit information
        val limitInfo = sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_info)
        limitInfo.text = getRestrictionInfo(context, state)

        // Limit progress, and use more layout
        if (state.screenTimeLimit > 0 && state.screenTimeUsed > 0) {
            // Make limit parent container visible
            val limitContainer =
                sheetView.findViewById<LinearLayout>(R.id.overlay_sheet_limit_container)
            limitContainer.visibility = View.VISIBLE

            // calculate limit in minutes
            val usedLimitMins = (state.screenTimeUsed / 60).toInt()
            val totalLimitMins = (state.screenTimeLimit / 60).toInt()
            val leftLimitMins = if (usedLimitMins < totalLimitMins) totalLimitMins - usedLimitMins
            else 0

            // Progress bar
            val progressBar = sheetView.findViewById<ProgressBar>(R.id.overlay_sheet_limit_progress)
            progressBar.max = state.screenTimeLimit.toInt()
            progressBar.setProgress(state.screenTimeUsed.toInt(), true)

            // limit spent text
            val limitSpentTxt = sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_spent)
            limitSpentTxt.text = DateTimeUtils.minutesToTimeStr(usedLimitMins)

            // limit left text
            val limitLeftTxt = sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_left)
            limitLeftTxt.text = DateTimeUtils.minutesToTimeStr(leftLimitMins)

            // Wish to use more? options layout
            if (leftLimitMins > 0) {
                val useMoreOptions =
                    sheetView.findViewById<LinearLayout>(R.id.overlay_sheet_limit_options_use_more)
                useMoreOptions.visibility = View.VISIBLE

                // Iterate over reminders and the button ids map and set click listener
                // and make them visible if the left limit is more than the specified reminder time
                addReminderDelay?.let { callback ->
                    mapOf(
                        2 to R.id.overlay_sheet_reminder_option_btn_two_mins,
                        5 to R.id.overlay_sheet_reminder_option_btn_five_mins,
                        10 to R.id.overlay_sheet_reminder_option_btn_ten_mins,
                        20 to R.id.overlay_sheet_reminder_option_btn_twenty_mins
                    ).forEach { (reminder, btnId) ->
                        // Always show 2 minute option if left minutes > 0
                        if (reminder == 2 || leftLimitMins >= reminder) {
                            val button = sheetView.findViewById<Button>(btnId)
                            button.visibility = View.VISIBLE
                            button.setOnClickListener {
                                callback(reminder)
                                dismissOverlay.invoke()
                            }
                        }
                    }
                }
            }
        }

        // Close app button
        val closeAppBtn = sheetView.findViewById<Button>(R.id.overlay_sheet_btn_close_app)
        closeAppBtn.text = context.getString(R.string.app_paused_overlay_button_close_app, appName)
        closeAppBtn.setOnClickListener {
            ThreadUtils.runOnMainThread {
                /// Go to home
                val homeIntent = Intent(Intent.ACTION_MAIN)
                homeIntent.addCategory(Intent.CATEGORY_HOME)
                homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.applicationContext.startActivity(homeIntent)

                /// Remove overlay
                dismissOverlay.invoke()
            }
        }

        return sheetView
    }

    @MainThread
    fun buildIntentionOverlay(
        context: Context,
        packageName: String,
        isLimitExhausted: Boolean,
        isLimitCheckPending: Boolean,
        dismissOverlay: () -> Unit,
        onIntentionConfirmed: () -> Unit,
    ): View {
        val sheetView = LayoutInflater.from(context)
            .inflate(R.layout.overlay_full_screen_layout, null)
        val (appName, appIcon) = getAppLabelAndIcon(context, packageName)

        sheetView.findViewById<TextView>(R.id.overlay_sheet_app_name).text = appName
        sheetView.findViewById<ImageView>(R.id.overlay_sheet_app_icon).setImageDrawable(appIcon)
        sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_type).text =
            context.getString(R.string.opening_intent_overlay_title)
        sheetView.findViewById<TextView>(R.id.overlay_sheet_limit_info).text =
            context.getString(R.string.opening_intent_overlay_question, appName)

        sheetView.findViewById<View>(R.id.overlay_sheet_btn_close_app).visibility = View.GONE
        sheetView.findViewById<View>(R.id.overlay_sheet_intention_container).visibility =
            View.VISIBLE
        sheetView.findViewById<View>(R.id.overlay_sheet_intention_actions).visibility =
            View.VISIBLE

        val continueButton =
            sheetView.findViewById<Button>(R.id.overlay_sheet_btn_intention_continue)
        continueButton.tag = if (isLimitCheckPending) null else isLimitExhausted
        if (isLimitExhausted && !isLimitCheckPending) {
            continueButton.text = context.getString(R.string.app_paused_overlay_button_emergency)
        }

        // The continue button only unlocks once the countdown has elapsed AND the
        // restriction check has resolved (see [resolveIntentionLimit]). Seconds left
        // are kept on the countdown view's tag so both paths can read the state.
        // Each opening of the day waits longer (10s -> 15s -> 25s -> 35s)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val unlockDelaySec = ImpulseStats.delaySecondsFor(
            ImpulseStats.opensOn(
                SharedPrefsHelper.recordImpulse(context, ImpulseStats.Event.OPEN),
                today,
            )
        )

        val countdownTxt =
            sheetView.findViewById<TextView>(R.id.overlay_sheet_intention_countdown)
        countdownTxt.tag = unlockDelaySec
        countdownTxt.text = unlockDelaySec.toString()

        val countDownTimer = object : CountDownTimer(unlockDelaySec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = ((millisUntilFinished + 999L) / 1000L).toInt()
                countdownTxt.tag = secondsLeft
                countdownTxt.text = secondsLeft.toString()
                refreshContinueButton(sheetView)
            }

            override fun onFinish() {
                countdownTxt.tag = 0
                countdownTxt.text = 0.toString()
                refreshContinueButton(sheetView)
            }
        }

        // Do not keep ticking after the overlay is removed from the window
        sheetView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) = countDownTimer.cancel()
        })

        refreshContinueButton(sheetView)
        countDownTimer.start()

        bindSuggestions(context, sheetView, dismissOverlay)

        sheetView.findViewById<Button>(R.id.overlay_sheet_btn_intention_cancel)
            .setOnClickListener {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.applicationContext.startActivity(homeIntent)
                SharedPrefsHelper.recordImpulse(context, ImpulseStats.Event.RESISTED)
                dismissOverlay.invoke()
            }

        continueButton.setOnClickListener {
            val resolvedLimitExhausted = continueButton.tag as? Boolean ?: return@setOnClickListener
            if (resolvedLimitExhausted) {
                context.applicationContext.startActivity(
                    AppUtils.getIntentForMindfulUri(
                        context,
                        "com.mindful.android://open/appDashboard?package=$packageName"
                    )
                )
            } else {
                SharedPrefsHelper.recordImpulse(context, ImpulseStats.Event.CONTINUED)
                onIntentionConfirmed.invoke()
            }
            dismissOverlay.invoke()
        }

        return sheetView
    }

    /**
     * Offers the most urgent task and a random system as better uses of the
     * moment. Tapping one opens it in Mindful instead of the app.
     */
    @MainThread
    private fun bindSuggestions(
        context: Context,
        sheetView: View,
        dismissOverlay: () -> Unit,
    ) {
        val suggestions = runCatching {
            JSONObject(SharedPrefsHelper.getSetIntentionSuggestionsJson(context, null))
        }.getOrNull() ?: return

        fun openInMindful(uri: String) {
            // Picking a better use of the moment is a resisted impulse too
            SharedPrefsHelper.recordImpulse(context, ImpulseStats.Event.RESISTED)
            runCatching {
                context.applicationContext.startActivity(
                    AppUtils.getIntentForMindfulUri(context, uri)
                )
            }
            dismissOverlay.invoke()
        }

        var hasAny = false

        suggestions.optJSONObject("task")?.let { task ->
            val title = task.optString("title")
            if (title.isBlank()) return@let
            hasAny = true
            sheetView.findViewById<View>(R.id.overlay_sheet_suggestion_task).apply {
                visibility = View.VISIBLE
                setOnClickListener { openInMindful(TASKS_DEEP_LINK) }
            }
            sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_task_label).text =
                context.getString(
                    if (task.optBoolean("isUrgent")) R.string.opening_intent_suggestion_task_label
                    else R.string.opening_intent_suggestion_next_task_label
                )
            sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_task_title).text = title
            val due = task.optString("dueLabel")
            if (due.isNotBlank()) {
                sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_task_subtitle)
                    .apply {
                        visibility = View.VISIBLE
                        text = due
                    }
            }
        }

        suggestions.optJSONArray("systems")?.let { systems ->
            if (systems.length() == 0) return@let
            val system = systems.optJSONObject(Random.nextInt(systems.length())) ?: return@let
            val name = system.optString("name")
            if (name.isBlank()) return@let
            hasAny = true
            val id = system.optInt("id")
            sheetView.findViewById<View>(R.id.overlay_sheet_suggestion_system).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    openInMindful("com.mindful.android://open/systemDetail?id=$id")
                }
            }
            sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_system_label).text =
                context.getString(R.string.opening_intent_suggestion_system_label)
            sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_system_title).text = name
            val identity = system.optString("identity")
            if (identity.isNotBlank()) {
                sheetView.findViewById<TextView>(R.id.overlay_sheet_suggestion_system_subtitle)
                    .apply {
                        visibility = View.VISIBLE
                        text = "« $identity »"
                    }
            }
        }

        if (hasAny) {
            sheetView.findViewById<View>(R.id.overlay_sheet_suggestions).visibility = View.VISIBLE
        }
    }

    @MainThread
    fun resolveIntentionLimit(sheetView: View, isLimitExhausted: Boolean) {
        val continueButton =
            sheetView.findViewById<Button>(R.id.overlay_sheet_btn_intention_continue)
        continueButton.tag = isLimitExhausted
        continueButton.text = sheetView.context.getString(
            if (isLimitExhausted) R.string.app_paused_overlay_button_emergency
            else R.string.opening_intent_button_continue
        )
        refreshContinueButton(sheetView)
    }

    @MainThread
    private fun refreshContinueButton(sheetView: View) {
        val continueButton =
            sheetView.findViewById<Button>(R.id.overlay_sheet_btn_intention_continue)
        val secondsLeft = sheetView
            .findViewById<TextView>(R.id.overlay_sheet_intention_countdown)
            .tag as? Int ?: UNLOCK_DELAY_SECONDS

        continueButton.isEnabled = secondsLeft <= 0 && continueButton.tag is Boolean
        continueButton.alpha = if (continueButton.isEnabled) 1f else 0.5f
    }


    fun getAppLabelAndIcon(
        context: Context,
        packageName: String,
    ): Pair<String, Drawable> {
        val packageManager = context.packageManager
        val info = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        val appName = packageManager.getApplicationLabel(info).toString()
        val appIcon = packageManager.getApplicationIcon(info)

        return appName to appIcon
    }

    private fun getRestrictionInfo(
        context: Context,
        state: RestrictionState,
    ): String {
        val isLimitExhausted = state.screenTimeUsed >= state.screenTimeLimit

        return when (state.type) {
            RestrictionType.FOCUS ->
                context.getString(R.string.app_paused_reason_focus_session)

            RestrictionType.LAUNCH_COUNT ->
                context.getString(R.string.app_paused_reason_launch_count_out)

            RestrictionType.APP_TIMER ->
                if (isLimitExhausted) context.getString(R.string.app_paused_reason_app_timer_out)
                else context.getString(R.string.app_paused_reason_app_timer_left)

            RestrictionType.APP_ACTIVE_PERIOD ->
                context.getString(R.string.app_paused_reason_app_active_period_over)

            RestrictionType.GROUP_TIMER ->
                if (isLimitExhausted) context.getString(
                    R.string.app_paused_reason_group_timer_out,
                    state.groupName
                )
                else context.getString(R.string.app_paused_reason_group_timer_left, state.groupName)

            RestrictionType.GROUP_ACTIVE_PERIOD ->
                context.getString(
                    R.string.app_paused_reason_group_active_period_over,
                    state.groupName
                )
        }
    }
}
