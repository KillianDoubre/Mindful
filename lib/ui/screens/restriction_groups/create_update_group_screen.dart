/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

import 'dart:math';

import 'package:fluentui_system_icons/fluentui_system_icons.dart';
import 'package:flutter/material.dart';
import 'package:flutter_animate/flutter_animate.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mindful/core/database/adapters/time_of_day_adapter.dart';
import 'package:mindful/core/database/app_database.dart';
import 'package:mindful/core/enums/item_position.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/core/extensions/ext_duration.dart';
import 'package:mindful/core/extensions/ext_num.dart';
import 'package:mindful/core/extensions/ext_widget.dart';
import 'package:mindful/config/hero_tags.dart';
import 'package:mindful/providers/restrictions/apps_restrictions_provider.dart';
import 'package:mindful/providers/usage/todays_apps_usage_provider.dart';
import 'package:mindful/providers/restrictions/restriction_groups_provider.dart';
import 'package:mindful/providers/system/parental_controls_provider.dart';
import 'package:mindful/ui/common/default_expandable_list_tile.dart';
import 'package:mindful/ui/screens/restriction_groups/active_periods_content.dart';
import 'package:mindful/ui/common/default_fab_button.dart';
import 'package:mindful/ui/common/default_list_tile.dart';
import 'package:mindful/ui/common/scaffold_shell.dart';
import 'package:mindful/ui/common/sliver_distracting_apps_list.dart';
import 'package:mindful/ui/common/sliver_tabs_bottom_padding.dart';
import 'package:mindful/ui/common/usage_glance_card.dart';
import 'package:mindful/ui/dialogs/confirmation_dialog.dart';
import 'package:mindful/ui/dialogs/input_field_dialog.dart';
import 'package:mindful/ui/dialogs/timer_picker_dialog.dart';
import 'package:mindful/ui/transitions/default_hero.dart';

class CreateUpdateRestrictionGroupScreen extends ConsumerStatefulWidget {
  const CreateUpdateRestrictionGroupScreen({
    super.key,
    this.group,
    this.canUpdateTimer = true,
    this.canUpdateActivePeriod = true,
  });

  final RestrictionGroup? group;
  final bool canUpdateTimer;
  final bool canUpdateActivePeriod;

  @override
  ConsumerState<CreateUpdateRestrictionGroupScreen> createState() =>
      _CreateUpdateRestrictionGroupState();
}

