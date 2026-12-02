import 'package:flutter_test/flutter_test.dart';
import 'package:mindful/models/impulse_day.dart';

void main() {
  group('ImpulseDay.parseAll', () {
    test('parses the native rows', () {
      final days = ImpulseDay.parseAll('2026-11-30|4|3|1;2026-12-01|2|0|2');

      expect(days, hasLength(2));
      expect(days.first.date, '2026-11-30');
      expect(days.first.opens, 4);
      expect(days.first.resisted, 3);
      expect(days.first.continued, 1);
      expect(days.last.continued, 2);
    });

    test('skips malformed rows and empty input', () {
      expect(ImpulseDay.parseAll(''), isEmpty);
      expect(ImpulseDay.parseAll('x|1;|1|2|3;2026-12-01|a|1|1'), isEmpty);
    });
  });

  test('totalBetween sums only the days inside the range', () {
    final days = ImpulseDay.parseAll(
      '2026-11-22|1|5|5;2026-11-23|2|2|1;2026-11-29|3|4|0;2026-11-30|9|9|9',
    );

    final total = ImpulseDay.totalBetween(
      days,
      DateTime(2026, 11, 23),
      DateTime(2026, 11, 30),
    );

    expect(total.resisted, 6);
    expect(total.continued, 1);
  });
}
