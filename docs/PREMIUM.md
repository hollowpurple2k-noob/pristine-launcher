# Premium UI layer (custom)

What was added on top of Couchy Launcher:

- **Clear liquid glass** (`ui/Glass.kt`): untinted translucent panels with sheen, specular highlight and a rim.
- **One motion language** (`ui/Motion.kt`): shared springs, focus lift, squash & stretch press, grow-from-origin popups.
- **Performance tiers + safe mode** (`PerfTier`, `diag/SafeMode.kt`): weak boxes get a flat glass fallback; 3 crashed launches in a row switch safe mode on.
- **Log file** (`diag/AppLog.kt`): Settings > Export log writes `Downloads/CouchyLog.txt`.
- **Dock + More** (`LauncherScreen.kt`, `ui/MoreTile.kt`): long-press an app > Pin to dock. Everything else is behind More.
- **Hold-to-confirm** (`ui/HoldToConfirm.kt`): Uninstall fills up while OK is held.
- **Glide tabs** (`ui/GlidePill.kt`), **tilting volume bar** (`ui/SoundBar.kt`), **quick panel** (`ui/QuickPanel.kt`), **search** (`ui/SearchOverlay.kt`).
- **Sounds** (`audio/Sfx.kt`): synthesized, nothing bundled.
- **Idle screen + wake animation** (`ui/IdleScreen.kt`, Settings > Experience).
- **System screensaver** (`CouchyDream.kt`, `setup/Screensaver.kt`): replaces Google's ambient screen. One-time permission:
  `adb shell pm grant com.conreo.couchytv android.permission.WRITE_SECURE_SETTINGS`, then Apply in the setup wizard.
- **Depth wallpapers** (`assets/wallpapers`, `tools/make_depth_wallpapers.py`): two layers, clock sits between them.

## Adding your own photo depth wallpapers
1. Pick a photo (CC0 / public domain if you publish the repo).
2. Remove the background to get a transparent cutout of the subject (for example `pip install rembg`, then `rembg i photo.jpg fg.png`).
3. Save `<id>_bg.webp` (the original photo) and `<id>_fg.webp` (the cutout) in `app/src/main/assets/wallpapers/`, 1920x1080.
4. Add an entry to `wallpapers/index.json`: `{"id","name","theme","bg","fg"}`.

- **Font:** Inter (SIL OFL, license in `docs/Inter-OFL-LICENSE.txt`), subset to Latin/Cyrillic/Greek, set as the app typography in `ui/Theme.kt`.
