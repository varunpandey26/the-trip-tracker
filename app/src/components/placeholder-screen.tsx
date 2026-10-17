import { Screen } from '@/components/screen';
import { AppText, Card } from '@/components/ui';

// Temporary screen body for tabs that are built in later phases (see docs/development-plan.md).
export function PlaceholderScreen({ title, phase }: { title: string; phase: string }) {
  return (
    <Screen>
      <AppText variant="title">{title}</AppText>
      <Card>
        <AppText secondary>This screen is built in {phase}.</AppText>
      </Card>
    </Screen>
  );
}
