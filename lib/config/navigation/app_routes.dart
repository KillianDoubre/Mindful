/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

import 'package:flutter/material.dart';
import 'package:mindful/core/enums/usage_type.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/ui/onboarding/onboarding_screen.dart';
import 'package:mindful/ui/screens/active_session/active_session_screen.dart';
import 'package:mindful/ui/screens/app_dashboard/app_dashboard_screen.dart';
import 'package:mindful/ui/screens/focus/focus_screen.dart';
import 'package:mindful/ui/screens/productivity/capture_screen.dart';
import 'package:mindful/ui/screens/home/home_screen.dart';
import 'package:mindful/ui/screens/parental_controls/parental_controls_screen.dart';
import 'package:mindful/ui/screens/restriction_groups/restriction_groups_screen.dart';
import 'package:mindful/ui/screens/settings/settings_screen.dart';
import 'package:mindful/ui/screens/dating_blocking/dating_blocking_screen.dart';
import 'package:mindful/ui/screens/shorts_blocking/shorts_blocking_screen.dart';
import 'package:mindful/ui/screens/notifications/notifications_screen.dart';
import 'package:mindful/ui/screens/productivity/notes_screen.dart';
import 'package:mindful/ui/screens/productivity/tasks_screen.dart';
import 'package:mindful/ui/screens/systems/system_detail_screen.dart';
import 'package:mindful/ui/screens/weekly_review/weekly_review_history_screen.dart';
import 'package:mindful/ui/screens/weekly_review/weekly_review_screen.dart';
import 'package:mindful/ui/screens/websites_blocking/websites_blocking_screen.dart';
import 'package:mindful/ui/splash_screen.dart';

class AppRoutes {
  static const String rootSplashPath = '/';
  static const String onboardingPath = '/onboarding';
  static const String settingsPath = '/settings';

  static const String homePath = '/home';
  static const String activeSessionPath = '/activeSession';
  static const String focusModePath = '/focus';

  static const String parentalControlsPath = '/parentalControls';
  static const String restrictionGroupsPath = '/restrictionGroups';
  static const String shortsBlockingPath = '/shortsBlocking';
  static const String datingBlockingPath = '/datingBlocking';
  static const String websitesBlockingPath = '/websitesBlocking';
  static const String tasksPath = '/tasks';
  static const String notesPath = '/notes';
  static const String capturePath = '/capture';
  static const String weeklyReviewPath = '/weeklyReview';
  static const String weeklyReviewHistoryPath = '/weeklyReviewHistory';
  static const String systemDetailPath = '/systemDetail';

  static const String appDashboardPath = '/appDashboard';
  static const String notificationsPath = '/notifications';

  static final Map<String, Widget Function(BuildContext)> routes = {
    /// Root
    rootSplashPath: (context) => const SplashScreen(),

    /// Onboarding screen
    onboardingPath: (context) => OnboardingScreen(
          isOnboardingDone:
              context.resolveParam<bool>("isOnboardingDone") ?? false,
        ),

    /// Settings screen
    settingsPath: (context) => SettingsScreen(
          initialTabIndex: context.resolveParam<int>("tab"),
        ),

    /// Home screen
    homePath: (context) => HomeScreen(
          initialTabIndex: context.resolveParam<int>("tab"),
        ),

    /// Parental controls screen
    parentalControlsPath: (context) => const ParentalControlsScreen(),

    /// Restriction groups screen
    restrictionGroupsPath: (context) => const RestrictionGroupsScreen(),

    /// Shorts blocking screen
    shortsBlockingPath: (context) => const ShortsBlockingScreen(),

    /// Dating blocking screen
    datingBlockingPath: (context) => const DatingBlockingScreen(),

    /// Websites blocking screen
    websitesBlockingPath: (context) => const WebsitesBlockingScreen(),

    /// Personal productivity screens
    tasksPath: (context) => TasksScreen(
          openEditorOnStart: context.resolveParam<bool>("new") ?? false,
        ),
    notesPath: (context) => NotesScreen(
          openEditorOnStart: context.resolveParam<bool>("new") ?? false,
        ),

    /// Text shared from another app, saved as a task or a note
    capturePath: (context) => CaptureScreen(
          text: context.resolveParam<String>("text") ?? "",
          subject: context.resolveParam<String>("subject"),
        ),

    /// Sunday review and its history
    weeklyReviewPath: (context) => const WeeklyReviewScreen(),
    weeklyReviewHistoryPath: (context) => const WeeklyReviewHistoryScreen(),

    /// One system, e.g. from the conscious-opening suggestion
    systemDetailPath: (context) => SystemDetailScreen(
          systemId: context.resolveParam<int>("id") ?? -1,
        ),

    /// Notifications list screen
    notificationsPath: (context) => NotificationsScreen(
          initialTabIndex: context.resolveParam<int>("tab"),
        ),

    /// Focus mode screen
    focusModePath: (context) => FocusScreen(
          initialTabIndex: context.resolveParam<int>("tab"),
          autoStart: context.resolveParam<bool>("start") ?? false,
        ),

    /// Active focus session screen
    activeSessionPath: (context) => const ActiveSessionScreen(),

    /// App dashboard screen
    appDashboardPath: (context) => AppDashboardScreen(
          packageName: context.resolveParam<String>("package") ?? "",
          initialUsageType: UsageType.screenUsage,
          selectedDay: context.resolveParam<DateTime>("day"),
        ),
  };
}
