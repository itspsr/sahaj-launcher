# Features

## Signature Edition roadmap

1. **Home preview** · Glass surfaces, Orbit, Today and installed widget stacks, charging and battery status. The scene is local to Home. The pill has no cross-app overlay.
2. **Discovery and controls** · Planned automatic app categories, expanded universal search, gesture mappings, music and timer integrations where available.
3. **Personalisation** · Planned theme exchange, more scenes and widget customisation, launcher-only private folders and a landscape desktop layout.
4. **Distribution** · Planned permanent signing and public APK delivery after release-key setup and physical testing.

## Studio beta

- Nine free coordinated designs. Bloom and Tide use layered curves, Terminal uses a perspective grid, Petal uses geometric petals, and Summit and Orbit use offline photographs. Ink, Obsidian and Porcelain cover black, dark and light backgrounds.
- Home has separate Settings and Panel buttons. Hold empty space for widgets, themes, the panel and settings.
- Choose Slide, Fade, Zoom or Off for drawer motion. Lite mode and disabled Android animations take priority.
- Standard provides settings shortcuts without notification access. In the developer build, the optional notification listener reads active personal-profile alerts for the in-app panel. Allow access in Android settings to see content. No history is saved.

## Home screen & productivity
- **Clean Home (default)** — full-screen Signature wallpaper, clock,
  date, live weather scene (city name only, **no location permission**,
  Open-Meteo, 30-min cache), widgets, 5 favourite apps and a clean
  search bar with separate app, web and voice actions.
  Swipe up = app drawer,
  swipe down = notifications, long-press = home menu, back/home returns
  to Clean Home. Classic home is one Settings toggle away; Senior Mode
  keeps the classic big-icon home.
- **Clock styles — 2 free, 10 with Pro** — Free: Flip Clock (two big
  tiles with a split-flap line and a subtle flip each minute) and Thin
  Minimal. Pro adds Bold Modern, Analog Premium, LED Digital, Stacked,
  Neon Glow, Serif Elegant, Outline and Gradient Pop (10 total).
  Long-press the clock to cycle; size, position (top/center) and colour
  are adjustable.
- **Real widgets (new in v0.4)** — long-press home → Add widget. Pick an installed provider
  in Sahaj and approve binding in Android when prompted, with S/M/L heights,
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
- **Gestures** — double-tap Search (free; Velvet is a Pro double-tap option), swipe down for notifications, swipe up from Home for the drawer; swipe left/right actions are Pro
- **Work profile & dual apps** supported via Android `LauncherApps`
- **Set-as-default flow** built in (Android home-role request)

## Classic collection — Free: 10 themes / 10 wallpapers / 10 icon styles · Pro: 100 / 112 / 100
- **Live weather scene (v0.5)** — the sky around your clock follows the
  weather: drifting clouds, falling rain, a glowing sun, wind streaks,
  snow, fog, subtle lightning, and on a clear night stars with the
  **real moon phase** (crescent/half/full, computed from the date).
  Effects On/Subtle/Off + a preview picker to try every scene;
  animates only while home is visible (~30fps, ≤60 particles), still
  in Lite mode
- **5 favourite apps on home (v0.5)** — glass dock above the search bar,
  long-press any slot (or Settings) to change it to your work apps;
  smart defaults Phone / Messages / Camera / WhatsApp or Contacts / browser or system utility
- **Clean search bar** — app drawer, local search, Web and mic controls. Styles White / Glass / Dark / Hidden free,
  Floating Glass / Minimal Line with Pro
- **Labels your way (v0.5)** — drawer/favourite labels on-off, size,
  colour (auto/white/accent/black), style (plain/pill/bold), 1–2 lines,
  plus a custom greeting label under the date
- **Clock styles** — Free: Flip Clock and Thin Minimal. Pro: all 10
  (Flip, Thin, Bold, Analog, LED, Stacked, Neon Glow, Serif Elegant,
  Outline, Gradient Pop)
- **Home layout presets (Pro)** — Classic Clean / Clock Top /
  Minimal Center / Dock Focus, one tap in Settings or the home menu
- **Signature wallpapers** — Signature Crimson Noir is free and the
  default home wallpaper; Pro unlocks all 12 Signature gradient-mesh
  designs with soft glow orbs, shown first in the picker
