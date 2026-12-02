import 'package:flutter_test/flutter_test.dart';
import 'package:mindful/models/shared_capture.dart';

void main() {
  test('first non-empty line becomes the title, the rest the details', () {
    final capture =
        SharedCapture.fromText('\n  Acheter du pain \nlarge\nbien cuit');
    expect(capture.title, 'Acheter du pain');
    expect(capture.details, 'large\nbien cuit');
  });

  test('a single line has no details', () {
    final capture = SharedCapture.fromText('https://example.com/article');
    expect(capture.title, 'https://example.com/article');
    expect(capture.details, '');
  });

  test('the subject wins as title and the whole text goes to details', () {
    final capture = SharedCapture.fromText(
      'https://example.com/a',
      subject: 'Un article à lire',
    );
    expect(capture.title, 'Un article à lire');
    expect(capture.details, 'https://example.com/a');
  });

  test('a very long first line is shortened for the title only', () {
    final long = 'a' * 300;
    final capture = SharedCapture.fromText(long);
    expect(capture.title.length, SharedCapture.maxTitleLength);
    expect(capture.title.endsWith('…'), isTrue);
    expect(capture.details, long);
  });

  test('empty text gives an empty capture', () {
    expect(SharedCapture.fromText('   ').isEmpty, isTrue);
  });
}
