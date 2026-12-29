<div align="center">

<img src="docs/assets/banner.png" alt="Sahaj Launcher — minimal Android launcher with 100 themes, 100 wallpapers, 100 icon styles and Velvet Browser built in" width="100%">

# Sahaj Launcher

### Simple phone. A calm home screen.

**A minimal, premium Android launcher** — **Clean Home**: no apps on the home
screen, just a premium AMOLED wallpaper, flip clock (6 styles), date,
weather, widgets and a Google search bar. Swipe up for the one-handed app drawer with alphabet rail and
Hinglish search. 100 themes, 100 wallpapers, 100 icon styles and the
**Velvet private browser** built in. No ads. No tracking.

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/itspsr/sahaj-launcher)
[![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://github.com/itspsr/sahaj-launcher)
[![Version](https://img.shields.io/badge/version-0.4.0%20beta-C9A86A?style=flat-square)](https://github.com/itspsr/sahaj-launcher/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)
[![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-ea4aaa?style=flat-square&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/itspsr)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?style=flat-square&logo=ko-fi&logoColor=white)](https://ko-fi.com/bharatboxcloud)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-support-FFDD00?style=flat-square&logo=buy-me-a-coffee&logoColor=black)](https://buymeacoffee.com/Bharatboxcloud)

[**Website**](https://itspsr.github.io/sahaj-launcher/) ·
[**Download APK (beta)**](https://github.com/itspsr/sahaj-launcher/releases) ·
[**Privacy**](https://itspsr.github.io/sahaj-launcher/privacy.html) ·
[**Support**](https://itspsr.github.io/sahaj-launcher/support.html)

</div>

> **Beta honesty:** Sahaj v0.4.0 is a working early beta. v0.1.0 was
> device-tested and app icons were reported blank on that device — v0.2.0
> fixes icon rendering (density-correct adaptive-icon layers, fallback
> chain, letter-avatar placeholders so a cell is never blank). Core logic
> is unit-tested (13 tests). Please report issues. Screenshots below are UI
> previews rendered from the design, not device screenshots.

<img src="docs/assets/demo.gif" alt="Sahaj Launcher demo — alphabet rail scrubbing, Hinglish search, theme change and Velvet Browser" width="320">

---

## Why Sahaj? A calm, minimal Android home screen

Most launchers choose between cluttered grids and feature paywalls. Sahaj is a
**minimalist Android launcher** built for focus and one-handed use, with the
customization depth power users expect — and an Indian soul: search for
*"photo wala"* and Gallery opens, *"paisa"* finds your UPI apps.

If you are looking for a **Niagara Launcher alternative** with a list **and**
grid mode, free core customization, a built-in private browser and
Hindi/Hinglish-friendly search, Sahaj is made for you.
*(Sahaj is an independent open-source project, not affiliated with Niagara
Launcher.)*

## Preview

| Home (Premium) | Grid mode | Themes & wallpapers |
|---|---|---|
| <img src="docs/assets/preview-home.png" width="240" alt="Sahaj premium minimal home screen preview"> | <img src="docs/assets/preview-grid.png" width="240" alt="Sahaj grid mode preview"> | <img src="docs/assets/preview-themes.png" width="240" alt="Sahaj 100 themes and wallpapers preview"> |

| Velvet Browser | Sahaj Pro modules |
|---|---|
| <img src="docs/assets/preview-velvet.png" width="240" alt="Velvet private browser preview"> | <img src="docs/assets/preview-pro.png" width="240" alt="Sahaj Pro ecosystem modules preview"> |

## Features

### Home screen & productivity
- **Clean Home (default)** — no apps on the home screen: full-screen
  premium wallpaper, clock, date, weather (city name only, **no location
  permission**, Open-Meteo, 30-min cache), widgets and a Google search bar
  (tap = Google search, mic = voice search). Swipe up = app drawer,
  swipe down = notifications, long-press = home menu, back/home returns
  to Clean Home. Classic home is one Settings toggle away; Senior Mode
  keeps the classic big-icon home.
- **6 clock styles (new in v0.4)** — flip clock style (two big tiles with a
  split-flap line and a subtle flip each minute), Thin Minimal, Bold
  Modern, Analog Premium, LED Digital and Stacked. Long-press the clock to
  cycle; size, position (top/center) and colour are adjustable.
- **Real widgets (new in v0.4)** — long-press home → Add widget: up to 3
  app widgets under the clock via the system picker, with S/M/L heights,
  plus the built-in battery/storage/safety card.
- **List + Grid modes** (app drawer me) — clean vertical favourites list *or* classic grid, one tap to switch
- **Alphabet rail** — thumb-scrub A–Z with letter bubble and haptic ticks (left or right side)
- **Hinglish universal search** — *"photo wala"*, *"message wala"*, *"paisa"*, *"train"*, initials like *"gp"* → Google Pay
- **Favourites** — long-press to add, remove, reorder, rename or hide any app
- **App shortcuts** — long-press any app for its Android shortcuts (⚡) in a glass pop-up
- **Pop-up folders** — group related apps, tap to open a glass pop-up grid
- **Smart Favourites ("For Now")** — learns on-device from your launch counts, by time of day; no usage-stats permission, nothing leaves the phone
- **Focus Modes** — Study / Work / Sleep / Family chips filter your favourites
- **Usage Breaker** — gentle reminder when a watched app is opened too many times a day (launch-count based, honestly labelled)
- **Parents / Senior Mode** — bigger icons and labels, simple English labels, emergency guidance
- **Widget-lite card** — battery + free storage / Ruko tip / TrainKahaHai, tap to cycle
- **Calculator in search** — type `250*4`, tap the answer to copy; `call`, `wifi`, 5-digit train numbers also work
- **Backup & Restore** — settings, favourites and folders as a JSON file you own
- **Premium clock header** — large light-weight time, date, battery %, wallpaper-aware accent colour
- **Gestures** — double-tap (Velvet / search / off), swipe down for notifications, swipe up for search
- **Work profile & dual apps** supported via Android `LauncherApps`
- **Set-as-default flow** built in (Android home-role request)

### Customization — 100 / 100 / 100
- **100 themes** — wallpaper + icon style + accent + AMOLED in one tap
- **100 wallpapers, all with an AMOLED pure-black variant** — premium
  minimal set first: charcoal, AMOLED black, soft aurora, champagne gold,
  muted violet; generated on-device, zero bundled photos. Apply at
  **Screen / 2K / 4K / 8K** resolution (procedural rendering stays sharp;
  your phone may downscale to its screen)
- **Auto icon theme (new in v0.4, default on)** — every app icon follows
  the current wallpaper/theme colours and changes when you change
  wallpaper; manual override with the 100 icon styles stays available
- **100 icon styles** — 10 shapes × 10 treatments applied to *every* app icon at draw time
- **More customisation (v0.4)** — accent presets + auto-from-wallpaper,
  font scale, drawer columns (3/4/5), drawer dim, search-bar styles
  (white/glass/dark/hidden), date formats, weather °C/°F, swipe-left/right
  gesture actions, haptics toggle, hide-hints toggle
- **AMOLED true-black mode**, dynamic accent colour from your wallpaper, icon/label size controls

### Velvet Browser — built in
- Private by default: **no history or cookies kept after exit**
- Basic **tracker-host blocking**, desktop-site toggle, tabs-lite, share page
- Can be chosen as your default browser for http/https links
- **Connect your own Velvet Onion server** for full Tor browsing inside Sahaj
  — *Velvet Lite alone is **not** Tor, and we label it honestly in-app*

### Premium vs Lite — high-end feel, low-end friendly
| | Premium | Lite |
|---|---|---|
| Auto-detected on | 90Hz+ display and/or 6GB+ RAM | Everything else |
| Design | Glass dock & search, thin typography, monochrome + one accent | Flat, calm, no blur |
| Motion | 150–250ms fluid animations, staggered entrance, haptics | Animations off |
| Battery | GPU-cheap one-shot effects, nothing loops | Minimum possible |

You can override anytime: **Settings → Experience → Auto / Premium / Lite**.
120Hz displays are never frame-capped.

## Battery & smoothness architecture

Sahaj is engineered to sip battery and never hang:

- **Native Kotlin + framework Views** — no Compose, no AppCompat, **zero runtime dependencies**, ~1 MB APK
- **Zero background services, zero polling, zero wakelocks**, no analytics/ads/trackers
- Clock updates via `ACTION_TIME_TICK`, registered **only while the home screen is visible**
- Battery % read from the sticky intent — never polled
- App list loaded **once** on a background thread and cached; refreshed only when Android reports a package change
- Icons decoded at display size into a small **LRU memory cache**; no disk-cache churn
- Wallpapers/themes/icon styles are **data, not assets** — rendered only when previewed or applied
- Premium effects are one-shot and GPU-cheap; **no continuous animation, no sensor listeners, no per-frame blur**

## Free vs Pro

The launcher is free forever, without ads. **Sahaj Pro** adds Pratik's own
tools as modules inside the launcher (one-time purchase planned, no
subscription):

| Feature | Free | Pro |
|---|:---:|:---:|
| List + Grid home screen, alphabet rail, Hinglish search | ✅ | ✅ |
| 100 themes · 100 wallpapers · 100 icon styles | ✅ | ✅ |
| Velvet Browser (private, tracker blocking) | ✅ | ✅ |
| Premium / Lite modes, gestures, hide & rename apps | ✅ | ✅ |
| **Ruko Shield** (RukoCheck India) — Hindi scam checker | — | ✅ |
| **Train Widget** (TrainKahaHai) — train status on home | — | ✅ |
| **FormReady Tools** — exact-KB exam photo/signature resize | — | ✅ |
| **BharatBox Connector** — family photos widget | — | ✅ |
| **Seller Mode** (DukaanDost) — orders & udhaar reminders | — | ✅ |
| **Phone Security Check** (SurakshaAI) | — | ✅ |

*Ruko Shield works today behind a clearly-labelled developer test unlock.
Other modules are in development; Play Billing integration is the next step —
there is no fake payment flow.*

## Install (Android 8.0+)

1. Download the latest APK from [**GitHub Releases**](https://github.com/itspsr/sahaj-launcher/releases)
   (beta — if no release is published yet, build from source below).
2. Open the APK and allow **"Install unknown apps"** for your browser/file manager when Android asks.
3. Open **Sahaj**, tap **"Set Sahaj as your default home app"**, and confirm.
4. Long-press any app to favourite, rename or hide it. Double-tap opens Velvet.

To switch back anytime: **Settings → Apps → Default apps → Home app**.

## Build from source

Requirements: JDK 17, Android SDK (platform 34, build-tools 34).

```bash
git clone https://github.com/itspsr/sahaj-launcher.git
cd sahaj-launcher
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests (search, 100/100/100 counts, Ruko heuristics)
```

Tech: Kotlin, Android framework Views, `LauncherApps`, `WallpaperManager`,
`WallpaperColors`, WebView (Velvet). minSdk 26 (Android 8.0), targetSdk 34.
Package: `com.itspsr.sahaj`. Permissions: `SET_WALLPAPER`, `INTERNET` +
`ACCESS_NETWORK_STATE` (Velvet Browser only — the launcher itself never uses
the network). No accessibility service, no notification listener in v0.1.

## Privacy

Sahaj is **local-only**: no account, no analytics, no ads, no tracking, no
background service. Your favourites, hidden apps, renames and theme live in
on-device preferences and never leave the phone. Velvet Browser clears
history/cookies on exit in private mode. Full policy:
[itspsr.github.io/sahaj-launcher/privacy.html](https://itspsr.github.io/sahaj-launcher/privacy.html)

## FAQ

**Is Sahaj a Niagara Launcher clone?**
No. Sahaj is an original implementation with its own design and code. It
shares the *idea* of a calm, one-handed home screen, then adds grid mode,
Hinglish search, Velvet Browser and Pro ecosystem modules. Not affiliated
with Niagara Launcher.

**Does it work on old / low-RAM phones?**
Yes — Android 8.0+, Lite mode auto-enables on modest hardware, ~1 MB APK,
no background services.

**Is Velvet Browser a Tor browser?**
Velvet Lite is a private WebView browser (no history/cookies kept, tracker
blocking) — **not Tor**. Connect your own self-hosted
[Velvet Onion](https://github.com/itspsr/velvet-onion) server inside Sahaj
for full Tor browsing.

**Why is Pro not purchasable yet?**
Play Billing is being integrated next. Until then, Ruko Shield can be
previewed with the in-app developer test unlock.

**Will it drain my battery?**
It is designed not to: no polling, no services, no continuous animation.
See the architecture section above.

## Roadmap

- [ ] Widget host (home-screen widgets + widget stacks)
- [ ] Notification badges & home-screen replies (opt-in)
- [ ] Play Billing for Sahaj Pro + remaining Pro modules
- [ ] Focus modes (Study / Work / Sleep / Parents mode)
- [ ] Backup & theme sharing via QR/link
- [ ] GeckoView-based Velvet Android browser
- [ ] Play Store release

## Support the project

Sahaj is free and open source, built by [Pratik Kumar](https://github.com/itspsr).
If it brings sukoon to your phone, consider supporting development:

- ❤️ [GitHub Sponsors](https://github.com/sponsors/itspsr)
- ☕ [Ko-fi](https://ko-fi.com/bharatboxcloud)
- 🧡 [Buy Me a Coffee](https://buymeacoffee.com/Bharatboxcloud)
- ⭐ Star this repo and share it with someone whose home screen stresses them out

## License

[MIT](LICENSE) © 2026 Pratik Kumar

---

<sub>**Keywords:** android launcher, minimal launcher, minimalist home screen, Niagara alternative, one-handed launcher, alphabet rail, Hinglish search, AMOLED launcher, Material You, dynamic color, wallpaper, icon pack, icon styles, themes, private browser, Velvet Browser, Tor browser companion, digital wellbeing, focus launcher, productivity, privacy launcher, no ads, open source, Kotlin, Android 8, low RAM launcher, battery friendly, India, Hindi launcher, RukoCheck, TrainKahaHai, FormReady, BharatBox, DukaanDost, SurakshaAI.</sub>

## Changelog

### v0.4.0
- **English UI everywhere** — home, drawer, settings, menus, weather,
  Senior Mode and Ruko Shield (Hinglish search aliases still work)
- **6 clock styles**, default flip clock style: Flip Clock, Thin Minimal,
  Bold Modern, Analog Premium, LED Digital, Stacked — long-press the clock
  to cycle; size/position/colour settings
- **Auto icon theme (default on):** all app icons follow the wallpaper/
  theme colours and update when the wallpaper changes; manual 100-style
  override remains
- **Real home widgets:** system widget picker + bind/configure flow, up to
  3 widgets under the clock, S/M/L heights, long-press to resize/remove;
  built-in info card toggle in the same area. No extra permission needed
- **AMOLED variant for all 100 wallpapers** (pure-black base) and
  **Screen/2K/4K/8K** wallpaper apply resolution, with AMOLED/2K/4K/8K
  badges in the picker
- Extra customisation: accent presets, font scale, drawer columns/dim,
  search-bar styles, date formats, weather °C/°F, swipe-left/right
  actions, haptics and hide-hints toggles
- Still exactly 3 permissions; unit tests 13/13. Widget bind flow, flip
  animation and 8K apply are not yet device-verified

### v0.3.0
- **Clean Home redesign (default):** no apps on home — premium wallpaper
  background, large clock (thin/bold, system 12/24h), date, weather info
  and Google search bar with voice-search mic
- Weather via Open-Meteo: type your city in Settings (default Noida), no
  location permission, cached 30 minutes, fetched only while home is
  visible, graceful offline fallback to last cached value
- Swipe up opens the full v0.2 app drawer (list/grid, alphabet rail,
  Hinglish search, shortcuts, folders, Smart Favourites, Focus Modes);
  back/home returns to Clean Home; long-press home = wallpaper/settings menu
- Settings: Clean Home toggle, search-bar toggle, clock style, weather city
- Still exactly 3 permissions; unit tests 10/10

### v0.2.0
- **Icon fix:** app logos now render density-correct with proper adaptive-icon
  layer overscan, a LauncherApps → PackageManager fallback chain, instant
  letter-avatar placeholders and 3-thread icon loading. A cell is never blank.
- App shortcuts in long-press glass menu; pop-up folders
- Smart Favourites, Focus Modes, Usage Breaker, Senior Mode
- Widget-lite card stack, calculator + actions in search
- Backup & Restore (JSON via Storage Access Framework)
- Wallpaper dim slider, dock Search button, press ripple

### v0.1.0
- First beta: list + grid, alphabet rail, Hinglish search, 100/100/100
  themes/wallpapers/icon styles, Velvet Browser, Pro modules, Premium/Lite.