- **Themes** — 10 free; Pro unlocks 100 themes (wallpaper + icon style +
  accent + AMOLED in one tap)
- **Wallpapers** — 10 free (Signature Crimson Noir + 9 classic); Pro
  unlocks 112 (100 classic + 12 Signature), all with an AMOLED
  pure-black variant. Premium minimal set first: charcoal, AMOLED black,
  soft aurora, champagne gold, muted violet; generated on-device, zero
  bundled photos. Free applies at **Screen** resolution; Pro adds
  **2K / 4K / 8K** apply (procedural rendering stays sharp; your phone
  may downscale to its screen)
- **Auto icon-theme matching (Pro)** — every app icon follows the
  current wallpaper/theme colours and changes when you change wallpaper;
  manual icon-style choice stays available
- **Icon styles** — Free: 10 styles (Original treatment in all 10
  shapes). Pro: 100 styles (10 shapes × 10 treatments) applied to
  *every* app icon at draw time. The in-app picker previews all 100
  styles, and the [website gallery](https://itspsr.github.io/sahaj-launcher/)
  showcases every style too:

  <img src="docs/assets/icon-styles.png" alt="All 100 Sahaj icon styles — 10 shapes by 10 treatments (design preview, not a device screenshot)" width="640">
- **More customisation** — accent colours, font/icon size, drawer
  columns (3/4/5), drawer dim, search-bar styles (White/Glass/Dark/Hidden
  free; Floating Glass/Minimal Line Pro), date formats, weather °C/°F,
  haptics toggle, hide-hints toggle; swipe left/right actions are Pro
- **AMOLED true-black mode**, dynamic accent colour from your wallpaper, icon/label size controls

## Velvet Browser — Pro
Velvet Browser is **Pro-only**: free users see a Pro upsell instead of the
browser. With Pro (or the demo unlock for testing):
- Private by default: **no history or cookies kept after exit**
- Basic **tracker-host blocking**, desktop-site toggle, tabs-lite, share page
- Can be chosen as your default browser for http/https links
- **Connect your own Velvet Onion server** for full Tor browsing inside Sahaj
  — *Velvet Lite alone is **not** Tor, and we label it honestly in-app*

## Premium vs Lite experience mode — high-end feel, low-end friendly
*(Experience mode is separate from Free vs Pro: it only controls visual effects for your hardware.)*
| | Premium | Lite |
|---|---|---|
| Auto-detected on | 90Hz+ display and/or 6GB+ RAM | Everything else |
| Design | Glass dock & search, thin typography, monochrome + one accent | Flat, calm, no blur |
| Motion | 150–250ms fluid animations, staggered entrance, haptics | Animations off |
| Battery | GPU-cheap one-shot effects, nothing loops | Minimum possible |

You can override anytime: **Settings → Experience → Auto / Premium / Lite**.
120Hz displays are never frame-capped.

## Battery & smoothness architecture

Sahaj limits repeated work in the following ways.

- **Native Kotlin + framework Views** — no Compose, no AppCompat, **zero runtime dependencies**, ~1 MB APK
- **Event-driven notification updates**, no analytics/ads/trackers
- Clock updates via `ACTION_TIME_TICK`, registered **only while the home screen is visible**
- Battery % read from the sticky intent — never polled
- App list loaded **once** on a background thread and cached; refreshed only when Android reports a package change
- Icons decoded at display size into a small **LRU memory cache**; no disk-cache churn
- Wallpapers/themes/icon styles are **data, not assets** — rendered only when previewed or applied
- The weather scene pauses when the drawer opens. Lite mode shows a static scene.

## Free vs Pro — Pro modules

See the [Free vs Pro table](README.md#free-vs-pro) for the full
comparison. The core launcher is free, without ads. **Sahaj Pro** also adds
Pratik's own tools as modules inside the launcher:

- **Ruko Shield** (RukoCheck India) — Hindi scam checker — **working today**
- **Train** (TrainKahaHai), **FormReady Tools**, **BharatBox Connector**,
  **Seller Mode** (DukaanDost) and **Security** (SurakshaAI) — **coming**

*Pro payment is not live yet: no price, no purchase flow. The Pro screen's
“Preview Pro (demo unlock for testing — payment coming soon)” toggle
(default Free) unlocks Pro features locally for testing only.*
