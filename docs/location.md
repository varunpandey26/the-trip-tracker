# Location and Map

## Capture rules
- Location is captured **automatically at the moment an expense is added**. The user has **no control**: cannot change it, cannot skip it, cannot move the pin.
- Location is captured **only when adding an expense**. There is **no continuous tracking and no route tracking**.

## When the location is missing
A missing location **never blocks saving** an expense.
- If the GPS has no fix, the app uses the **last known location if it is less than 2 minutes old**.
- If the last known location is older than 2 minutes (or none exists), the expense is **saved immediately without GPS** and carries a note: **"location not captured"**.
- The app **does not wait or hold** the expense for a GPS fix.
- If the user **denies location permission**, the same applies: the expense saves with the "location not captured" note and has no map pin. (Earlier idea of blocking entry on denial was superseded.)

## Location-off banner
- If a member has location switched off or has not granted permission, the app shows a **small banner to all members** so they can see **which person** has location off.
- That person also gets a **reminder** to keep location on. It is a reminder/banner only, never a block.

## Map view
- The dashboard has a **map** with **pins showing where each expense was made, who paid, and how much**.
- Pin colour = the expense's category colour (see `brand.md`).
- Tapping a pin shows a card (e.g., "Beach resort · ₹4,500 · Paid by Varun · Calangute · 3 sharing").
- Expenses with no location appear in lists but have no pin.
- Library: **Maps Compose** (Google Maps SDK for Android) for the map; the **Fused Location Provider** (`play-services-location`) for position, using its last known location when it is under 2 minutes old. A Google Maps API key will be needed (set up later; check current pricing then).
- A static map image in the PDF export is **not** included (owner agreed to the PDF contents without a map; revisit if wanted).
