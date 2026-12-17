import 'package:cupertino_ui/cupertino_ui.dart';
import 'package:hiddify/core/theme/app_accent.dart';
import 'package:hiddify/core/theme/app_theme_mode.dart';
import 'package:hiddify/core/theme/theme_extensions.dart';
import 'package:hiddify/gen/fonts.gen.dart';
import 'package:material_ui/material_ui.dart';

/// Frostline's icy glass palette. The active accent changes its role, while the other brand color
/// stays present for connection and warning states.
class AppTheme {
  AppTheme(this.mode, this.fontFamily, [this.accent = AppAccent.ice]);

  final AppThemeMode mode;
  final String? fontFamily;
  final AppAccent accent;

  static const _ice = Color(0xFF3BCDF4);
  static const _red = Color(0xFFFF536D);

  /// Fonts tried, before the system's, for what a style's own font has no glyph for: the app's
  /// font, so Persian in a text with another font (monospace) is still Shabnam, then the flag font.
  static const fontFamilyFallback = [FontFamily.hiddify, FontFamily.emoji];

  ColorScheme _scheme(Brightness brightness) {
    final dark = brightness == Brightness.dark;
    final primary = accent.seedColor;
    final secondary = accent == AppAccent.ice ? _red : _ice;
    final base = ColorScheme.fromSeed(seedColor: primary, brightness: brightness);
    final surface = dark ? (mode.trueBlack ? Colors.black : const Color(0xFF07111D)) : const Color(0xFFF4FAFD);
    return base.copyWith(
      primary: primary,
      onPrimary: const Color(0xFF04131D),
      secondary: secondary,
      onSecondary: const Color(0xFF06131D),
      tertiary: accent == AppAccent.ice ? _ice : _red,
      error: _red,
      onError: Colors.white,
      surface: surface,
      onSurface: dark ? const Color(0xFFE9F7FC) : const Color(0xFF102536),
      onSurfaceVariant: dark ? const Color(0xFFA8C1D0) : const Color(0xFF526B7B),
      surfaceContainerLowest: dark ? (mode.trueBlack ? Colors.black : const Color(0xFF050C14)) : Colors.white,
      surfaceContainerLow: dark ? const Color(0xFF0A1926) : const Color(0xFFEDF5F9),
      surfaceContainer: dark ? const Color(0xFF102131) : const Color(0xFFE7F0F5),
      surfaceContainerHigh: dark ? const Color(0xFF152B3D) : const Color(0xFFDDEAF1),
      surfaceContainerHighest: dark ? const Color(0xFF1B3548) : const Color(0xFFD3E3EC),
      outline: dark ? const Color(0xFF557184) : const Color(0xFF91A9B7),
      outlineVariant: dark ? const Color(0xFF263D50) : const Color(0xFFC5D6E0),
    );
  }

  ThemeData _theme(Brightness brightness) {
    final scheme = _scheme(brightness);
    final border = OutlineInputBorder(
      borderRadius: BorderRadius.circular(16),
      borderSide: BorderSide(color: scheme.outlineVariant),
    );
    return ThemeData(
      useMaterial3: true,
      brightness: brightness,
      colorScheme: scheme,
      scaffoldBackgroundColor: scheme.surface,
      fontFamily: fontFamily,
      fontFamilyFallback: fontFamilyFallback,
      appBarTheme: AppBarTheme(
        backgroundColor: Colors.transparent,
        foregroundColor: scheme.onSurface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
      ),
      cardTheme: CardThemeData(
        color: scheme.surfaceContainer,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(22),
          side: BorderSide(color: scheme.outlineVariant.withValues(alpha: .7)),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: scheme.surfaceContainerLow,
        border: border,
        enabledBorder: border,
        focusedBorder: border.copyWith(borderSide: BorderSide(color: scheme.primary, width: 1.5)),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: scheme.primary,
          foregroundColor: scheme.onPrimary,
          minimumSize: const Size(0, 48),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size(0, 46),
          side: BorderSide(color: scheme.outlineVariant),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        ),
      ),
      extensions: <ThemeExtension<dynamic>>{
        ConnectionButtonTheme(
          idleColor: _red,
          connectedColor: _ice,
        ),
      },
      snackBarTheme: SnackBarThemeData(
        backgroundColor: scheme.surfaceContainerHighest,
        contentTextStyle: TextStyle(color: scheme.onSurface),
        behavior: SnackBarBehavior.floating,
      ),
      splashFactory: InkSparkle.splashFactory,
    );
  }

  ThemeData lightTheme([ColorScheme? _]) => _theme(Brightness.light);

  ThemeData darkTheme([ColorScheme? _]) => _theme(Brightness.dark);

  CupertinoThemeData cupertinoThemeData(bool sysDark, ColorScheme? lightColorScheme, ColorScheme? darkColorScheme) {
    final isDark = switch (mode) {
      AppThemeMode.system => sysDark,
      AppThemeMode.light => false,
      AppThemeMode.dark => true,
      AppThemeMode.black => true,
    };
    final def = CupertinoThemeData(brightness: isDark ? Brightness.dark : Brightness.light);
    TextStyle withFonts(TextStyle style) => style.copyWith(fontFamily: fontFamily, fontFamilyFallback: fontFamilyFallback);
    final defaultMaterialTheme = isDark ? darkTheme(darkColorScheme) : lightTheme(lightColorScheme);
    return MaterialBasedCupertinoThemeData(
      materialTheme: defaultMaterialTheme.copyWith(
        cupertinoOverrideTheme: def.copyWith(
          textTheme: CupertinoTextThemeData(
            textStyle: withFonts(def.textTheme.textStyle),
            actionTextStyle: withFonts(def.textTheme.actionTextStyle),
            navActionTextStyle: withFonts(def.textTheme.navActionTextStyle),
            navTitleTextStyle: withFonts(def.textTheme.navTitleTextStyle),
            navLargeTitleTextStyle: withFonts(def.textTheme.navLargeTitleTextStyle),
            pickerTextStyle: withFonts(def.textTheme.pickerTextStyle),
            dateTimePickerTextStyle: withFonts(def.textTheme.dateTimePickerTextStyle),
            tabLabelTextStyle: withFonts(def.textTheme.tabLabelTextStyle),
          ),
          barBackgroundColor: def.barBackgroundColor,
          scaffoldBackgroundColor: def.scaffoldBackgroundColor,
        ),
      ),
    );
  }
}
