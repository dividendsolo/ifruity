# iFruity

An open-source Android launcher that gives your phone the look of the in-game phone from GTA VI: a circular app grid, a big reminders card, translucent panels, a clock and temperature header, and themed bokeh-style wallpapers. All art is original, drawn in that style — no Rockstar assets.

## Features

- Home-screen grid of your installed apps with a highlight ring and name at the bottom
- Large clock, date and weather-readout header
- Translucent Reminders card showing your app count
- App drawer (search button) and a small Settings sheet
- Five original wallpapers (Palm Dusk, Neon Coast, Rose Bokeh, Livid Circles, Midnight Palm), switchable from Settings
- Asks to become your default home app on first run

## Status

Early preview (0.1.0). Android 8.0+ (API 26).

## Build

Requires JDK 17+ and the Android SDK (platform 35, build-tools 35.0.0).

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Then press Home and choose iFruity.

## License

MIT
