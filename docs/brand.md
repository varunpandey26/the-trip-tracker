# Brand Identity

Approved by the owner ("everything is fine for now"). The first mockups were shown in light theme. **Both light and dark themes are required.** The dark palette is defined below and was approved by the owner (Oct 2026), together with two cross-theme rules: **navy text on orange buttons** and **neutral (not red) colour for percentages above 100%**.

## Cross-theme rules (apply to light AND dark)
1. **Text and icons on the orange CTA are navy `#12263A`, never white.** White on `#FF7A45` is only about 2.6:1 contrast (fails the 4.5:1 minimum); navy on orange is about 5.9:1. This overrides the white label used in the first light-theme mockups.
2. **Percentages above 100% are neutral (primary text colour), never red.** Paying more than your share means you are owed money, so red is reserved for **"you owe"**. All percentages stay neutral; only owed/owing amounts use green/red.
3. Red = you owe, green = you're owed, amber = budget warning, grey = offline/pending. Do not reuse these colours for anything else.

## Name and tagline
- **Name:** The Trip Tracker
- **Tagline:** "Split the trip. Keep the friends."
- **Personality:** friendly, trustworthy, a little adventurous. A good travel companion who also keeps the books straight. Money apps are usually cold; this one is not.

## Logo
- A **map pin** containing a circle that is **split in half**. The split shows shared money. The **orange half is the "your part" slice.** A small dark dot sits in the centre. A **dotted line under the pin is the road**.
- Used as the wordmark lockup: small spaced caps "THE" above "Trip Tracker" in the main weight.
- **App icon:** the pin on a rounded-square teal background (pin in sand with a teal circle, orange half), plus a navy variant. Icon corner radius about 24% of the size.
- Pin path used in the mockups (viewBox `0 0 64 76`): `M32 4C19 4 9 14 9 27c0 17 23 41 23 41s23-24 23-41C55 14 45 4 32 4z`; inner circle centre (32,27) radius 13; orange half-circle `M32 14a13 13 0 0 1 0 26z`; dot radius 4.

## Colours (light theme)
| Name | Hex | Use |
|---|---|---|
| Compass teal | `#0E9F8E` | Primary brand colour, headers, active states, member chips |
| Midnight road | `#12263A` | Text, dark surfaces, total-spent card |
| Sunset orange | `#FF7A45` | Accent and the **one** main CTA per screen, centre add button (**label/icon colour navy `#12263A`**) |
| Trail sand | `#F6F1E7` | App background |
| White | `#FFFFFF` | Cards |

### Money and status colours
| State | Hex |
|---|---|
| You're owed (positive) | `#1F9D57` |
| You owe (negative) | `#E5484D` |
| Budget warning (80%) | `#F5A524` |
| Offline / pending | `#8A97A5` |

Secondary text colour used in mockups: `#5B6B7B`.

### Other light-theme tokens (approved Dec 2026)
| Name | Hex | Use |
|---|---|---|
| Hairline | `#E4DDCF` | Borders, dividers, unselected chips |
| Card border | `#EDE7DA` | Subtle card outline |
| Muted | `#7A8896` | Placeholders, metadata |
| Progress track | Navy `#12263A` at 14% | Track behind progress bars |
| Text on teal | `#06222A` | Text on teal fills (selected chips) in **both** themes; white on teal `#0E9F8E` is only about 3.3:1 and fails contrast |

### Category colours (chart slices, chips, map pins)
| Category | Icon (Tabler name used in mockups) | Chip background | Chip text / pin colour |
|---|---|---|---|
| Fuel | gas-station | `#FDEBC8` | `#7A4A06` (pin `#BA7517`) |
| Food | tools-kitchen-2 | `#FFE0D6` | `#8A2F12` (pin `#D85A30`) |
| Stay | bed | `#E4E1FB` | `#3C3489` (pin `#534AB7`) |
| Fun | ticket | `#FBE0EC` | `#72243E` (pin `#D4537E`) |
| Transport | road | `#DCEBFA` | `#0C447C` |
| Other | dots | `#E8E6DF` | `#444441` |

Custom categories get colours/icons **not already used** by another category (decided Dec 2026): a trip can have up to **6 custom categories**, one per colour below, and each picks one of **10 icons** (Tabler names): shopping-bag, coffee, gift, first-aid-kit, camera, plane, shirt, glass (drink), parking, sparkles.

