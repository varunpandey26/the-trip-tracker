import {
  IconHistory,
  IconLayoutDashboard,
  IconMapPin,
  IconPlus,
  IconScale,
} from '@tabler/icons-react-native';
import { TabList, TabSlot, TabTrigger, Tabs } from 'expo-router/ui';
import { StyleSheet } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { AddButton, TabButton } from '@/components/tab-buttons';
import { useTheme } from '@/theme/ThemeProvider';

export default function TabsLayout() {
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();

  return (
    <Tabs>
      <TabSlot />
      <TabList
        style={[
          styles.bar,
          {
            backgroundColor: colors.card,
            borderTopColor: colors.hairline,
            paddingBottom: Math.max(insets.bottom, 8),
          },
        ]}
      >
        <TabTrigger name="dashboard" href="/" asChild>
          <TabButton icon={IconLayoutDashboard} label="Dashboard" />
        </TabTrigger>
        <TabTrigger name="map" href="/map" asChild>
          <TabButton icon={IconMapPin} label="Map" />
        </TabTrigger>
        <TabTrigger name="add" href="/add" asChild>
          <AddButton icon={IconPlus} label="Add expense" />
        </TabTrigger>
        <TabTrigger name="balances" href="/balances" asChild>
          <TabButton icon={IconScale} label="Balances" />
        </TabTrigger>
        <TabTrigger name="activity" href="/activity" asChild>
          <TabButton icon={IconHistory} label="Activity" />
        </TabTrigger>
      </TabList>
    </Tabs>
  );
}

const styles = StyleSheet.create({
  bar: {
    flexDirection: 'row',
    justifyContent: 'space-around',
    alignItems: 'center',
    borderTopWidth: StyleSheet.hairlineWidth,
    paddingTop: 4,
  },
});
