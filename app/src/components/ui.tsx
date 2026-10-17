// Shared UI primitives. Styles follow docs/brand.md: 16px cards, pill buttons, one orange CTA per screen,
// navy label on orange, sentence case.
import type { ReactNode } from 'react';
import { Pressable, StyleSheet, Text, View, type StyleProp, type TextStyle, type ViewStyle } from 'react-native';

import { useTheme } from '@/theme/ThemeProvider';
import { fonts, radius, spacing, tabularNums } from '@/theme/tokens';

export function Card({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  const { colors } = useTheme();
  return (
    <View
      style={[
        styles.card,
        { backgroundColor: colors.card, borderColor: colors.cardBorder },
        style,
      ]}
    >
      {children}
    </View>
  );
}

type TextVariant = 'title' | 'heading' | 'body' | 'bodyMedium' | 'caption' | 'money';

export function AppText({
  children,
  variant = 'body',
  secondary,
  style,
}: {
  children: ReactNode;
  variant?: TextVariant;
  secondary?: boolean;
  style?: StyleProp<TextStyle>;
}) {
  const { colors } = useTheme();
  const base: Record<TextVariant, TextStyle> = {
    title: { fontFamily: fonts.heading, fontSize: 24 },
    heading: { fontFamily: fonts.heading, fontSize: 16 },
    body: { fontFamily: fonts.body, fontSize: 14 },
    bodyMedium: { fontFamily: fonts.bodyMedium, fontSize: 14 },
    caption: { fontFamily: fonts.body, fontSize: 12 },
    money: { fontFamily: fonts.heading, fontSize: 24, ...tabularNums },
  };
  return (
    <Text style={[base[variant], { color: secondary ? colors.textSecondary : colors.text }, style]}>
      {children}
    </Text>
  );
}

export function Pill({ label, bg, color }: { label: string; bg: string; color: string }) {
  return (
    <View style={[styles.pill, { backgroundColor: bg }]}>
      <Text style={{ fontFamily: fonts.bodyMedium, fontSize: 12, color }}>{label}</Text>
    </View>
  );
}

// The one orange action per screen. Label is navy in both themes.
export function CtaButton({ label, onPress }: { label: string; onPress?: () => void }) {
  const { colors } = useTheme();
  return (
    <Pressable
      accessibilityRole="button"
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        { backgroundColor: colors.cta, opacity: pressed ? 0.85 : 1 },
      ]}
    >
      <Text style={{ fontFamily: fonts.bodyMedium, fontSize: 15, color: colors.onCta }}>{label}</Text>
    </Pressable>
  );
}

export function OutlineButton({ label, onPress }: { label: string; onPress?: () => void }) {
  const { colors } = useTheme();
  return (
    <Pressable
      accessibilityRole="button"
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        { borderColor: colors.primary, borderWidth: 1, opacity: pressed ? 0.85 : 1 },
      ]}
    >
      <Text style={{ fontFamily: fonts.bodyMedium, fontSize: 15, color: colors.primary }}>{label}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  card: {
    borderRadius: radius.card,
    borderWidth: StyleSheet.hairlineWidth,
    padding: spacing.md,
  },
  pill: {
    borderRadius: radius.pill,
    paddingHorizontal: spacing.sm + 2,
    paddingVertical: spacing.xs,
    alignSelf: 'flex-start',
  },
  button: {
    borderRadius: radius.pill,
    paddingVertical: spacing.sm + 4,
    paddingHorizontal: spacing.lg,
    alignItems: 'center',
  },
});
