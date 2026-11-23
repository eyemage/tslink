# Phone layout for React Native apps (design)

## Why

React Native apps (ABRP, ECOFACTOR, Toka) size themselves with the phone's
density (360) while drawing on the car display's (230): content fills 64% of
the area or text is cut off. At the phone's density they render correctly.

## Design

- When an app is launched or comes to the front on the car display, the engine
  decides its layout: Auto (React Native found in its APK: `libreactnative.so`,
  `libreactnativejni.so` or `assets/index.android.bundle`), Phone, or Tablet.
- Phone layout: forced density of the car display = the phone's, and orientation
  requests ignored (at phone density Android would rotate portrait-locked apps
  sideways). Those apps show as a portrait column. The display is not recreated.
- Detection is cached per package and version. The forced density is cleared
  before the display is released.
- Override: hold menu "Layout: Auto / Phone / Tablet" (Tablet is the car display's own density), stored per app on the car
  page and sent as `app-layouts` before the first layout of each session.

## Rejected

- Phone density for every app: cramped. Forcing portrait apps full width through
  Android's per-app aspect setting: it would change them on the phone too.
