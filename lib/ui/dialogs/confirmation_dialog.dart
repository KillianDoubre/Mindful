/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

import 'dart:async';

import 'package:flutter/material.dart';
import 'package:mindful/core/extensions/ext_build_context.dart';
import 'package:mindful/ui/transitions/default_hero.dart';
import 'package:mindful/ui/transitions/hero_page_route.dart';
import 'package:mindful/ui/common/styled_text.dart';

/// Animates the hero widget to a alert dialog for the confirmation with the provided configurations
///
/// Returns a boolean indicating the user's intention TRUE if confirm otherwise FALSE
///
/// With [positiveDelay] the positive button stays disabled, showing a
/// countdown, until that delay has elapsed (a cooling-off barrier).
Future<bool> showConfirmationDialog({
  required BuildContext context,
  required Object heroTag,
  required String title,
  required String info,
  required IconData icon,
  required String positiveLabel,
  bool isBarrierDismissible = true,
  String? negativeLabel,
  Duration positiveDelay = Duration.zero,
}) async {
  return await Navigator.of(context).push<bool>(
        HeroPageRoute(
          isBarrierDismissible: isBarrierDismissible,
          builder: (context) => _ConfirmationDialog(
            heroTag: heroTag,
            title: title,
            info: info,
            icon: icon,
            positiveLabel: positiveLabel,
            negativeLabel: negativeLabel ?? context.locale.dialog_button_cancel,
            positiveDelay: positiveDelay,
          ),
        ),
      ) ??
      false;
}

class _ConfirmationDialog extends StatefulWidget {
  const _ConfirmationDialog({
    required this.heroTag,
    required this.title,
    required this.info,
    required this.icon,
    required this.positiveLabel,
    required this.negativeLabel,
    required this.positiveDelay,
  });

  final Object heroTag;
  final String title;
  final String info;
  final IconData icon;
  final String positiveLabel;
  final String negativeLabel;
  final Duration positiveDelay;

  @override
  State<_ConfirmationDialog> createState() => _ConfirmationDialogState();
}

class _ConfirmationDialogState extends State<_ConfirmationDialog> {
  late int _secondsLeft = widget.positiveDelay.inSeconds;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    if (_secondsLeft > 0) {
      _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
        if (!mounted) return;
        setState(() => _secondsLeft--);
        if (_secondsLeft <= 0) timer.cancel();
      });
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final heroTag = widget.heroTag;
    final title = widget.title;
    final info = widget.info;
    final icon = widget.icon;
    final negativeLabel = widget.negativeLabel;
    final isWaiting = _secondsLeft > 0;
    final positiveLabel = isWaiting
        ? "${widget.positiveLabel} ($_secondsLeft)"
        : widget.positiveLabel;

    return SafeArea(
      child: Container(
        margin: const EdgeInsets.all(48),
        alignment: Alignment.center,
        child: SingleChildScrollView(
          child: DefaultHero(
            tag: heroTag,
            child: AlertDialog(
              scrollable: true,
              icon: Icon(icon, size: 28),
              title: StyledText(
                title,
                fontSize: 19,
                fontWeight: FontWeight.w700,
                letterSpacing: -0.3,
              ),
              insetPadding: EdgeInsets.zero,
              content: Container(
                width: MediaQuery.of(context).size.width,
                constraints: BoxConstraints(
                  maxHeight: MediaQuery.of(context).size.height * 0.6,
                ),
                child: SingleChildScrollView(
                  child: StyledText(
                    info,
                    fontSize: 13,
                    height: 1.35,
                    overflow: TextOverflow.clip,
                  ),
                ),
              ),
              actions: [
                FittedBox(
                  child: TextButton(
                    onPressed: () => Navigator.maybePop(context, false),
                    child: Text(
                      negativeLabel,
                      overflow: TextOverflow.clip,
                    ),
                  ),
                ),
                FittedBox(
                  child: FilledButton.tonal(
                    onPressed: isWaiting
                        ? null
                        : () => Navigator.maybePop(context, true),
                    child: Text(
                      positiveLabel,
                      overflow: TextOverflow.clip,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
