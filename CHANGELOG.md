# Changelog

## 0.9.3 · Horizon Home

- Attach the Home view before requesting immersive mode. Show four illustrated shortcuts by default and preserve existing assignments. Add Nocturne, Halo and Dusk with overlapping drawer transitions.
- Make basic Velvet free. Keep onion access in Pro. Flip Classic and Thin Minimal are free.
- Validate version 9 backups before applying them, reject invalid types and sizes and keep device-specific state local. Check the Dodo product and business at activation.
- Support signing from environment variables. The public Standard beta still uses a test key.

## 0.9.2 · Flip Classic + bilkul minimal home

- **Flip Classic** — a new HTC Sense-inspired split-flap flip clock with
  big tiles and a weather strip, rebuilt from scratch. It is one of the free
  clock styles: **2 free / 10 with Pro**, counts unchanged.
- **Bilkul minimal home** — clock, date, weather, four favourites and one
  search bar, nothing else; everything else is one swipe/search away.
- Website: every section polished (hero, features, screenshots, themes,
  icons, Free vs Pro, Velvet, download, FAQ and the alternatives pages)
  with consistent spacing, typography, cards and buttons, and rendered
  design previews of Flip Classic and the minimal home (labelled as
  previews, not device captures).
- Unchanged: all 109 themes, 121 wallpapers and 100 icon styles free;
  Pro ₹499 one-time, lifetime (Velvet Browser + 10 clock styles +
  advanced customisation).

## 0.9.1 · Signature Home + Pro payment live

- Sahaj Pro payment is live: ₹499 one-time (lifetime) via Dodo Payments
  license keys (2 devices, deactivate to move phones). Demo-unlock toggle
  removed; daily online re-validation, offline Pro keeps working; license
  key excluded from backup export/import. All 109 themes, 121 wallpapers
  and 100 icon styles stay free; Pro adds Velvet Browser, 10 clock styles
  and advanced customisation.
- Everything from 0.9.0-beta01 below (Signature Home, Studio, Standard
  download) is included.

## 0.9.0-beta01 · Signature Home

- Place four adjustable slots at the bottom and four above the Home controls. Preserve existing assignments and include the new preferences in v8 backups.
- Separate Home, dock and drawer label controls. Organise Settings into ten categories and restore position on return.
- Open 109 themes, 121 wallpapers and 100 icon styles to everyone. Add layered landscapes, folds and orbital artwork.
- Publish the Standard test APK with its SHA-256 and Android emulator captures.

## 0.9.0-alpha01 · Signature Home preview

- Add four optional controls to the Clean Home long-press menu. Existing settings, widget IDs and wallpaper choices remain in place.
- Draw Orbit in the launcher with a static fallback. Use the game rotation vector for tilt where available. Stop motion and release sensors when Home loses focus.
- Add translucent surfaces, a battery and charging indicator and a paged widget stack with a Today card.
- Record additive Home settings in backup format 7. Earlier backups remain readable. No new permissions or runtime libraries.

## Standard beta

- Offer an APK without a notification listener for direct installation. Retain all four panel styles and add Android settings shortcuts.
- Check the signed APK manifest and exercise the Standard panel on Android 13 in CI.

## 0.8.0-beta01 · Studio

- Add nine free themes and wallpapers with separate IDs to preserve existing selections. Refine icon backgrounds and masks.
- Add direct Settings and Panel controls and four drawer motion options. Restore the scroll position after changing a setting.
- Replace the white Home popup with a dark, scrollable menu. Show installed widget providers in Sahaj and remove the three-widget cap.
- Add an optional local notification panel in Normal, Dark, AMOLED and White. Android controls notification access.
- Restore a compact homepage, separate guides and a motion-aware Download button. See [test coverage](TESTING.md) for device limitations.

### v0.7.1
- Merge fix: v0.7.0 dark-minimal + parallel one-handed navigation work
  reconciled — work-profile identity (DrawerLogic/profileSerial, badged
  icons), keypad search matcher, rail sections from displayed names,
  hidden-app filtering, readable glass without blur, emulator gallery
  and 18 linked website pages restored, gold-ribbon identity accents.
  CI compileDebugUnitTestKotlin fixed; 33 unit tests pass.

### v0.7.0
- Darker, more minimal design; dark-red aesthetic wallpapers; smoother
  drawer/search/rail; better clock/home/settings; Velvet .onion via
  Orbot; Free vs Pro showcase; haptic feedback. Free 10/10/10, Pro
  100/112/100 + Velvet Browser.

### v0.6.0
- **Free vs Pro gating:** Free = 10 themes, 10 wallpapers (Signature
  Aurora Mesh + 9 classic), 10 icon styles (Original treatment, all 10
  shapes), 2 clock styles (Flip Clock, Thin Minimal) and core
  customisation (Clean Home, drawer list/grid, alphabet rail, Hinglish
  search, 5 favourites, widgets, live weather scene, labels, accent
  colours, font/icon size, Parents/Senior Mode, focus modes,
  backup/restore, AMOLED wallpaper variant, Screen-resolution wallpaper
  apply, double-tap Search)
- **Pro =** 100 themes, 112 wallpapers (100 classic + 12 Signature), 100
  icon styles (10 shapes × 10 treatments, all-100 picker with previews),
  Velvet Browser (Pro-only; free users see a Pro upsell), 10 clock styles,
  advanced customisation (auto icon-theme matching, 2K/4K/8K wallpaper
  resolution, swipe left/right actions, Floating Glass/Minimal Line
  search bar styles, home layout presets) and Pro modules (Ruko Shield
  working; Train/FormReady/BharatBox/Seller/Security coming)
- **Honest beta:** Pro payment is not live yet — no price, no fake
  purchase flow. The Pro screen has a “Preview Pro (demo unlock for
  testing — payment coming soon)” toggle, default Free, stored only as a
  local flag. Android 8.0+, ~1 MB, 3 permissions; device retest pending

### v0.5.0
- **Live weather scene around the clock:** cloudy = drifting clouds,
  rain = falling streaks, sunny = glowing sun with rays, windy = wind
  streaks + drifting leaves, clear night = stars + real moon phase
  (crescent/half/gibbous/full with bright halo), snow, fog, subtle
  lightning. Weather now also fetches wind speed + day/night from
  Open-Meteo. Settings: effects On/Subtle/Off and a scene preview
  picker. ~30fps cap, ≤60 particles, only while home is visible,
  static in Lite mode — battery rule intact
- **5 favourite apps dock** on Clean Home (glass row above the search
  bar, auto icon theme applies, labels follow label settings);
  long-press a slot or use Settings to change each app; smart defaults
  Phone / Messages / Camera / WhatsApp (else browser) / Chrome (else
  Velvet); show/hide toggle
- **Google label removed** from the search bar — clean pill with search
  glyph + "Search" + mic; new Floating Glass and Minimal Line styles
- **More labels:** drawer/favourite label toggles, label size, colour,
  style (plain/pill/bold), max lines, and a custom greeting label
  under the date
- **4 new clock styles (10 total):** Neon Glow, Serif Elegant, Outline,
  Gradient Pop
- **Home layout presets:** Classic Clean, Clock Top, Minimal Center,
  Dock Focus
- **12 Signature gradient-mesh wallpapers** (112 total), shown first in
  the picker; new default home wallpaper
- Still exactly 3 permissions; unit tests 16/16 (moon phase, weather
  scene mapping, favourite-slot persistence added). Weather scene and
  favourite dock are not yet device-verified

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
