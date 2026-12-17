import 'package:gap/gap.dart';
import 'package:go_router/go_router.dart';
import 'package:hiddify/core/app_info/app_info_provider.dart';
import 'package:hiddify/core/localization/translations.dart';
import 'package:hiddify/core/router/bottom_sheets/bottom_sheets_notifier.dart';
import 'package:hiddify/features/connection/model/connection_status.dart';
import 'package:hiddify/features/connection/notifier/connection_notifier.dart';
import 'package:hiddify/features/home/widget/connection_button.dart';
import 'package:hiddify/features/home/widget/local_proxy_hint.dart';
import 'package:hiddify/features/profile/notifier/active_profile_notifier.dart';
import 'package:hiddify/features/profile/widget/profile_tile.dart';
import 'package:hiddify/features/proxy/active/active_proxy_card.dart';
import 'package:hiddify/features/proxy/active/active_proxy_delay_indicator.dart';
import 'package:hiddify/features/stats/widget/side_bar_stats_overview.dart';
import 'package:hooks_riverpod/hooks_riverpod.dart';
import 'package:material_ui/material_ui.dart';

/// Frostline's connection dashboard: a clean status, a one-tap tunnel control, then the active
/// server and live diagnostics. The control still follows the core's connection stream.
class HomePage extends HookConsumerWidget {
  const HomePage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);
    final t = ref.watch(translationsProvider).requireValue;
    final activeProfile = ref.watch(activeProfileProvider);
    final connection = ref.watch(connectionNotifierProvider);
    final hasProfiles = ref.watch(hasAnyProfileProvider).value ?? false;
    final serviceRunning = ref.watch(serviceRunningProvider);

    final current = connection.asData?.value;
    final failed = connection.hasError || (current is Disconnected && current.connectionFailure != null);
    final connected = current?.isRunning ?? false;
    final statusColor = failed
        ? theme.colorScheme.error
        : connected
        ? theme.colorScheme.primary
        : theme.colorScheme.secondary;
    final statusLabel = current?.present(t) ?? (failed ? t.connection.failed : t.connection.tapToConnect);

    return Scaffold(
      appBar: AppBar(
        title: const HomeTitle(),
        actions: [
          if (serviceRunning)
            IconButton(
              tooltip: t.pages.connections.title,
              icon: const Icon(Icons.swap_vert_rounded),
              onPressed: () => context.goNamed('connections'),
            ),
          IconButton(
            tooltip: t.pages.leakTest.title,
            icon: const Icon(Icons.water_drop_outlined),
            onPressed: () => context.goNamed('leakTest'),
          ),
          Semantics(
            key: const ValueKey("profile_add_button"),
            label: t.pages.profiles.add,
            child: IconButton(
              tooltip: t.pages.profiles.add,
              icon: const Icon(Icons.add_rounded),
              onPressed: () => ref.read(bottomSheetsNotifierProvider.notifier).showAddProfile(),
            ),
          ),
          const Gap(8),
        ],
      ),
      body: Stack(
        fit: StackFit.expand,
        children: [
          const _FrostlineBackdrop(),
          SafeArea(
            top: false,
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 560),
                child: ScrollConfiguration(
                  behavior: ScrollConfiguration.of(context).copyWith(overscroll: false),
                  child: ListView(
                    physics: const ClampingScrollPhysics(),
                    padding: const EdgeInsets.fromLTRB(18, 12, 18, 96),
                    children: [
                      _StatusBanner(label: statusLabel, color: statusColor, connected: connected),
                      const Gap(16),
                      Container(
                        decoration: BoxDecoration(
                          color: theme.colorScheme.surfaceContainerLow.withValues(alpha: .82),
                          borderRadius: BorderRadius.circular(32),
                          border: Border.all(color: theme.colorScheme.primary.withValues(alpha: .24)),
                          boxShadow: [
                            BoxShadow(
                              color: theme.colorScheme.primary.withValues(alpha: .10),
                              blurRadius: 36,
                              spreadRadius: 1,
                            ),
                          ],
                        ),
                        padding: const EdgeInsets.fromLTRB(12, 16, 12, 14),
                        child: const Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [ConnectionButton(), Gap(6), ActiveProxyDelayIndicator()],
                        ),
                      ),
                      const Gap(14),
                      switch (activeProfile) {
                        AsyncData(value: final profile?) => ProfileTile(
                          profile: profile,
                          isMain: true,
                          margin: EdgeInsets.zero,
                        ),
                        AsyncData(value: null) => _AddProfileCard(
                          label: t.pages.profiles.add,
                          onTap: () => ref.read(bottomSheetsNotifierProvider.notifier).showAddProfile(),
                        ),
                        _ => const SizedBox.shrink(),
                      },
                      const Gap(12),
                      const ActiveProxyFooter(),
                      Card(
                        clipBehavior: Clip.antiAlias,
                        child: const SideBarStatsOverview(),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
          if (hasProfiles)
            Positioned(
              right: 12,
              left: 12,
              bottom: 4,
              child: SafeArea(
                top: false,
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    const Flexible(child: LocalProxyHint()),
                    _QuickSettingsButton(
                      label: t.pages.home.quickSettings,
                      onTap: () => ref.read(bottomSheetsNotifierProvider.notifier).showQuickSettings(),
                    ),
                  ],
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _FrostlineBackdrop extends StatelessWidget {
  const _FrostlineBackdrop();

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Stack(
      fit: StackFit.expand,
      children: [
        DecoratedBox(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [colors.surface, Color.lerp(colors.surface, colors.primary, .075)!, colors.surface],
            ),
          ),
        ),
        Positioned(
          top: -150,
          right: -120,
          child: _ColorHalo(color: colors.primary),
        ),
        Positioned(
          bottom: -180,
          left: -150,
          child: _ColorHalo(color: colors.error),
        ),
      ],
    );
  }
}

class _ColorHalo extends StatelessWidget {
  const _ColorHalo({required this.color});

  final Color color;

  @override
  Widget build(BuildContext context) => IgnorePointer(
    child: SizedBox.square(
      dimension: 360,
      child: DecoratedBox(
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          gradient: RadialGradient(
            colors: [color.withValues(alpha: .18), color.withValues(alpha: .045), color.withValues(alpha: 0)],
            stops: const [0, .48, 1],
          ),
        ),
      ),
    ),
  );
}

class _StatusBanner extends StatelessWidget {
  const _StatusBanner({required this.label, required this.color, required this.connected});

  final String label;
  final Color color;
  final bool connected;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      decoration: BoxDecoration(
        color: theme.colorScheme.surfaceContainerLow.withValues(alpha: .76),
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: color.withValues(alpha: .32)),
      ),
      child: Row(
        children: [
          Container(
            width: 42,
            height: 42,
            decoration: BoxDecoration(color: color.withValues(alpha: .13), borderRadius: BorderRadius.circular(15)),
            child: Icon(connected ? Icons.shield_rounded : Icons.shield_outlined, color: color),
          ),
          const Gap(12),
          Expanded(
            child: Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: theme.textTheme.titleMedium),
          ),
          const Gap(8),
          Container(
            width: 8,
            height: 8,
            decoration: BoxDecoration(
              color: color,
              shape: BoxShape.circle,
              boxShadow: [BoxShadow(color: color.withValues(alpha: .75), blurRadius: 9)],
            ),
          ),
        ],
      ),
    );
  }
}

