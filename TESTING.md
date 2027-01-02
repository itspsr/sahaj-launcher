# 0.9.3 · Horizon Home

[Build and tests](https://github.com/itspsr/sahaj-launcher/actions/runs/53272887141) passed 59 JVM tests and built debug, unsigned release (631,911 bytes) and Standard (634,939 bytes). The public Standard APK is the test-signed artifact from this run. Signing with a production key remains unverified.

[Android 13 emulator](https://github.com/itspsr/sahaj-launcher/actions/runs/53272887107) passed the Home startup, four-slot order, Velvet launch, drawer, search, settings, widget and panel checks. The screenshots and tour come from this run. CI used ADB and an independently built APK from the same source. Physical installation and Play Protect outcomes remain unverified.

| Manual verification | Samsung | Xiaomi | Vivo / Oppo | Pixel |
|---|---|---|---|---|
| Export, upgrade with Play Protect on, restore legacy backup, verify folders and custom slots, rebind widgets | Untested | Untested | Untested | Untested |
| Check full screen, cutouts, rotation, gesture and three-button navigation, 200% text, dock actions | Untested | Untested | Untested | Untested |
| Hold blank space, add widget, switch themes, check scroll position and motion off | Untested | Untested | Untested | Untested |
| Test purchase, activation, offline access and deactivation with a real entitlement | Untested | Untested | Untested | Untested |
| Measure release cold start under 500 ms and 300-app search under 50 ms on 4 GB hardware, inspect drawer and rail frames at 60/90/120 Hz where supported | Untested | Untested | Untested | Untested |

## Historical results

# 0.9.0-beta01 · Signature Home

[Android 13 emulator](https://github.com/itspsr/sahaj-launcher/actions/runs/52742882080) passed Home, search, drawer, settings navigation, switch scroll retention, panel, widget, charging and motion checks. The 1080 × 2340 capture at 400 dpi contains four slots per row and shows a default size of 76 dp. The emulator has no Chrome or Play Store, so those slots show fallback apps. Studio gallery captures 201–208 exercise saved wallpaper IDs. Bloom was selected through the picker.

[Build and tests](https://github.com/itspsr/sahaj-launcher/actions/runs/52744248151) passed 40 JVM tests and built debug, release (620,495 bytes unsigned) and Standard (623,375 bytes test-signed). Only unit test files changed between capture and packaging. The 0.9.0 download was the Standard artifact from this run. The emulator installed its own independently signed build. Physical performance and installation remain unverified.

The Android 13 workflow exercises the four long-press controls, paging a bound Android clock, relaunching Home and opening the Standard shortcuts panel. A CI install uses ADB. It cannot determine the result of Google Play Protect on a physical phone.

| Physical check | Samsung | Xiaomi | Vivo / Oppo | Pixel |
|---|---|---|---|---|
| Install Standard with Play Protect on, select Home and restore a v6 backup | Untested | Untested | Untested | Untested |
| Check dock reach with gestures and 3-button navigation, rotation, 200% text and label toggles | Untested | Untested | Untested | Untested |
| Restore five assignments, change all eight, export and restore v8, check hidden apps | Untested | Untested | Untested | Untested |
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
