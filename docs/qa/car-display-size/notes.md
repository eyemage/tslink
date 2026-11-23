# Road test fixes: Bluetooth, hotspot, app layouts (2026-11-23)

From the Kyiv-Lviv drive. Desk QA on a Pixel 9 Pro XL (Android 17), car page in
Chrome forced to the Tesla's 773x601 at 1.53 (a 1072x918 pane; the car's is about
1036x918). Builds up to caef845.

## Causes

| Report | Cause |
|---|---|
| TSLink doesn't stop when the car disconnects | With TSLink already running, the Bluetooth handler returned early and never marked the session as its own, so nothing stopped it |
| Wrong hotspot after auto-start | Same early return: the switch to car mode was skipped |
| ABRP text cut off, ECOFACTOR in 64% of the area, Toka in 84% | React Native apps size themselves with the phone's density (360) on a display at 230 |

## Options tried for the layouts

| Option | Result |
|---|---|
| Phone density per app, 1072x918 | Correct, but bars on portrait-locked apps and a permission prompt with its buttons cut off |
| 1340x1148 at 360 (510 dp) | Toka sideways |
| 1578x1350 at 360 (600 dp) | Correct and full width: **chosen** (Size: Normal) |
| About 1680x1440 at 360 (640 dp) | Same, smaller text (Size: Compact) |

## Desk results

| Check | Result |
|---|---|
| ABRP, Toka, ECOFACTOR, UPG, Google Maps, Spotify at Normal | Pass, full width |
| Toka's location prompt | Pass, all buttons visible (not answered) |
| Touch at Normal and Compact | Pass (Spotify tabs) |
| Size: Normal / Compact in the hold menu | Pass, live and saved |
| IONITY apps under Charging & fuel | Pass |
| Crashes, letterboxed apps | None |

## Not tested yet (needs the car)

- Bluetooth: connect switches to the car hotspot; disconnect stops TSLink and the
  hotspot after 20 s; a short dropout and a manual Stop hold.
- Text sharpness on the car screen (the picture is scaled down).
- Android versions other than 17.
