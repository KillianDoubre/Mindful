/*
 *
 *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *
 *  * This source code is licensed under the GPL-2.0 license license found in the
 *  * LICENSE file in the root directory of this source tree.
 *
 */

/// One day of mindful-pause counters, recorded natively by the opening
/// overlay (`ImpulseStats.kt`): how many times the pause was shown, how many
/// impulses were resisted (Cancel or a suggestion) and how many continued.
class ImpulseDay {
  const ImpulseDay({
    required this.date,
    this.opens = 0,
    this.resisted = 0,
    this.continued = 0,
  });

  /// Local day, `yyyy-MM-dd`.
  final String date;
  final int opens;
  final int resisted;
  final int continued;

  /// Parses the native `date|opens|resisted|continued;...` rows, skipping
  /// anything malformed.
  static List<ImpulseDay> parseAll(String raw) {
    final days = <ImpulseDay>[];
    for (final row in raw.split(';')) {
      final parts = row.split('|');
      if (parts.length != 4 || parts[0].isEmpty) continue;
      final opens = int.tryParse(parts[1]);
      final resisted = int.tryParse(parts[2]);
      final continued = int.tryParse(parts[3]);
      if (opens == null || resisted == null || continued == null) continue;
      days.add(ImpulseDay(
        date: parts[0],
        opens: opens,
        resisted: resisted,
        continued: continued,
      ));
    }
    return days;
  }

  /// Sums the days whose date falls in `[start, end)` (both local midnights).
  static ({int resisted, int continued}) totalBetween(
    List<ImpulseDay> days,
    DateTime start,
    DateTime end,
  ) {
    var resisted = 0;
    var continued = 0;
    for (final day in days) {
      final date = DateTime.tryParse(day.date);
      if (date == null || date.isBefore(start) || !date.isBefore(end)) {
        continue;
      }
      resisted += day.resisted;
      continued += day.continued;
    }
    return (resisted: resisted, continued: continued);
  }
}
