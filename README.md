# iFruity

An open-source Android launcher that gives your phone the look of the in-game phone from GTA VI: a circular app grid, a reminders card, a clock and weather header, and a glass-curve wallpaper. The icons and wallpapers are original art, drawn in that style.

## Features

- Home screen laid out like the in-game phone: four rows of circular icons using original iFruit-style artwork and in-game app names
  - Row 1: WhatUp, ScooterBros, RydeMe, Contacts
  - Row 2: Camera, BuckMe, Fitness, Gallery
  - Row 3: Snapmatic, News, Weather, ViceCityRealEstate
  - Row 4: WAiNK, Settings
- Each slot opens the real app on your phone when it is installed (default messaging app, dialer/contacts, camera, Gallery, Settings; ScooterBros opens Google Maps)
- Tap an icon whose app isn't installed (or long-press any icon) to choose which installed app it opens — the picker lists all your apps and has a link to install something from the Play Store; the choice is remembered
- Reminders card with the game's multicolor flower icon and the live notification count; tap it to pull down the phone's notification shade (uses an Accessibility service; a dialog explains how to grant it on first tap), long-press it for Settings, swipe up on the home screen for the full app drawer
- Clock and sun/temperature header with a thin condensed font and soft dark outline, over the teal glass-disc wallpaper
- Dark name pill at the bottom showing the selected app, centred between the icon grid and the bottom edge
- White selection ring and arrow-key / D-pad navigation: arrows move the highlight, Enter opens the app, Esc goes back
- Full-screen: Android's status bar is hidden
- Six original wallpapers (iFruit Teal, Palm Dusk, Neon Coast, Rose Bokeh, Livid Circles, Midnight Palm)
- Bundled "Jason" call ringtone: offered on first run and under Settings → Ringtone (needs "Modify system settings" access)
- Asks to become your default home app on first run

## Status

Preview (0.5.2). Android 8.0+ (API 26).

## Build

Requires JDK 17+ and the Android SDK (platform 35, build-tools 35.0.0).

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Then press Home and choose iFruity.

## License

MIT
