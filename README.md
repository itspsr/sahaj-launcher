<div align="center">
<img src="docs/assets/banner.png" width="100%" alt="Sahaj Launcher">

# Sahaj Launcher

**Five favourites, one-handed search and a home screen you can make your own.**

Android 8.0+ · Kotlin · Framework Views · [MIT](LICENSE) · 0.8.0-beta01

[Download the beta](https://itspsr.github.io/sahaj-launcher/download.html) · [Explore Studio](https://itspsr.github.io/sahaj-launcher/themes.html) · [See all features](FEATURES.md) · [Changelog](CHANGELOG.md)

<img width="228" alt="Bloom on Home" src="docs/assets/sahaj-bloom.webp"> <img width="228" alt="Screen recording from Home to drawer and local search" src="docs/assets/sahaj-tour.gif"> <img width="228" alt="Studio theme picker" src="docs/assets/sahaj-themes.webp">

[Android 13 emulator captures](https://itspsr.github.io/sahaj-launcher/screenshots.html) · [Testing notes](TESTING.md)
</div>

## Find your way around

| From Home | What happens |
|---|---|
| Swipe up | Browse a list or grid. Drag the alphabet rail to jump to a letter. |
| Tap Search apps | Type part of an app name or a supported Hinglish alias. Try `cam` for Camera. |
| Long-press empty space | Choose an installed widget, open Settings, change the wallpaper or open Panel. |
| Tap Settings | Adjust favourites, labels, clock and drawer motion. Lite mode skips animations. |
| Swipe down or tap Panel | Choose Normal, Dark, AMOLED or White. Standard opens shortcuts for Wi-Fi, Bluetooth, Display and Sound. |

## Studio

Choose **Themes and wallpapers** from the Home menu. Themes coordinate the clock, icons, colours, wallpaper and motion. Use the Wallpapers tab to keep your current icon shape and clock.

| Light and dark | Colour | Photography and geometry |
|---|---|---|
| Porcelain, Ink, Obsidian | Bloom, Tide, Petal | Summit, Orbit, Terminal |

All nine Studio designs are free alongside the existing ten free themes, ten wallpapers and ten icon shapes. The optional [Pro preview](https://itspsr.github.io/sahaj-launcher/free-vs-pro.html) is a local demo. There is no checkout in this beta.

## Install

1. [Download the test ZIP](https://itspsr.github.io/sahaj-launcher/download.html) with a signed-in GitHub account. Extract and open `app-standard.apk`.
2. Select Sahaj in Android Settings → Apps → Default apps → Home app.
3. Choose your previous Home app there to switch back.

CI debug keys can change across builds. Export your settings before changing builds. Uninstalling the app removes local data.

## Privacy

No account, ads or analytics. App search runs locally. Clean Home can request weather from Open-Meteo for your saved city (initially Noida) without GPS. Velvet Browser in the Pro preview uses the network when browsing.

Standard omits the notification listener entirely. The separate developer build includes it. Android notification access can expose sensitive messages. The optional panel reads current personal-profile alerts without saving a history. Revoke access under **Panel → Manage notification access**. Android retains control of the system shade.

[Privacy policy](https://itspsr.github.io/sahaj-launcher/privacy.html) · [Wallpaper sources and credits](https://itspsr.github.io/sahaj-launcher/themes.html)

## Build from source

Use JDK 17, Android SDK platform 34 and build tools 34.0.0.

```bash
git clone https://github.com/itspsr/sahaj-launcher.git
cd sahaj-launcher
bash gradlew testDebugUnitTest assembleStandard assembleDebug assembleRelease
```

Find APKs in `app/build/outputs/apk/`. Standard is a non-debuggable beta signed with a temporary debug key. The debug and unsigned release variants include the optional notification listener. The app uses the Android framework with no new runtime libraries for Studio.

## Support

[Report a bug](https://github.com/itspsr/sahaj-launcher/issues) with your Android version, device and reproduction steps. Remove personal information from screenshots.

[GitHub Sponsors](https://github.com/sponsors/itspsr) · [Ko-fi](https://ko-fi.com/bharatboxcloud) · [Buy Me a Coffee](https://buymeacoffee.com/Bharatboxcloud)

Created by Pratik Kumar · [MIT licence](LICENSE)
