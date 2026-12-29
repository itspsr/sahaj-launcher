<div align="center">

<img src="docs/assets/logo.png" width="80" alt="">

# Sahaj Launcher

**A quieter Android home screen, built for one hand.**

Pin five favourites. Slide through the alphabet. Type **photo wala** to find your gallery.

[Website](https://itspsr.github.io/sahaj-launcher/) · [Download](https://itspsr.github.io/sahaj-launcher/download.html) · [Install](#install) · [Support](https://itspsr.github.io/sahaj-launcher/support.html)

Android 8.0+ · Kotlin · MIT · 1.0.0-alpha01 preview

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/assets/sahaj-home.webp">
  <img src="docs/assets/sahaj-tour.gif" width="240" alt="Sahaj screen recording showing the app drawer and local search">
</picture>

*Android 13 emulator · [Open GIF](docs/assets/sahaj-tour.gif) · [Still image](docs/assets/sahaj-home.webp)*

</div>

## Phase 1 preview

This branch targets Android 16. It adapts Home to wide windows, preserves an active search across resizing and updates individual views when settings change. Search reuses prepared app labels on the device.

[Benchmark results and phone checklist](PHASE1.md) · [Review the changes](https://github.com/itspsr/sahaj-launcher/pull/2)

The public download is still **0.6.0 beta**. The images above and below show the alpha build on an emulator. Physical phone behaviour is unverified.

## Install

1. Get the [Android beta](https://itspsr.github.io/sahaj-launcher/download.html) or [build from source](#build-from-source).
2. Open the APK. If prompted, allow installation from the app you used to open it. You can turn that permission off again afterwards.
3. Launch Sahaj and choose **Set Sahaj as your default home app**.
4. Long-press a favourite to change it. Swipe up to browse your apps.

To switch back, open **Settings → Apps → Default apps → Home app** and select your previous launcher.

## Explore Sahaj

<div align="center">
<a href="docs/assets/sahaj-home.webp"><img src="docs/assets/sahaj-home.webp" width="44%" alt="Sahaj Clean Home screenshot"></a>
<a href="docs/assets/sahaj-drawer.webp"><img src="docs/assets/sahaj-drawer.webp" width="44%" alt="Sahaj App drawer screenshot"></a>

*Clean Home · App drawer*

<a href="docs/assets/sahaj-search.webp"><img src="docs/assets/sahaj-search.webp" width="44%" alt="Sahaj Local search screenshot"></a>
<a href="docs/assets/sahaj-grid.webp"><img src="docs/assets/sahaj-grid.webp" width="44%" alt="Sahaj Grid view screenshot"></a>

*Local search · Grid view*

<a href="docs/assets/sahaj-landscape.webp"><img src="docs/assets/sahaj-landscape.webp" width="57%" alt="Camera search in landscape"></a>
<a href="docs/assets/sahaj-tablet.webp"><img src="docs/assets/sahaj-tablet.webp" width="28%" alt="Two-column Home on a tablet-sized emulator"></a>

*Landscape search · Wide Home*


</div>

Captured from the debug APK on an Android 13 emulator. Tap a screenshot to enlarge it. [See the theme picker](docs/assets/sahaj-themes.webp) · [Capture workflow](https://github.com/itspsr/sahaj-launcher/actions/runs/52587055259)

- **Find apps** with the alphabet rail on either side, or search using Hinglish words like `gaana` and `paisa`.
- **Make it yours** with widgets, clock styles, wallpapers and adjustable labels.
- **Simplify the layout** with Senior Mode, or use Lite mode to reduce animation.

[Full feature guide](FEATURES.md) · [Icon gallery](https://itspsr.github.io/sahaj-launcher/icons.html) · [Changelog](CHANGELOG.md)

## One-handed navigation

Sahaj supports local search from the home bar, keypad matching (`9428` for WhatsApp), an alphabet rail based on displayed names and separate work-profile favourites.

Hidden apps are filtered out of folders and dock choices in this build. Hiding an app changes its visibility in Sahaj. It does not lock the app. Re-select older work favourites to associate them with the intended profile.

## Free vs Pro

| Feature | Free | Pro preview |
| --- | ---: | ---: |
| Themes | 10 | 100 |
| Wallpapers | 10 | 112 |
| Icon styles | 10 | 100 |
| Clock styles | 2 | 10 |
| Velvet Browser | — | Yes |
| Ruko Shield | — | Yes |

The beta starts in Free mode. Use **Preview Pro** to try the expanded library and extra tools locally. Payments are disabled.

<details>
<summary>View all 100 icon styles</summary>

<img src="docs/assets/icon-styles.png" width="100%" alt="Ten shapes per row, with the free original treatment at the top and nine Pro treatments below">

</details>

## Privacy

No account, ads or analytics. App search, launch counts and favourites use on-device data. Online weather is off by default in the alpha. Enable it in Settings to send your saved city and its map coordinates to Open-Meteo. Velvet loads websites you visit. Web and voice searches can open external apps.

[Privacy policy](https://itspsr.github.io/sahaj-launcher/privacy.html) · [Android permissions](app/src/main/AndroidManifest.xml)

## Build from source

Use JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. The application ID is `com.itspsr.sahaj`.

```bash
git clone https://github.com/itspsr/sahaj-launcher.git
cd sahaj-launcher
git switch phase-1/foundation
bash gradlew testDebugUnitTest assembleDebug assembleRelease
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. On Windows use `gradlew.bat` in place of `bash gradlew`.

### Release signing

Set all four environment variables through your local secret manager or CI before running `bash gradlew --no-daemon assembleRelease`.

| Variable | Value |
| --- | --- |
| `SAHAJ_KEYSTORE` | Absolute path to a private keystore outside this checkout |
| `SAHAJ_STORE_PASSWORD` | Keystore password |
| `SAHAJ_KEY_ALIAS` | Signing key alias |
| `SAHAJ_KEY_PASSWORD` | Key password |

With all four unset, the release is unsigned. Partial configuration fails the build. CI generates a disposable certificate for verification and publishes only a debug artifact. Keep the original installation's signing key for upgrades.

[Build workflow](https://github.com/itspsr/sahaj-launcher/actions/workflows/build.yml) · [Report a bug](https://github.com/itspsr/sahaj-launcher/issues/new)

Include the phone model, Android version, launcher version and steps that reproduce the issue. Remove personal information from screenshots.

## Roadmap

- [ ] Notification badges & home-screen replies (opt-in)
- [ ] Pro payment launch + remaining Pro modules (Train, FormReady,
      BharatBox, Seller, Security)
- [ ] Theme sharing via QR/link
- [ ] GeckoView-based Velvet Android browser
- [ ] Play Store release

## Support the project

Sahaj's core is free and open source, built by [Pratik Kumar](https://github.com/itspsr).
If it brings sukoon to your phone, consider supporting development:

- ❤️ [GitHub Sponsors](https://github.com/sponsors/itspsr)
- ☕ [Ko-fi](https://ko-fi.com/bharatboxcloud)
- 🧡 [Buy Me a Coffee](https://buymeacoffee.com/Bharatboxcloud)
- ⭐ Star this repo and share it with someone whose home screen stresses them out

## License

[MIT](LICENSE) © 2026 Pratik Kumar
