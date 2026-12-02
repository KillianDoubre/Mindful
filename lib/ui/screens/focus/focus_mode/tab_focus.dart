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
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:flutter_animate/flutter_animate.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mindful/config/navigation/app_routes.dart';
import 'package:mindful/core/enums/item_position.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/core/extensions/ext_num.dart';
import 'package:mindful/core/extensions/ext_widget.dart';
import 'package:mindful/providers/focus/focus_mode_provider.dart';
import 'package:mindful/core/services/systems_repository.dart';
import 'package:mindful/providers/systems/systems_provider.dart';
import 'package:mindful/ui/common/default_list_tile.dart';
import 'package:mindful/ui/common/rounded_container.dart';
import 'package:mindful/ui/common/sliver_active_session_alert.dart';
import 'package:mindful/ui/common/sliver_tabs_bottom_padding.dart';
import 'package:mindful/ui/common/styled_text.dart';
import 'package:mindful/ui/screens/focus/focus_mode/focus_distracting_apps_list.dart';
import 'package:mindful/ui/screens/focus/focus_mode/focus_configurations.dart';
import 'package:slide_action/slide_action.dart';

class TabFocus extends StatelessWidget {
  const TabFocus({super.key, this.autoStart = false});

  /// Start a session with the current profile as soon as the screen opens
  /// (one-tap start from the quick settings tile).
  final bool autoStart;

  @override
  Widget build(BuildContext context) {
    return CustomScrollView(
      physics: const BouncingScrollPhysics(),
      slivers: [
        /// Information
        StyledText(context.locale.focus_tab_info).sliver,

        8.vSliverBox,

        const SliverActiveSessionAlert(),

        if (autoStart) const _FocusAutoStarter().sliver,

        const FocusConfigurations(),

        /// Swipe to start focus session
        2.vSliverBox,
        Consumer(
          builder: (_, WidgetRef ref, __) {
            final thumbWidth = MediaQuery.of(context).size.width * 0.25;

            return SlideAction(
              trackHeight: 64,
              actionSnapThreshold: 0.6,
              stretchThumb: true,
              thumbWidth: thumbWidth,
              thumbDragStartBehavior: DragStartBehavior.down,
              trackBuilder: (context, currentState) => DefaultListTile(
                margin: EdgeInsets.zero,
                color: Theme.of(context).colorScheme.primary,
                position: ItemPosition.bottom,
                title: Padding(
                  padding: EdgeInsetsGeometry.only(left: thumbWidth),
                  child: StyledText(
                    context.locale.focus_session_start_button,
                    color: Theme.of(context).colorScheme.onPrimary,
                    fontSize: 16,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ),
              thumbBuilder: (context, currentState) => RoundedContainer(
                color: Theme.of(context).colorScheme.primaryContainer,
                margin: EdgeInsets.all(0),
                borderRadius:
                    BorderRadius.only(bottomLeft: Radius.circular(24)),
                child: Icon(
                  FluentIcons.chevron_right_20_filled,
                  color: Theme.of(context).colorScheme.onPrimaryContainer,
                ),
              ),
              action: () => startFocusSession(context, ref),
            );
          },
        ).sliver,

        40.vSliverBox,
        const FocusDistractingAppsList(),

        const SliverTabsBottomPadding(),
      ],
    );
  }
}

/// Starts a session once the focus profile is loaded, then steps aside.
class _FocusAutoStarter extends ConsumerStatefulWidget {
  const _FocusAutoStarter();

  @override
  ConsumerState<_FocusAutoStarter> createState() => _FocusAutoStarterState();
}

class _FocusAutoStarterState extends ConsumerState<_FocusAutoStarter> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) async {
      await ref.read(focusModeProvider.notifier).ready;
      if (!mounted) return;
      // An already running session is not an error here: just show it
      if (ref.read(focusModeProvider).activeSession.value != null) {
        Navigator.of(context).pushNamed(AppRoutes.activeSessionPath);
        return;
      }
      await startFocusSession(context, ref);
    });
  }

  @override
  Widget build(BuildContext context) => const SizedBox.shrink();
}

/// Validates and starts a focus session with the current profile, then opens
/// the active session screen.
Future<void> startFocusSession(BuildContext context, WidgetRef ref) async {
  final focusMode = ref.read(focusModeProvider);

  /// If another focus session is already active
  if (focusMode.activeSession.value != null) {
    context.showSnackAlert(
      context.locale.focus_session_already_active_snack_alert,
    );
    return;
  }

  // If no distracting apps selected
  if (focusMode.focusProfile.distractingApps.isEmpty) {
    context.showSnackAlert(
      context.locale.focus_session_minimum_apps_snack_alert,
    );
    return;
  }

  await ref.read(focusModeProvider.notifier).startNewSession();
  final session = ref.read(focusModeProvider).activeSession.valueOrNull;
  final selectedSystemId = await ref.read(selectedFocusSystemProvider.future);
  if (session != null) {
    await SystemsRepository.instance.linkFocusSession(
      session.id,
      selectedSystemId,
    );
  }

  await Future.delayed(300.ms);
  if (context.mounted) {
    Navigator.of(context).pushNamed(AppRoutes.activeSessionPath);
  }
}
