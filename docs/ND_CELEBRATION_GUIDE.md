# Native-Display-Driven Celebration Overlay

A CleverTap Native Display campaign delivers a custom key-value payload, the app
recognizes it as a celebration trigger, and renders a full-screen animated
celebration (confetti, cannons, fireworks, or rain) with a centered message
card. The overlay is non-interactive — touches pass through, so the user keeps
using the app while the effect plays — and removes itself once the animation
completes.

No PE add-on required. Works on any CleverTap account that supports Native
Displays.

---

## 1. KV contract

Each campaign delivers these custom key-value pairs:

| Key                        | Required | Values                                                       |
|----------------------------|----------|--------------------------------------------------------------|
| `ct_action`                | yes      | `celebration` (literal — filter; anything else is ignored)   |
| `ct_celebration_type`      | yes      | `confetti` \| `cannons` \| `fireworks` \| `rain`             |
| `ct_celebration_message`   | no       | Free text. Overrides the per-type default copy on the card.  |

Unknown `ct_celebration_type` values fall back to `confetti`.

Example payload (as it appears in the CleverTap response):

```json
"custom_kv": {
  "ct_action": "celebration",
  "ct_celebration_type": "rain",
  "ct_celebration_message": "It's raining 30% off — tap to claim"
}
```

---

## 2. Dashboard setup

1. **Create a Native Display campaign** of type **custom key-value**.
2. Add the three KV pairs from the contract above.
3. Leave standard fields (title, message, media, icon) blank — the celebration
   overlay ignores them. They can be filled if you also want the
   `NativeDisplayFragment` to render a card, but they have no effect on the
   celebration itself.
4. Pick a trigger event. The same event name fired from the app (or via the
   in-app Native Display test fragment) delivers the unit.
5. Target your test device only while verifying.

---

## 3. Dependencies

Add Konfetti to `app/build.gradle`:

```gradle
dependencies {
    // Confetti / cannons / fireworks / rain overlay used by CelebrationController
    implementation 'nl.dionsegijn:konfetti-xml:2.0.4'
}
```

No manifest changes, no permissions, no template registration.

---

## 4. Files

| File                                                                                      | Role                                                                                                       |
|-------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------|
| `app/src/main/java/com/example/clevertaplab/DisplayUnitDispatcher.java`                   | App-scoped fan-out for `DisplayUnitListener` (CleverTap exposes only one listener slot).                   |
| `app/src/main/java/com/example/clevertaplab/CelebrationController.java`                   | Filters ND payloads, choreographs the animation, and shows the message card.                               |
| `app/src/main/res/drawable/ic_cannon.xml`                                                 | Vector drawable used for the two cannons in `cannons` mode.                                                |
| `app/src/main/java/com/example/clevertaplab/MyApplication.java`                           | Installs the dispatcher and registers the controller on app start.                                         |

Any other component that wants ND payloads (e.g. `NativeDisplayFragment`,
`LauncherIconNDController`) subscribes to the same `DisplayUnitDispatcher`, so
the celebration overlay never steals the listener slot.

---

## 5. Wiring (`MyApplication.java`)

Inside `onCreate()`, after the CleverTap instance is constructed:

```java
DisplayUnitDispatcher.getInstance().install(cleverTapInstance);
Log.d(TAG, "✅ DisplayUnitDispatcher installed");

// ND-driven celebration overlay (confetti / cannons / fireworks / rain).
CelebrationController.getInstance().init();
Log.d(TAG, "✅ CelebrationController initialized");
```

The dispatcher must be installed before any subscriber calls `init()`.

---

## 6. Controller summary (`CelebrationController.java`)