class _CreateUpdateRestrictionGroupState
    extends ConsumerState<CreateUpdateRestrictionGroupScreen> {
  RestrictionGroup _group = const RestrictionGroup(
    id: 0,
    groupName: "Social Media",
    timerSec: 0,
    activePeriodStart: TimeOfDayAdapter.zero(),
    activePeriodEnd: TimeOfDayAdapter.zero(),
    periodDurationInMins: 0,
    activePeriods: [],
    isIntentPromptEnabled: false,
    isGrayscaleEnabled: false,
    distractingApps: [],
  );

  @override
  void initState() {
    super.initState();
    _group = widget.group ?? _group;
  }

  @override
  Widget build(BuildContext context) {
    final timeSpent = ref
            .watch(todaysAppsUsageProvider.select(
              (v) => v.value?.entries
                  .where((e) => _group.distractingApps.contains(e.key)),
            ))
            ?.fold(0, (time, entry) => time + entry.value.screenTime) ??
        0;
    final timeLeft = max(0, (_group.timerSec - timeSpent));

    final alreadyGroupedApps = ref
        .watch(appsRestrictionsProvider.select((v) => v.values
            .where((e) =>
                e.associatedGroupId != null && e.associatedGroupId != _group.id)
            .map((e) => e.appPackage)))
        .toList();

    return PopScope(
        canPop: false,
        onPopInvokedWithResult: ((didPop, _) {
          if (didPop) return;

          _exitChecks();
        }),
        child: ScaffoldShell(
          items: [
            NavbarItem(
              icon: FluentIcons.tab_desktop_bottom_20_regular,
              filledIcon: FluentIcons.tab_desktop_bottom_20_filled,
              titleText: _group.groupName,

              /// Create OR Update FAB
              fab: DefaultFabButton(
                heroTag: widget.group == null
                    ? null
                    : HeroTags.updateRestrictionGroupTag(_group.id),
                icon: widget.group == null
                    ? FluentIcons.add_20_filled
                    : FluentIcons.arrow_upload_20_filled,
                label: widget.group == null
                    ? context.locale.create_button
                    : context.locale.update_button,
                onPressed: widget.group == null
                    ? _createNewGroup
                    : _updateCurrentGroup,
              ),
              sliverBody: CustomScrollView(
                physics: const BouncingScrollPhysics(),
                slivers: [
                  IntrinsicHeight(
                    child: Row(
                      children: [
                        /// Time spent
                        Expanded(
                          child: UsageGlanceCard(
                            position: ItemPosition.topLeft,
                            isPrimary: true,
                            icon: FluentIcons.phone_20_regular,
                            title: context
                                .locale.restriction_group_time_spent_label,
                            info: timeSpent.seconds.toTimeShort(context),
                          ),
                        ),
                        4.hBox,

                        /// Time left
                        Expanded(
                          child: UsageGlanceCard(
                            position: ItemPosition.topRight,
                            isPrimary: true,
                            icon: FluentIcons.phone_screen_time_20_regular,
                            title: context
                                .locale.restriction_group_time_left_label,
                            info: _group.timerSec > 0
                                ? timeLeft.seconds.toTimeShort(context)
                                : context.locale.app_limit_status_not_set,
                          ),
                        ),
                      ],
                    ),
                  ).sliver,

                  /// Group name
                  DefaultHero(
                    tag: HeroTags.restrictionGroupNameTileTag(_group.id),
                    child: DefaultListTile(
                      position: ItemPosition.mid,
                      leadingIcon: FluentIcons.app_title_20_regular,
                      titleText:
                          context.locale.restriction_group_name_tile_title,
                      subtitleText: _group.groupName,
                      onPressed: () => showGroupNameInputDialog(
                        context: context,
                        heroTag:
                            HeroTags.restrictionGroupNameTileTag(_group.id),
                        initialText: _group.groupName,
                      ).then(
                        (name) {
                          _group = _group.copyWith(groupName: name);
                          setState(() {});
                        },
                      ),
                    ),
                  ).sliver,

                  /// Group active periods
                  DefaultExpandableListTile(
                    position: ItemPosition.mid,
                    leadingIcon: FluentIcons.drink_coffee_20_regular,
                    titleText: context.locale.app_active_period_tile_title,
                    accent: widget.canUpdateActivePeriod
                        ? null
                        : Theme.of(context).colorScheme.error,
                    subtitleText: _group.activePeriods.isNotEmpty
                        ? context.locale.restriction_group_period_count(
                            _group.activePeriods.length,
                          )
                        : context.locale.app_limit_status_not_set,
                    content: ActivePeriodsContent(
                      periods: _group.activePeriods,
                      canModify: widget.canUpdateActivePeriod,
                      onLockedTap: () => context.showSnackAlert(
                          context.locale.invincible_mode_snack_alert),
                      onChanged: (periods) {
                        _group = _group.copyWith(activePeriods: periods);
                        setState(() {});
                      },
                    ),
                  ).sliver,

                  /// Group timer
                  DefaultHero(
                    tag: HeroTags.restrictionGroupTimerTileTag(_group.id),
                    child: DefaultListTile(
                      position: ItemPosition.mid,
                      leadingIcon: FluentIcons.timer_20_regular,
                      titleText:
                          context.locale.restriction_group_timer_tile_title,
                      accent: widget.canUpdateTimer
                          ? null
                          : Theme.of(context).colorScheme.error,
                      subtitleText: _group.timerSec > 0
                          ? _group.timerSec.seconds
                              .toTimeFull(context, replaceCommaWithAnd: true)
                          : context.locale.app_limit_status_not_set,
                      onPressed: () {
                        if (!widget.canUpdateTimer) {
                          context.showSnackAlert(
                              context.locale.invincible_mode_snack_alert);
                          return;
                        }

                        showRestrictionGroupTimerPicker(
                          context: context,
                          groupName: _group.groupName,
                          initialTime: _group.timerSec,
                          heroTag:
                              HeroTags.restrictionGroupTimerTileTag(_group.id),
                        ).then(
                          (timer) {
                            _group = _group.copyWith(timerSec: timer);
                            setState(() {});
                          },
                        );
                      },
                    ),
                  ).sliver,

                  /// Conscious opening prompt
                  DefaultListTile(
                    position: ItemPosition.mid,
                    leadingIcon: FluentIcons.brain_circuit_20_regular,
                    titleText: "Pause consciente à l’ouverture",
                    subtitleText: _group.isIntentPromptEnabled
                        ? "Une pause avant chaque ouverture, plus longue à chaque ouverture du jour"
                        : "Imposer une pause avant d’ouvrir une application",
                    switchValue: _group.isIntentPromptEnabled,
                    onPressed: () {
                      /// Turning the pause off on a saved group weakens it:
                      /// not allowed while invincible mode is locked
                      if (_group.isIntentPromptEnabled &&
                          (widget.group?.isIntentPromptEnabled ?? false) &&
                          ref
                              .read(parentalControlsProvider.notifier)
                              .isLockedNow) {
                        context.showSnackAlert(
                            context.locale.invincible_mode_snack_alert);
                        return;
                      }

                      _group = _group.copyWith(
                        isIntentPromptEnabled: !_group.isIntentPromptEnabled,
                      );
                      setState(() {});
                    },
                  ).sliver,

                  /// Grayscale while open
                  DefaultListTile(
                    position: ItemPosition.bottom,
                    leadingIcon: FluentIcons.dark_theme_20_regular,
                    titleText: "Écran en noir et blanc",
                    subtitleText: _group.isGrayscaleEnabled
                        ? "L’écran passe en niveaux de gris dans ces applications"
                        : "Couper la couleur pour réduire l’attrait visuel",
                    switchValue: _group.isGrayscaleEnabled,
                    onPressed: () {
                      /// Bringing colors back on a saved group weakens it
                      if (_group.isGrayscaleEnabled &&
                          (widget.group?.isGrayscaleEnabled ?? false) &&
                          ref
                              .read(parentalControlsProvider.notifier)
                              .isLockedNow) {
                        context.showSnackAlert(
                            context.locale.invincible_mode_snack_alert);
                        return;
                      }

                      _group = _group.copyWith(
                        isGrayscaleEnabled: !_group.isGrayscaleEnabled,
                      );
                      setState(() {});
                    },
                  ).sliver,

                  /// Distracting apps
                  36.vSliverBox,
                  SliverDistractingAppsList(
                    isInsideModalSheet: false,
                    distractingApps: _group.distractingApps,
                    hiddenApps: alreadyGroupedApps,
                    onSelectionChanged: (package, isSelected) {
                      if (!isSelected &&
                          (!widget.canUpdateTimer ||
                              !widget.canUpdateActivePeriod)) {
                        context.showSnackAlert(
                            context.locale.invincible_mode_snack_alert);
                        return;
                      }

                      _group = _group.copyWith(
                        distractingApps: isSelected
                            ? [..._group.distractingApps, package]
                            : [
                                ..._group.distractingApps
                                    .where((e) => e != package)
                              ],
                      );

                      setState(() {});
                    },
                  ),

                  const SliverTabsBottomPadding(),
                ],
              ),
            )
          ],
        ));
  }

  /// Update associated group ids for apps
  Future<void> _updateAssociatedApps(
    List<String> appPackages,
    int? groupId,
  ) async =>
      ref.read(appsRestrictionsProvider.notifier).updateAssociatedGroupId(
            appPackages: appPackages,
            groupId: groupId,
            removeIds: groupId == null,
          );

  void _createNewGroup() async {
    if (!_checkIfGroupIsValid()) return;

    /// Create new group and store it. The returned group is valid because,
    /// it point to valid id in the database
    final validDatabaseGroup =
        await ref.read(restrictionGroupsProvider.notifier).createNewGroup(
              groupName: _group.groupName,
              timerSec: _group.timerSec,
              activePeriodStart: _group.activePeriodStart,
              activePeriodEnd: _group.activePeriodEnd,
              periodDurationInMins: _group.periodDurationInMins,
              activePeriods: List.of(_group.activePeriods),
              distractingApps: List.of(_group.distractingApps),
              isIntentPromptEnabled: _group.isIntentPromptEnabled,
              isGrayscaleEnabled: _group.isGrayscaleEnabled,
            );

    await _updateAssociatedApps(
      validDatabaseGroup.distractingApps,
      validDatabaseGroup.id,
    );

    _goBack();
  }

  void _exitChecks() async {
    if (widget.group != null && widget.group != _group) {
      final confirm = await showConfirmationDialog(
        context: context,
        heroTag: HeroTags.updateRestrictionGroupTag(_group.id),
        title: context.locale.update_button,
        info: context.locale.exit_without_saving_dialog_info,
        icon: FluentIcons.save_sync_20_filled,
        positiveLabel: context.locale.update_button,
        negativeLabel: context.locale.onboarding_skip_btn_label,
      );
      if (confirm) _updateCurrentGroup(pop: false);
    }

    /// Anyway exit
    _goBack();
  }

  void _updateCurrentGroup({bool pop = true}) async {
    if (!_checkIfGroupIsValid()) return;

    await ref
        .read(restrictionGroupsProvider.notifier)
        .updateGroup(group: _group);

    await _updateAssociatedApps(
      _group.distractingApps,
      _group.id,
    );

    if (pop) _goBack();
  }

  bool _checkIfGroupIsValid() {
    if (_group.distractingApps.isEmpty) {
      context
          .showSnackAlert(context.locale.minimum_distracting_apps_snack_alert);
      return false;
    }

    if (_group.timerSec <= 0 &&
        _group.periodDurationInMins <= 0 &&
        _group.activePeriods.isEmpty &&
        !_group.isIntentPromptEnabled) {
      context.showSnackAlert(
          context.locale.restriction_group_invalid_limits_snack_alert);
      return false;
    }

    return true;
  }

  void _goBack() => (mounted) ? Navigator.of(context).pop() : {};
}
