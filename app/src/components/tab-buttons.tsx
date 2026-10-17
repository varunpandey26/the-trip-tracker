import type { TabTriggerSlotProps } from 'expo-router/ui';
import type { ComponentProps, ComponentType } from 'react';
import { Pressable, StyleSheet, Text, type PressableProps } from 'react-native';

import { useTheme } from '@/theme/ThemeProvider';
import { fonts } from '@/theme/tokens';

type IconComponent = ComponentType<{ size?: number; color?: string; stroke?: number }>;

type ButtonProps = TabTriggerSlotProps & {
  icon: IconComponent;
  label: string;
};

// TabTriggerSlotProps types `ref` for a function component; we attach the slot props to a Pressable
// (a View) instead, so re-type the remaining props here.
type PressableRef = ComponentProps<typeof Pressable>['ref'];

function splitSlotProps(slot: object) {
  const { ref, ...rest } = slot as unknown as Omit<PressableProps, 'ref'> & { ref?: PressableRef };
  return { ref, rest };
}

export function TabButton({ icon: Icon, label, isFocused, ...slot }: ButtonProps) {
  const { colors } = useTheme();
  const { ref, rest } = splitSlotProps(slot);
  const color = isFocused ? colors.primary : colors.textSecondary;
  return (
    <Pressable {...rest} ref={ref} accessibilityLabel={label} style={styles.tab}>
      <Icon size={22} color={color} stroke={1.75} />
      <Text style={{ fontFamily: fonts.bodyMedium, fontSize: 11, color }}>{label}</Text>
    </Pressable>
  );
}

// The raised orange Add button in the centre of the bar. Icon is navy on orange (brand.md).
export function AddButton({ icon: Icon, label, isFocused: _isFocused, ...slot }: ButtonProps) {
  const { colors } = useTheme();
  const { ref, rest } = splitSlotProps(slot);
  return (
    <Pressable
      {...rest}
      ref={ref}
      accessibilityLabel={label}
      style={[styles.add, { backgroundColor: colors.cta, borderColor: colors.card }]}
    >
      <Icon size={26} color={colors.onCta} stroke={2} />
    </Pressable>
  );
}

const styles = StyleSheet.create({
  tab: {
    alignItems: 'center',
    gap: 2,
    paddingVertical: 8,
    minWidth: 56,
  },
  add: {
    width: 52,
    height: 52,
    borderRadius: 26,
    marginTop: -22,
    borderWidth: 4,
    alignItems: 'center',
    justifyContent: 'center',
  },
});