| Custom colour | Light chip / text / pin | Dark chip / text / pin |
|---|---|---|
| Green | `#DDF1E4` / `#1E5E37` / `#2E9B5A` | `#163626` / `#B4E5C6` / `#4CC27E` |
| Brown | `#EFE3D6` / `#5C3D1E` / `#8C6239` | `#33261A` / `#E3CDB5` / `#B98A5E` |
| Cyan | `#D6F0F5` / `#0F5866` / `#1D93A8` | `#123540` / `#ADE3EE` / `#3FB6CC` |
| Lime | `#EEF4CF` / `#4D5A0F` / `#8A9B1E` | `#2E3312` / `#DCE7A3` / `#B3C53A` |
| Violet | `#F3DDF7` / `#5F2468` / `#9C3FAE` | `#33193A` / `#E6C2EE` / `#C06FD2` |
| Slate | `#E1E6EE` / `#2E3D52` / `#5B6F8C` | `#222C3A` / `#C9D3E2` / `#8FA3BF` |

Light-theme pin colours for Transport and Other were not specified in the first mockups; the app uses `#378ADD` (Transport) and `#888780` (Other), taken from the same blue and grey ramps. Implemented in `app/src/main/java/com/thetriptracker/app/ui/theme/Color.kt`, which mirrors this file; if the two ever disagree, fix `Color.kt` to match `brand.md`.

## Typography
- **Plus Jakarta Sans** — headings, buttons, big numbers
- **Inter** — body, labels, lists
- **Tabular (aligned) figures** for all money amounts
- Two weights only: regular (400) and medium (500)
- Sentence case everywhere (never Title Case or ALL CAPS, except the spaced "THE" in the logo lockup)

## Shape and feel
- Cards: **16px radius**, white on sand
- Buttons: **fully rounded (pill)**
- **8px spacing grid**
- **One orange action per screen**
- Flat surfaces, no gradients or heavy shadows
- Bottom navigation with a raised orange circular **Add** button in the centre

## Voice and copy
- Plain, warm, short, no jargon. Examples: "You're all square" instead of "Balance: 0"; "You're offline. Changes sync when you're back."; "Start your first trip".
- Sentence case labels, no terminal punctuation on labels and headings; helper text ends with a period.
- Verb-first buttons ("Join trip", "Save expense", "Mark a payment as settled").
- No "successfully", no "please", no exclamation marks on system copy; use contractions.
- Errors: say what happened and what to do, one sentence. Empty states are an invitation ("Start your first trip" with a short line and a verb CTA).
- Language: **English only**.

## Dark theme palette (approved)
Principles: navy-based surfaces (not pure black), sand text, teal lightened for contrast, orange CTA unchanged (navy label), money colours brightened, category chips are dark tints with light text.

### Surfaces and text
| Name | Hex | Use |
|---|---|---|
| Night road | `#0B1722` | App background |
| Midnight card | `#12263A` | Cards, bottom bar |
| Raised | `#1A3350` | Sheets, inputs, total-spent card |
| Hairline | `#24415A` | Borders, dividers, unselected chips |
| Card border | `#1C3550` | Subtle card outline |
| Sand text | `#F3EFE6` | Primary text |
| Mist | `#A9B6C3` | Secondary text |
| Muted | `#7B8A99` | Placeholders, metadata |
| Lagoon teal | `#2BC3AF` | Primary colour, active nav, links, selected-chip fill (text on it `#06222A`) |
| Sunset orange | `#FF7A45` | CTA (label/icon navy `#12263A`) |

### Money and status (dark)
| State | Hex |
|---|---|
| You're owed | `#3DD68C` |
| You owe | `#FF6B70` |
| Budget warning (80%) | `#FFB84D` |
| Offline / pending | `#9AA8B6` |

### Category chips (dark) and map pins
| Category | Chip background | Chip text | Pin colour |
|---|---|---|---|
| Fuel | `#3A2C10` | `#FAC775` | `#EF9F27` |
| Food | `#3D2018` | `#F5C4B3` | `#F0724A` |
| Stay | `#29254F` | `#CECBF6` | `#8E86E8` |
| Fun | `#3F1D2E` | `#F4C0D1` | `#E86B96` |
| Transport | `#14304D` | `#B5D4F4` | `#4D9BE8` |
| Other | `#2B3036` | `#D3D1C7` | `#9AA0A6` |

### Dark map style
Land `#14232F`, roads `#24394A`, water `#10304A`.

### Dark theme usage notes
- Selected "split among" chips: Lagoon teal fill with `#06222A` text; unselected: Hairline `#24415A` fill, Mist text, struck through.
- Progress bars: track `rgba(255,255,255,.14)`, fill amber at ≥80%.
- Bottom nav: Midnight card background with a Hairline top border; raised orange Add button with navy plus icon.
- Dark mode follows the device setting by default (with an in-app override in Settings).
