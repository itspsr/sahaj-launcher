<div align="center">
<img src="docs/assets/banner.png" width="100%" alt="Sahaj Launcher">

# Sahaj Launcher

**A four-app dock, one-handed search and a home screen you can make your own.**

Android 8.0+ · Kotlin · Framework Views · [MIT](LICENSE) · 0.9.2

[Download the beta](https://itspsr.github.io/sahaj-launcher/download.html) · [Explore Studio](https://itspsr.github.io/sahaj-launcher/themes.html) · [See all features](FEATURES.md) · [Changelog](CHANGELOG.md)

<img width="228" alt="Bloom on Home" src="docs/assets/sahaj-bloom.webp"> <img width="228" alt="Screen recording from Home to drawer and local search" src="docs/assets/sahaj-tour.gif"> <img width="228" alt="Studio theme picker" src="docs/assets/sahaj-themes.webp">

[Android 13 emulator captures](https://itspsr.github.io/sahaj-launcher/screenshots.html) · [Testing notes](TESTING.md)
</div>

## New in v0.9.2 — Flip Classic + bilkul minimal home

**Flip Classic** brings back the classic flip clock: big split-flap tiles in the spirit of HTC Sense, rebuilt from scratch for Sahaj, with a weather strip under the tiles. It is one of **10 Pro clock styles** (2 stay free — Flip Clock and Thin Minimal). Pair it with the **bilkul minimal home**: clock, date, weather, four favourites, one search bar — nothing else.

All 109 themes, 121 wallpapers and 100 icon styles remain free. **Sahaj Pro — ₹499 one-time, lifetime** adds Velvet Browser (.onion via Orbot), the 10 clock styles including Flip Classic, and advanced customisation: [Buy Pro](https://checkout.dodopayments.com/buy/pdt_0NvDmmw6aqJfzewKWClSp?quantity=1)

<img width="228" alt="Design preview (rendered, not a device capture) of Flip Classic on a minimal Sahaj home" src="docs/assets/preview-flip-classic.png"> <img width="228" alt="Design preview (rendered, not a device capture) of the bilkul minimal Sahaj home" src="docs/assets/preview-minimal-home.png">

*Design previews — rendered, not device captures.*

## Signature Home · 0.9 beta

A four-app dock sits below the controls. The row above it shows names by default. Where the apps are installed, Sahaj looks for Phone, Messages, Chrome and Camera, then Gallery and Play Store. Empty positions can group remaining Google and Microsoft apps. Your saved choices take priority.

- **Settings → Home layout** changes positions, icon size and the gap below the dock. Reset size and spacing to return to automatic sizing.
- **Settings → Labels** controls the two rows individually, plus drawer labels, text sizes, colour, style and line count.
- **Settings → Themes & icons** opens the artwork picker. Choose Original for familiar colours or try Glass, Neon Edge or Duotone.

<img width="215" src="docs/assets/sahaj-settings.webp" alt="Settings categories"> <img width="215" src="docs/assets/sahaj-positions.webp" alt="Dock placement and sizing"> <img width="215" src="docs/assets/sahaj-labels.webp" alt="Home and drawer labels">

On **Clean Home**, hold a blank area and tap **Signature Home**. These four effects are off by default and can be combined.

- **Glass surfaces** gives the dock, search and folders translucent backgrounds. Premium mode also requests folder blur on supported Android 12+ devices.
- **Orbit scene** draws a planet and a belt of particles behind Home. For motion, select Settings → Motion & effects → Premium. Lite, battery saver and disabled Android animations keep the scene still. Choose a Studio theme or wallpaper to return to a regular background.
- **Power pill** shows battery percentage or charging state on Home. It stays inside the launcher.
- **Widget stack** starts with a week calendar. Tap a day to open your calendar app. Sahaj does not request calendar access. Add a clock, calendar or gallery widget from an installed provider, then use the arrows to switch cards. Turn stacking off to return to the vertical layout.

See [testing notes](TESTING.md) for device coverage. Standard has no notification listener.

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

All 109 themes, 121 wallpapers and 100 icon styles are free.

## Free vs Pro

| Feature | Free | Pro |
|---|:---:|:---:|
| Themes / wallpapers / icon styles | 109 / 121 / 100 | 109 / 121 / 100 |
| Clock styles | 2 (Flip Clock, Thin Minimal) | **10, incl. Flip Classic** |
| Velvet Browser | — (Pro upsell shown) | ✅ **Velvet Browser (Pro-only, .onion via Orbot)** |
| Advanced customisation | — | ✅ Auto icon-theme matching, 2K/4K/8K wallpaper resolution, swipe left/right actions, Floating Glass/Minimal Line search bar styles, home layout presets |
| Pro modules | — | ✅ Ruko Shield (working); Train, FormReady, BharatBox, Seller and Security coming |

> **Sahaj Pro — ₹499 one-time, lifetime.** [**Buy Pro**](https://checkout.dodopayments.com/buy/pdt_0NvDmmw6aqJfzewKWClSp?quantity=1)
> via Dodo Payments (UPI/card; merchant name FormReadyIndia dikhega). Ek baar payment, hamesha Pro — no subscription.
> Payment ke baad license key email par milegi — app ke Pro screen me key paste karke Activate karo. Key 2 devices par chalegi; phone badlo toh purane device se deactivate karke naye par activate kar lo.
> Refund: 7 din ke andar agar key kaam na kare, ya galti se kharid liya aur key activate nahi ki, toh support se contact karo — refund Dodo Payments ke through original payment method par wapas hoga.

## Install

1. Export a backup before upgrading. [Download the Standard APK](https://itspsr.github.io/sahaj-launcher/download.html) directly and open it on Android. Keep Play Protect enabled and stop if blocked.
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
