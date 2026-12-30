# Signature Home review

The Android 13 workflow exercises the four long-press controls, paging a bound Android clock, relaunching Home and opening the Standard shortcuts panel. A CI install uses ADB. It cannot determine the result of Google Play Protect on a physical phone.

| Physical check | Samsung | Xiaomi | Vivo / Oppo | Pixel |
|---|---|---|---|---|
| Install Standard with Play Protect on, select Home and restore a v6 backup | Untested | Untested | Untested | Untested |
| Check dock contrast and folder blur on bright and dark backgrounds | Untested | Untested | Untested | Untested |
| Tilt in Premium mode, open drawer, lock and resume, compare Lite and battery saver | Untested | Untested | Untested | Untested |
| Plug in and unplug a charger and check the pill without reopening Home | Untested | Untested | Untested | Untested |
| Add clock, gallery and calendar widgets, page, resize, remove and restart | Untested | Untested | Untested | Untested |

# Studio 0.8 beta verification

The [Standard build](https://github.com/itspsr/sahaj-launcher/actions/runs/52691565556) verifies the signature and checks the final manifest. Test installation with Play Protect enabled on a physical phone separately. Stop if blocked.

## Original Studio gallery

The [Android build](https://github.com/itspsr/sahaj-launcher/actions/runs/52688140558) and the gallery [capture](https://github.com/itspsr/sahaj-launcher/actions/runs/52688140557) use the same launcher sources as the original developer build. The emulator runs a debug build on Android 13 at 1080 × 2340, 400 dpi. Each CI job builds independently. That capture job produced the images before the test tapped a dialog title instead of the confirmation button. The updated test uses the Android button ID. See the latest Capture Sahaj check on PR #3 for the widget result.

## Automated checks

- Debug and unsigned release builds passed. The release APK was 612,347 bytes. All 35 JVM tests passed.
- [Android 13 smoke test](https://github.com/itspsr/sahaj-launcher/actions/runs/52687609476) passed for app list, grid, Camera search, Home menu, widget picker, Bloom, all four panel selections, a test alert, motion preferences, the greeting switch and all eight additional wallpaper IDs. Only Bloom was applied through the complete theme picker.
- The emulator test uses a synthetic notification. Opening real notifications, OEM-specific access flows and third-party widget configuration remain unverified.

## Manual phone checks

| Test | Samsung | Xiaomi | Vivo / Oppo | Pixel |
|---|---|---|---|---|
| Install, select Home, return after reboot | Untested | Untested | Untested | Untested |
| Import a previous backup and verify folders, favourites and appearance | Untested | Untested | Untested | Untested |
| Hold empty space, add a clock and a configurable widget, resize, cancel and remove | Untested | Untested | Untested | Untested |
| Apply all nine themes and check wallpaper, clock contrast and icon masks | Untested | Untested | Untested | Untested |
| Toggle a lower setting twice without losing scroll position | Untested | Untested | Untested | Untested |
| Compare Slide, Fade, Zoom and Off with Premium experience selected | Untested | Untested | Untested | Untested |
| Refuse, allow and revoke panel access. Check all four modes and opening an alert | Untested | Untested | Untested | Untested |
| Rotate and repeat with large text, TalkBack and gesture navigation | Untested | Untested | Untested | Untested |

Use test alerts without personal data. Test a locked device, a work profile and a secret notification separately. Verify no restricted text appears.

Cold launch, 300-app search latency and 60/90/120 Hz frame timings have not been measured on a 4 GB phone. CI tests do not establish these performance targets.

## Reproduce

- Run `bash gradlew testDebugUnitTest assembleDebug assembleRelease` with the Android SDK in [README](README.md).
- Run the Capture Sahaj workflow on an isolated emulator only. The script changes the default Home, replaces test preferences, grants and revokes notification access and records the display.
- For the website, install Chrome and Playwright for Python and run `python3 tools/check_site.py`. It checks the static pages at 320, 390, 768 and 1440 CSS pixels, the responsive menu and GIF controls.
