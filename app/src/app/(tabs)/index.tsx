import { Pressable, StyleSheet, Text, View } from 'react-native';

import { Screen } from '@/components/screen';
import { AppText, Card, CtaButton, OutlineButton, Pill } from '@/components/ui';
import { useTheme, type ThemePreference } from '@/theme/ThemeProvider';
import { fonts, radius, spacing, type CategoryKey } from '@/theme/tokens';

const PREFERENCES: { key: ThemePreference; label: string }[] = [
  { key: 'system', label: 'System' },
  { key: 'light', label: 'Light' },
  { key: 'dark', label: 'Dark' },
];

const CATEGORIES: { key: CategoryKey; label: string }[] = [
  { key: 'fuel', label: 'Fuel' },
  { key: 'food', label: 'Food' },
  { key: 'stay', label: 'Stay' },
  { key: 'fun', label: 'Fun' },
  { key: 'transport', label: 'Transport' },
  { key: 'other', label: 'Other' },
];

// Phase 0 placeholder: proves the themed shell. Replaced by the live dashboard in Phase 3.
export default function DashboardScreen() {
  const { colors, preference, setPreference } = useTheme();

  return (
    <Screen>
      <View>
        <AppText variant="caption" secondary>
          THE
        </AppText>
        <AppText variant="title">Trip Tracker</AppText>
        <AppText secondary>Split the trip. Keep the friends.</AppText>
      </View>

      <Card style={{ gap: spacing.sm }}>
        <AppText variant="heading">Phase 0 foundation</AppText>
        <AppText secondary>
          Themed shell is running. Pick a theme to check light and dark.
        </AppText>
        <View style={styles.segment}>
          {PREFERENCES.map((option) => {
            const selected = option.key === preference;
            return (
              <Pressable
                key={option.key}
                accessibilityRole="button"
                onPress={() => setPreference(option.key)}
                style={[
                  styles.segmentItem,
                  { backgroundColor: selected ? colors.primary : colors.raised },
                ]}
              >
                <Text
                  style={{
                    fontFamily: fonts.bodyMedium,
                    fontSize: 13,
                    color: selected ? colors.onPrimary : colors.textSecondary,
                  }}
                >
                  {option.label}
                </Text>
              </Pressable>
            );
          })}
        </View>
      </Card>

      <Card style={{ gap: spacing.sm }}>
        <AppText variant="heading">Category colours</AppText>
        <View style={styles.wrap}>
          {CATEGORIES.map((category) => (
            <Pill
              key={category.key}
              label={category.label}
              bg={colors.category[category.key].bg}
              color={colors.category[category.key].text}
            />
          ))}
        </View>
      </Card>

      <Card style={{ gap: spacing.sm }}>
        <AppText variant="heading">Money colours</AppText>
        <View style={styles.row}>
          <AppText variant="bodyMedium" style={{ color: colors.owed }}>
            {"You're owed"}
          </AppText>
          <AppText variant="bodyMedium" style={{ color: colors.owe }}>
            You owe
          </AppText>
          <AppText variant="bodyMedium" style={{ color: colors.warning }}>
            80% budget
          </AppText>
          <AppText variant="bodyMedium" style={{ color: colors.pending }}>
            Pending
          </AppText>
        </View>
      </Card>

      <CtaButton label="Save expense" />
      <OutlineButton label="Join trip" />
    </Screen>
  );
}

const styles = StyleSheet.create({
  segment: { flexDirection: 'row', gap: spacing.sm },
  segmentItem: {
    flex: 1,
    alignItems: 'center',
    paddingVertical: spacing.sm,
    borderRadius: radius.pill,
  },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm },
  row: { flexDirection: 'row', justifyContent: 'space-between', flexWrap: 'wrap', gap: spacing.sm },
});