```java
public final class CelebrationController implements DisplayUnitListener {

    private static final String KV_ACTION = "ct_action";
    private static final String KV_TYPE = "ct_celebration_type";
    private static final String KV_MESSAGE = "ct_celebration_message";
    private static final String ACTION_VALUE = "celebration";

    private static final long DEDUPE_WINDOW_MS = 3000L;

    public void init() {
        DisplayUnitDispatcher.getInstance().subscribe(this);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        for (CleverTapDisplayUnit unit : units) {
            HashMap<String, String> kv = unit.getCustomExtras();
            if (kv == null) continue;
            if (!ACTION_VALUE.equals(kv.get(KV_ACTION))) continue;

            // ... dedupe by unitID within DEDUPE_WINDOW_MS ...

            String type = kv.get(KV_TYPE);
            String message = kv.get(KV_MESSAGE);
            main.post(() -> play(type, message));
        }
    }
}
```

Key behaviors:

- **Filter by `ct_action`.** Units without that exact value are ignored entirely;
  other ND campaigns and KV pairs are untouched.
- **3-second de-dupe per unit ID.** Stops the dispatcher's repeated fan-outs of
  the same delivery from replaying the effect, but lets the same trigger event
  fired again later play normally.
- **Foreground-activity overlay.** Uses
  `MyApplication.getCurrentActivity()` to attach a transparent, non-clickable
  `FrameLayout` to `android.R.id.content`. Konfetti, the cannon `ImageView`s,
  and the message card all live inside that overlay and are removed together
  when the celebration ends.

---

## 7. Variants

| `ct_celebration_type` | What plays                                                                                     | Duration |
|-----------------------|------------------------------------------------------------------------------------------------|----------|
| `confetti`            | 360° burst from upper-center with a multi-color palette.                                       | ~1.7 s   |
| `cannons`             | Two stylized cannons slide up from the bottom corners, recoil, fire a tight cone, slide down.  | ~2.8 s   |
| `fireworks`           | Three staggered launches — thin upward trail then a 360° apex burst in a bright neon palette.  | ~3.2 s   |
| `rain`                | Continuous shower across the full top width, blue palette, circular droplets falling straight. | ~4.0 s   |

Per-type defaults for the message card:

| Type        | Emoji | Default message                                          |
|-------------|-------|----------------------------------------------------------|
| `confetti`  | 🎉    | "Congrats! / You've been selected / for a special discount" |
| `cannons`   | 💥    | "Boom! / Exclusive offers / just unlocked"                  |
| `fireworks` | 🎆    | "Spectacular! / Premium rewards / await you"                |
| `rain`      | 🌧    | "It's raining / discounts & offers!"                        |

Override the text via `ct_celebration_message`; the emoji stays per-type.

---

## 8. Message card

A 260×260 dp square `MaterialCardView` centered on screen, white background,
28 dp corner radius, 14 dp elevation. Inside: a 64 sp emoji on top, a bold
18 sp multi-line message below.

Lifecycle:

- **Pop in.** 200 ms after the celebration starts, the card fades in
  (alpha 0 → 1) while scaling up (0.7 → 1.0) over 350 ms.
- **Pop out.** Timed so the fade completes exactly as the overlay is removed
  — starts at `lifespan − 500 ms`, scales down to 0.85 while fading to 0.

The card is in the same overlay as the particles and is also non-interactive,
so taps continue to pass through to the app underneath.

---

## 9. How it coexists with other ND consumers

CleverTap's SDK has only one `DisplayUnitListener` slot. Calling
`setDisplayUnitListener` directly anywhere in the app would silently steal it
from every other consumer.

`DisplayUnitDispatcher` solves that:

```java
public void install(CleverTapAPI cleverTap) {
    cleverTap.setDisplayUnitListener(this);
}

public void subscribe(DisplayUnitListener listener) {
    subscribers.add(listener);
}

@Override
public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
    for (DisplayUnitListener l : subscribers) l.onDisplayUnitsLoaded(units);
}
```

The celebration controller, the launcher-icon ND controller, and
`NativeDisplayFragment` all subscribe to the dispatcher and receive every
payload independently. Each filters for its own `ct_action` value and ignores
the rest.

So if you ship a campaign whose `custom_kv` contains *both* a celebration
trigger and any other key the app cares about, every interested component
fires independently.

---

## 10. Testing