class _AddProfileCard extends StatelessWidget {
  const _AddProfileCard({required this.label, required this.onTap});

  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Card(
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 18),
          child: Row(
            children: [
              Icon(Icons.add_link_rounded, color: colors.primary),
              const Gap(12),
              Expanded(child: Text(label, style: Theme.of(context).textTheme.titleMedium)),
              Icon(Icons.arrow_forward_ios_rounded, size: 16, color: colors.onSurfaceVariant),
            ],
          ),
        ),
      ),
    );
  }
}

class _QuickSettingsButton extends StatelessWidget {
  const _QuickSettingsButton({required this.label, required this.onTap});

  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Material(
      color: colors.surfaceContainerHigh,
      borderRadius: const BorderRadius.vertical(top: Radius.circular(18)),
      child: InkWell(
        onTap: onTap,
        borderRadius: const BorderRadius.vertical(top: Radius.circular(18)),
        child: Padding(
          padding: const EdgeInsetsDirectional.fromSTEB(16, 10, 13, 9),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(Icons.tune_rounded, size: 17, color: colors.primary),
              const Gap(8),
              Text(label, style: Theme.of(context).textTheme.labelLarge),
              const Gap(4),
              const Icon(Icons.keyboard_arrow_up_rounded, size: 18),
            ],
          ),
        ),
      ),
    );
  }
}

/// The dragon mark and product name shown in the app bar.
class HomeTitle extends ConsumerWidget {
  const HomeTitle({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final t = ref.watch(translationsProvider).requireValue;
    final colors = Theme.of(context).colorScheme;
    return Row(
      children: [
        ClipRRect(
          borderRadius: BorderRadius.circular(10),
          child: Image.asset('assets/images/frostline-logo.png', width: 32, height: 32),
        ),
        const Gap(10),
        Text.rich(
          TextSpan(
            children: [
              TextSpan(
                text: t.common.appTitle,
                style: Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight: FontWeight.w800, letterSpacing: .2),
              ),
              const TextSpan(text: "  "),
              WidgetSpan(child: AppVersionLabel(color: colors.primary), alignment: PlaceholderAlignment.middle),
            ],
          ),
        ),
      ],
    );
  }
}

class AppVersionLabel extends HookConsumerWidget {
  const AppVersionLabel({super.key, required this.color});

  final Color color;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final t = ref.watch(translationsProvider).requireValue;
    final version = ref.watch(appInfoProvider).requireValue.presentVersion;
    if (version.isEmpty) return const SizedBox.shrink();

    return Semantics(
      label: t.common.version,
      button: false,
      child: Container(
        decoration: BoxDecoration(color: color.withValues(alpha: .14), borderRadius: BorderRadius.circular(8)),
        padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 3),
        child: Text(
          version,
          textDirection: TextDirection.ltr,
          style: Theme.of(context).textTheme.labelSmall?.copyWith(color: color, fontWeight: FontWeight.w700),
        ),
      ),
    );
  }
}
