# Brand Identity

Approved by the owner ("everything is fine for now"). The first mockups were shown in light theme only. **A dark theme is required** and its palette is **not yet designed** (see `open-items.md`).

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
| Sunset orange | `#FF7A45` | Accent and the **one** main CTA per screen, centre add button |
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

### Category colours (chart slices, chips, map pins)
| Category | Icon (Tabler name used in mockups) | Chip background | Chip text / pin colour |
|---|---|---|---|
| Fuel | gas-station | `#FDEBC8` | `#7A4A06` (pin `#BA7517`) |
| Food | tools-kitchen-2 | `#FFE0D6` | `#8A2F12` (pin `#D85A30`) |
| Stay | bed | `#E4E1FB` | `#3C3489` (pin `#534AB7`) |
| Fun | ticket | `#FBE0EC` | `#72243E` (pin `#D4537E`) |
| Transport | road | `#DCEBFA` | `#0C447C` |
| Other | dots | `#E8E6DF` | `#444441` |

Custom categories get colours/icons **not already used** by another category.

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

## Dark theme (to be designed)
Required. Principles to follow when designing it: keep teal as primary, navy becomes the surface base, sand becomes a deep neutral, keep the orange CTA, keep money colours (green/red/amber) with enough contrast, and check category chip contrast on dark surfaces.
