import 'package:material_ui/material_ui.dart';

enum AppAccent {
  ice,
  red;

  Color get seedColor => switch (this) {
    ice => const Color(0xFF36BCE8),
    red => const Color(0xFFE84B61),
  };
}
