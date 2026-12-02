/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

import 'package:fluentui_system_icons/fluentui_system_icons.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/providers/system/permissions_provider.dart';
import 'package:mindful/providers/system/services_health_provider.dart';
import 'package:mindful/ui/common/sliver_primary_action_container.dart';

/// Shown on the dashboard only when a protection has silently stopped, so it
/// never goes unnoticed until a blocker fails. Invisible when all is well.
class SliverServicesHealthAlert extends ConsumerWidget {
  const SliverServicesHealthAlert({super.key});

  static const _grantCommand =
      'adb shell pm grant com.mindful.android android.permission.WRITE_SECURE_SETTINGS';

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final health = ref.watch(servicesHealthProvider);

    final (title, info, button) = switch (health) {
      ServicesHealth(accessibilityOff: true) => (
          'Accessibilité coupée',
          'Shorts, sites, applis de rencontre et protection anti-désactivation ne sont plus bloqués.',
          FilledButton(
            onPressed: () => ref
                .read(permissionProvider.notifier)
                .askAccessibilityPermission(),
            child: const Text('Réactiver'),
          ),
        ),
      ServicesHealth(notificationsOff: true) => (
          'Notifications non interceptées',
          'Le regroupement et l’historique des notifications sont à l’arrêt.',
          FilledButton(
            onPressed: () => ref
                .read(permissionProvider.notifier)
                .askNotificationAccessPermission(),
            child: const Text('Vérifier'),
          ),
        ),
      _ => (
          'Réparation automatique inactive',
          'Si Android coupe l’accessibilité, Mindful ne pourra plus la réactiver seul. Accorde la permission depuis un ordinateur.',
          FilledButton(
            onPressed: () {
              Clipboard.setData(const ClipboardData(text: _grantCommand));
              context.showSnackAlert('Commande adb copiée');
            },
            child: const Text('Copier la commande'),
          ),
        ),
    };

    return SliverPrimaryActionContainer(
      isVisible: health.hasProblem,
      icon: FluentIcons.shield_error_20_regular,
      margin: const EdgeInsets.symmetric(vertical: 4),
      title: title,
      information: info,
      positiveBtn: button,
    );
  }
}
