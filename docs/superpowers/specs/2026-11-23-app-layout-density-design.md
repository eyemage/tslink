# Car display size at the phone's density (design)

## Why

React Native apps (ABRP, ECOFACTOR, Toka) size themselves with the phone's
density (360) whatever display they are on. On a car display at its own density
(230) they fill part of the area or cut off text.

## Design

- The car display always has the phone's density, and a logical size with
  600 dp on its short side (for example 1578x1350 for a 1072x918 stream).
  Android scales it down to the stream; touches are scaled up to match.
- 600 dp is where Android treats the display as a tablet: portrait-locked apps
  fill it instead of showing bars or turning sideways, and permission dialogs fit.
- Hold menu per app: Size: Normal (600 dp) or Compact (640 dp), stored on the car
  page and sent as `app-sizes` before the first layout of each session.

## Tested options (Pixel 9 Pro XL, 1072x918 pane)

| Option | Result |
|---|---|
| Phone density per app at 1072x918 | correct, but bars on portrait-locked apps and permission dialogs cut off |
| 1340x1148 at 360 (510 dp) | portrait-locked apps sideways |
| 1576x1350 at 360 (600 dp; the build computes 1578x1350) | correct and full width: chosen |
| 1678x1437 at 360 (640 dp; Compact computes 1682x1440) | same, smaller text: Compact |
| Encoding at the larger size | no gain (the car shows about 1036 px), 2.4x the work |
| Android's per-app full-screen aspect ratio | changes the app on the phone too |
