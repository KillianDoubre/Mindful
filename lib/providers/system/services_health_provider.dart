/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

import 'package:flutter/widgets.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mindful/core/services/method_channel_service.dart';

/// What is broken among the protections Android can silently switch off
/// (an OEM cleaner killing Mindful, a reinstall dropping the adb grant...).
@immutable
class ServicesHealth {
  const ServicesHealth({
    this.accessibilityOff = false,
    this.notificationsOff = false,
    this.autoRepairOff = false,
  });

  /// Content blockers (Shorts, websites, dating, tamper protection) are down.
  final bool accessibilityOff;

  /// Batching / history is configured but notifications are not intercepted.
  final bool notificationsOff;

  /// WRITE_SECURE_SETTINGS is missing: accessibility will not come back alone.
  final bool autoRepairOff;

  bool get hasProblem => accessibilityOff || notificationsOff || autoRepairOff;

  factory ServicesHealth.fromNative(Map<String, bool> raw) {
    bool flag(String key) => raw[key] ?? true;
    return ServicesHealth(
      accessibilityOff: !flag('accessibility'),
      notificationsOff: (raw['notificationsNeeded'] ?? false) &&
          !(flag('notificationAccess') && flag('notificationListener')),
      autoRepairOff: !flag('secureSettings'),
    );
  }
}

final servicesHealthProvider =
    StateNotifierProvider<ServicesHealthNotifier, ServicesHealth>(
  (ref) => ServicesHealthNotifier(),
);

/// Checks the protections when the app starts and each time it comes back to
/// the foreground. Native tries to repair them first; a problem is only
/// reported if it is still there a few seconds later (rebinding is async).
class ServicesHealthNotifier extends StateNotifier<ServicesHealth>
    with WidgetsBindingObserver {
  ServicesHealthNotifier() : super(const ServicesHealth()) {
    WidgetsBinding.instance.addObserver(this);
    refresh();
  }

  static const _settleDelay = Duration(seconds: 3);

  Future<void> refresh() async {
    try {
      var health = ServicesHealth.fromNative(
        await MethodChannelService.instance.getServicesHealth(),
      );
      if (health.hasProblem) {
        await Future.delayed(_settleDelay);
        if (!mounted) return;
        health = ServicesHealth.fromNative(
          await MethodChannelService.instance.getServicesHealth(),
        );
      }
      if (mounted) state = health;
    } catch (_) {
      // Unknown is not broken: keep the banner hidden
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState appState) {
    if (appState == AppLifecycleState.resumed) refresh();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }
}
