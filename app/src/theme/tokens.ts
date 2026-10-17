// Design tokens. Source of truth: docs/brand.md (light + dark palettes). Do not invent colours here.

export type CategoryKey = 'fuel' | 'food' | 'stay' | 'fun' | 'transport' | 'other';

export type CategoryColors = { bg: string; text: string; pin: string };

export type Colors = {
  bg: string;
  card: string;
  cardBorder: string;
  raised: string;
  hairline: string;
  text: string;
  textSecondary: string;
  textMuted: string;
  primary: string;
  onPrimary: string;
  cta: string;
  onCta: string;
  owed: string;
  owe: string;
  warning: string;
  pending: string;
  onPending: string;
  category: Record<CategoryKey, CategoryColors>;
};

export const lightColors: Colors = {
  bg: '#F6F1E7',
  card: '#FFFFFF',
  cardBorder: '#E8E2D4',
  raised: '#F6F1E7',
  hairline: '#E8E2D4',
  text: '#12263A',
  textSecondary: '#5B6B7B',
  textMuted: '#8A97A5',
  primary: '#0E9F8E',
  onPrimary: '#FFFFFF',
  cta: '#FF7A45',
  onCta: '#12263A',
  owed: '#1F9D57',
  owe: '#E5484D',
  warning: '#F5A524',
  pending: '#8A97A5',
  onPending: '#FFFFFF',
  category: {
    fuel: { bg: '#FDEBC8', text: '#7A4A06', pin: '#BA7517' },
    food: { bg: '#FFE0D6', text: '#8A2F12', pin: '#D85A30' },
    stay: { bg: '#E4E1FB', text: '#3C3489', pin: '#534AB7' },
    fun: { bg: '#FBE0EC', text: '#72243E', pin: '#D4537E' },
    transport: { bg: '#DCEBFA', text: '#0C447C', pin: '#378ADD' },
    other: { bg: '#E8E6DF', text: '#444441', pin: '#888780' },
  },
};

export const darkColors: Colors = {
  bg: '#0B1722',
  card: '#12263A',
  cardBorder: '#1C3550',
  raised: '#1A3350',
  hairline: '#24415A',
  text: '#F3EFE6',
  textSecondary: '#A9B6C3',
  textMuted: '#7B8A99',
  primary: '#2BC3AF',
  onPrimary: '#06222A',
  cta: '#FF7A45',
  onCta: '#12263A',
  owed: '#3DD68C',
  owe: '#FF6B70',
  warning: '#FFB84D',
  pending: '#9AA8B6',
  onPending: '#FFFFFF',
  category: {
    fuel: { bg: '#3A2C10', text: '#FAC775', pin: '#EF9F27' },
    food: { bg: '#3D2018', text: '#F5C4B3', pin: '#F0724A' },
    stay: { bg: '#29254F', text: '#CECBF6', pin: '#8E86E8' },
    fun: { bg: '#3F1D2E', text: '#F4C0D1', pin: '#E86B96' },
    transport: { bg: '#14304D', text: '#B5D4F4', pin: '#4D9BE8' },
    other: { bg: '#2B3036', text: '#D3D1C7', pin: '#9AA0A6' },
  },
};

// 8px grid (brand.md "Shape and feel").
export const spacing = { xs: 4, sm: 8, md: 16, lg: 24, xl: 32 } as const;

export const radius = { card: 16, input: 12, pill: 999 } as const;

// Fonts are loaded in the root layout (Plus Jakarta Sans for headings/numbers, Inter for body).
export const fonts = {
  heading: 'PlusJakartaSans_500Medium',
  body: 'Inter_400Regular',
  bodyMedium: 'Inter_500Medium',
} as const;

// All money amounts use aligned (tabular) figures.
export const tabularNums = { fontVariant: ['tabular-nums'] as const };
