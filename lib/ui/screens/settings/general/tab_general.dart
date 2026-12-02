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
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:mindful/config/app_constants.dart';
import 'package:mindful/config/app_themes.dart';
import 'package:mindful/core/enums/app_theme_mode.dart';
import 'package:mindful/core/enums/default_home_tab.dart';
import 'package:mindful/core/enums/item_position.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/core/extensions/ext_num.dart';
import 'package:mindful/core/extensions/ext_widget.dart';
import 'package:mindful/config/hero_tags.dart';
import 'package:mindful/core/services/method_channel_service.dart';
import 'package:mindful/providers/system/mindful_settings_provider.dart';
import 'package:mindful/ui/common/default_list_tile.dart';
import 'package:mindful/ui/dialogs/input_field_dialog.dart';
import 'package:mindful/ui/common/rounded_container.dart';
import 'package:mindful/ui/common/content_section_header.dart';
import 'package:mindful/ui/common/default_dropdown_tile.dart';
import 'package:mindful/ui/common/sliver_app_version_info.dart';
import 'package:mindful/ui/common/sliver_tabs_bottom_padding.dart';
import 'package:mindful/ui/common/styled_text.dart';
import 'package:mindful/ui/permissions/battery_permission_tile.dart';
import 'package:mindful/ui/screens/settings/general/systems_reminders_section.dart';

class TabGeneral extends ConsumerWidget {
  const TabGeneral({super.key});

  void _openAutoStartSettings(BuildContext context) async {
    final success = await MethodChannelService.instance.openAutoStartSettings();

    if (!success && context.mounted) {
      context.showSnackAlert(
        context.locale.whitelist_app_unsupported_snack_alert,
      );
    }
  }