1. Sync gradle so Konfetti is pulled.
2. Build & run on a real device or emulator that's identified with the
   CleverTap test profile.
3. Open the **Native Display** tab in the app.
4. Create a campaign per variant (4 total). For each:
   - Fire the trigger event from the in-app input field.
   - Confirm the celebration plays and the card pops in with the right copy.
   - Confirm you can tap UI behind the overlay (it's pass-through).
   - Confirm the card and particles vanish together.
5. To replay a campaign without killing the app, fire the trigger event again
   — wait at least 3 s between attempts (de-dupe window).

Logcat filter for diagnosis:

```
adb logcat -s CT_CELEBRATION CT_ND_DISPATCH
```

Expected output on a successful delivery:

```
CT_ND_DISPATCH: Fan-out: 1 units to N subscribers
CT_CELEBRATION: Celebration unit 1779291701_20260520 type=rain
```

---

## 11. Customizing

| Want to change…                          | Where                                                                      |
|------------------------------------------|----------------------------------------------------------------------------|
| Default copy per type                    | `CelebrationController.defaultMessage(String)`                             |
| Default emoji per type                   | `CelebrationController.defaultEmoji(String)`                               |
| Particle palettes                        | `PALETTE`, `BRIGHT_PALETTE`, `RAIN_PALETTE` constants in the controller    |
| Card size / corner radius / elevation    | `showMessageCard(...)` — `cardDim`, `card.setRadius`, `card.setCardElevation` |
| Card position                            | `FrameLayout.LayoutParams(cardDim, cardDim, Gravity.CENTER)`               |
| Per-variant total duration               | `lifespanMs(String)` switch                                                |
| Cannon muzzle spawn point                | `muzzleDx` / `muzzleDy` in `playCannons(...)`                              |
| Cannon artwork                           | `app/src/main/res/drawable/ic_cannon.xml`                                  |
| Fireworks launch positions / staggering  | `xFrac`, `apexFrac`, `delays` arrays in `playFireworks(...)`               |
| Rain colors / density / speed            | `RAIN_PALETTE` and the `Party` config in `playRain(...)`                   |
| De-dupe window                           | `DEDUPE_WINDOW_MS` constant                                                |

---

## 12. Troubleshooting

| Symptom                                                     | Likely cause                                                                                                | Fix                                                                                       |
|-------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------|
| Trigger event fires, log shows fan-out, but no overlay      | App was backgrounded when the unit arrived — `getCurrentActivity()` returned `null`.                        | Keep the app foregrounded when firing the trigger.                                        |
| Celebration plays the first time but never replays          | A de-dupe entry from a previous version is still in the static map; or the trigger genuinely returned the same cached unit within 3 s. | Wait 3 s between triggers; if persists, kill and relaunch.                                |
| Cannons appear off-screen or particles spawn off the muzzle | Drawable geometry mismatch with the muzzle coefficients in `playCannons`.                                   | Adjust `muzzleDx` / `muzzleDy` (currently `0.60` and `0.30` of `cannonSizePx`).           |
| Rain particles drift up instead of falling                  | `angle` is set to Konfetti's `TOP` (270) instead of `BOTTOM` (90).                                          | Use `90` for downward motion. Konfetti's angle constants: `RIGHT=0, BOTTOM=90, LEFT=180, TOP=270`. |
| Standard ND fields (title, media, icon) appear in payload   | Those were filled in on the dashboard. They have no effect on the celebration.                              | Clear them on the dashboard if you want a minimal payload — purely cosmetic.              |

---

## 13. Full file references

- **Dispatcher:** `app/src/main/java/com/example/clevertaplab/DisplayUnitDispatcher.java`
- **Controller:** `app/src/main/java/com/example/clevertaplab/CelebrationController.java`
- **Cannon vector:** `app/src/main/res/drawable/ic_cannon.xml`
- **App wiring:** `app/src/main/java/com/example/clevertaplab/MyApplication.java`
- **Gradle dep:** `app/build.gradle`
