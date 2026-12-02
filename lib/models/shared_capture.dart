/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

/// Text shared to Mindful from another app (Android "Share" menu), split into
/// a task / note title and its details.
class SharedCapture {
  const SharedCapture({required this.title, required this.details});

  static const maxTitleLength = 120;

  final String title;
  final String details;

  bool get isEmpty => title.isEmpty && details.isEmpty;

  /// The [subject] (when the sharing app sends one) is the title and the
  /// whole text the details. Otherwise the first non-empty line is the title
  /// and the remaining lines the details. A title too long to read is
  /// shortened, with the full line kept in the details.
  factory SharedCapture.fromText(String text, {String? subject}) {
    final trimmedSubject = subject?.trim() ?? '';
    final trimmedText = text.trim();

    if (trimmedSubject.isNotEmpty) {
      return SharedCapture(
        title: _shorten(trimmedSubject),
        details: trimmedText,
      );
    }

    final lines = trimmedText.split('\n');
    final firstIndex = lines.indexWhere((line) => line.trim().isNotEmpty);
    if (firstIndex < 0) return const SharedCapture(title: '', details: '');

    final firstLine = lines[firstIndex].trim();
    final rest = lines.skip(firstIndex + 1).join('\n').trim();
    if (firstLine.length > maxTitleLength) {
      return SharedCapture(title: _shorten(firstLine), details: trimmedText);
    }
    return SharedCapture(title: firstLine, details: rest);
  }

  static String _shorten(String value) => value.length <= maxTitleLength
      ? value
      : '${value.substring(0, maxTitleLength - 1)}…';
}