  /// Opens the username input dialog and persists the entered name.
  ///
  /// Falls back to [AppConstants.defaultUsername] when the field is left empty.
  void _editUsername(
    BuildContext context,
    WidgetRef ref,
    String currentName,
  ) async {
    final newName = await showUsernameInputDialog(
      context: context,
      heroTag: HeroTags.editUsernameTag,
      initialText: currentName,
    );

    if (newName == null) return;
    ref.read(mindfulSettingsProvider.notifier).changeUsername(
          newName.isEmpty ? AppConstants.defaultUsername : newName,
        );
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final mindfulSettings = ref.watch(mindfulSettingsProvider);

    return CustomScrollView(
      physics: const BouncingScrollPhysics(),
      slivers: [
        /// Appearance
        ContentSectionHeader(
          title: context.locale.appearance_heading,
        ).sliver,

        /// Theme mode
        DefaultDropdownTile<AppThemeMode>(
          position: ItemPosition.top,
          value: mindfulSettings.themeMode,
          dialogIcon: FluentIcons.dark_theme_20_filled,
          titleText: context.locale.theme_mode_tile_title,
          onSelected:
              ref.read(mindfulSettingsProvider.notifier).changeThemeMode,
          items: [
            DefaultDropdownItem(
              label: context.locale.theme_mode_system_label,
              value: AppThemeMode.system,
            ),
            DefaultDropdownItem(
              label: context.locale.theme_mode_light_label,
              value: AppThemeMode.light,
            ),
            DefaultDropdownItem(
              label: context.locale.theme_mode_dark_label,
              value: AppThemeMode.dark,
            ),
          ],
        ).sliver,

        /// Material Color
        DefaultDropdownTile<String>(
          position: ItemPosition.mid,
          titleText: context.locale.material_color_tile_title,
          dialogIcon: FluentIcons.color_20_filled,
          value: mindfulSettings.accentColor,
          onSelected: ref.read(mindfulSettingsProvider.notifier).changeColor,
          trailingBuilder: (item) => RoundedContainer(
            height: 18,
            width: 18,
            circularRadius: 18,
            color: AppTheme.materialColors[item],
          ),
          items: AppTheme.materialColors.entries
              .map((e) => DefaultDropdownItem(
                    // using key for both label and value as we are storing color name in database
                    label: e.key,
                    value: e.key,
                  ))
              .toList(),
        ).sliver,

        /// Amoled dark
        DefaultListTile(
          position: ItemPosition.mid,
          switchValue: mindfulSettings.useAmoledDark,
          titleText: context.locale.amoled_dark_tile_title,
          subtitleText: context.locale.amoled_dark_tile_subtitle,
          onPressed:
              ref.read(mindfulSettingsProvider.notifier).switchAmoledDark,
        ).sliver,

        /// Amoled dark
        DefaultListTile(
          position: ItemPosition.bottom,
          switchValue: mindfulSettings.useDynamicColors,
          titleText: context.locale.dynamic_colors_tile_title,
          subtitleText: context.locale.dynamic_colors_tile_subtitle,
          onPressed:
              ref.read(mindfulSettingsProvider.notifier).switchDynamicColor,
        ).sliver,

        /// Default settings
        12.vSliverBox,
        ContentSectionHeader(title: context.locale.defaults_heading).sliver,

        /// Username
        DefaultListTile(
          position: ItemPosition.top,
          titleText: context.locale.username_dialog_title,
          subtitleText: mindfulSettings.username,
          trailing: const Icon(FluentIcons.chevron_right_20_regular),
          onPressed: () =>
              _editUsername(context, ref, mindfulSettings.username),
        ).sliver,

        /// Default home tab
        DefaultDropdownTile<DefaultHomeTab>(
          position: ItemPosition.mid,
          titleText: context.locale.default_home_tab_tile_title,
          dialogIcon: FluentIcons.color_20_filled,
          value: mindfulSettings.defaultHomeTab,
          onSelected: ref.read(mindfulSettingsProvider.notifier).changeHomeTab,
          items: [
            DefaultDropdownItem(
              label: context.locale.dashboard_tab_title,
              value: DefaultHomeTab.dashboard,
            ),
            DefaultDropdownItem(
              label: 'Systèmes',
              value: DefaultHomeTab.systems,
            ),
            DefaultDropdownItem(
              label: context.locale.statistics_tab_title,
              value: DefaultHomeTab.statistics,
            ),
            DefaultDropdownItem(
              label: context.locale.notifications_tab_title,
              value: DefaultHomeTab.notifications,
            ),
          ],
        ).sliver,

        /// Usage history in weeks
        DefaultDropdownTile<int>(
          position: ItemPosition.bottom,
          titleText: context.locale.usage_history_tile_title,
          dialogIcon: FluentIcons.history_20_filled,
          value: mindfulSettings.usageHistoryWeeks,
          onSelected: ref
              .read(mindfulSettingsProvider.notifier)
              .changeUsageHistoryWeeks,
          items: [
            // 15 days = 2 weeks
            DefaultDropdownItem(
              label: context.locale.usage_history_15_days,
              value: 2,
            ),

            // 1 month = 4 weeks
            DefaultDropdownItem(
              label: context.locale.usage_history_1_month,
              value: 4,
            ),

            // 3 months = 13 weeks
            DefaultDropdownItem(
              label: context.locale.usage_history_3_month,
              value: 13,
            ),

            // 6 months = 26 weeks
            DefaultDropdownItem(
              label: context.locale.usage_history_6_month,
              value: 26,
            ),

            // 1 year = 52 weeks
            DefaultDropdownItem(
              label: context.locale.usage_history_1_year,
              value: 52,
            ),
          ],
        ).sliver,

        /// Notifications (Systems reminders)
        12.vSliverBox,
        const ContentSectionHeader(title: 'Notifications').sliver,
        const SystemsRemindersSection().sliver,

        /// Service
        ContentSectionHeader(title: context.locale.service_heading).sliver,

        /// Battery permission
        StyledText(context.locale.service_stopping_warning).sliver,
        6.vSliverBox,
        const SliverBatteryPermissionSwitchTile(),
        DefaultListTile(
          position: ItemPosition.bottom,
          leadingIcon: FluentIcons.leaf_three_20_regular,
          titleText: context.locale.whitelist_app_tile_title,
          subtitleText: context.locale.whitelist_app_tile_subtitle,
          trailing: const Icon(FluentIcons.chevron_right_20_regular),
          onPressed: () => _openAutoStartSettings(context),
        ).sliver,

        /// About (logo, tagline and versions)
        32.vSliverBox,
        const _AboutFooter().sliver,
        8.vSliverBox,
        const SliverAppVersionInfo(),

        const SliverTabsBottomPadding(),
      ],
    );
  }
}

class _AboutFooter extends StatelessWidget {
  const _AboutFooter();

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        RoundedContainer(
          circularRadius: 48,
          color: Theme.of(context).colorScheme.secondaryContainer,
          padding: const EdgeInsets.all(12),
          child: const Icon(FluentIcons.target_arrow_20_regular, size: 32),
        ),
        8.vBox,
        const StyledText("Mindful", fontSize: 20, fontWeight: FontWeight.bold),
        StyledText(context.locale.mindful_tagline, isSubtitle: true),
      ],
    );
  }
}
