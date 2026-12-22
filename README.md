# iFruity

An open-source Android launcher that gives your phone the look of the in-game phone from GTA VI: a circular app grid, a big reminders card, translucent panels, a clock and temperature header, and themed bokeh-style wallpapers. All art is original, drawn in that style — no Rockstar assets.

## Features

- Home-screen grid of your installed apps as coloured circular icons, with a highlight ring and a dark name pill at the bottom
- Clock and sun/temperature header, over a teal iFruit-style bokeh wallpaper with light arcs
- Translucent Reminders card with the live notification count (grant Notification dots access in Settings to turn it on)
- Red notification dots on icons of apps with active notifications
- App drawer (search button) and a Settings sheet (wallpaper, notification access)
- Six original wallpapers (iFruit Teal, Palm Dusk, Neon Coast, Rose Bokeh, Livid Circles, Midnight Palm), switchable from Settings
- Asks to become your default home app on first run

## Status

Early preview (0.2.0). Android 8.0+ (API 26).

## Build

Requires JDK 17+ and the Android SDK (platform 35, build-tools 35.0.0).

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Then press Home and choose iFruity.

## License

MIT
