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
import 'package:mindful/config/navigation/app_routes.dart';
import 'package:mindful/models/productivity_item.dart';
import 'package:mindful/models/shared_capture.dart';
import 'package:mindful/providers/productivity/productivity_items_provider.dart';
import 'package:mindful/ui/screens/productivity/note_editor_screen.dart';

/// Landing screen for text shared to Mindful from another app: turns it into
/// a task or a note in one tap, so no separate notes/todo app is needed.
class CaptureScreen extends ConsumerStatefulWidget {
  const CaptureScreen({
    super.key,
    required this.text,
    this.subject,
  });

  final String text;
  final String? subject;

  @override
  ConsumerState<CaptureScreen> createState() => _CaptureScreenState();
}

class _CaptureScreenState extends ConsumerState<CaptureScreen> {
  late final SharedCapture _capture =
      SharedCapture.fromText(widget.text, subject: widget.subject);
  bool _isSaving = false;

  Future<void> _save(ProductivityItemType type) async {
    if (_isSaving) return;
    setState(() => _isSaving = true);

    final notifier = ref.read(productivityItemsProvider(type).notifier);
    final id = await notifier.save(
      ProductivityItemDraft(title: _capture.title, details: _capture.details),
    );
    if (!mounted) return;

    if (type == ProductivityItemType.task) {
      Navigator.of(context).pushReplacementNamed(AppRoutes.tasksPath);
      return;
    }

    final note = ref
        .read(productivityItemsProvider(type))
        .valueOrNull
        ?.where((item) => item.id == id)
        .firstOrNull;
    Navigator.of(context).pushReplacement(
      MaterialPageRoute(builder: (_) => NoteEditorScreen(note: note)),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Scaffold(
      appBar: AppBar(title: const Text('Enregistrer dans Mindful')),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              if (_capture.isEmpty)
                const Text('Rien à enregistrer : le partage était vide.')
              else
                Expanded(
                  child: SingleChildScrollView(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          _capture.title,
                          style: theme.textTheme.titleMedium
                              ?.copyWith(fontWeight: FontWeight.w700),
                        ),
                        if (_capture.details.isNotEmpty) ...[
                          const SizedBox(height: 8),
                          Text(
                            _capture.details,
                            style: theme.textTheme.bodyMedium?.copyWith(
                              color: theme.colorScheme.onSurfaceVariant,
                            ),
                          ),
                        ],
                      ],
                    ),
                  ),
                ),
              const SizedBox(height: 16),
              FilledButton.icon(
                onPressed: _capture.isEmpty || _isSaving
                    ? null
                    : () => _save(ProductivityItemType.task),
                icon: const Icon(FluentIcons.task_list_add_20_regular),
                label: const Text('Ajouter en tâche'),
              ),
              const SizedBox(height: 8),
              FilledButton.tonalIcon(
                onPressed: _capture.isEmpty || _isSaving
                    ? null
                    : () => _save(ProductivityItemType.note),
                icon: const Icon(FluentIcons.note_add_20_regular),
                label: const Text('Créer une note'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
