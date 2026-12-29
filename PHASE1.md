# Phase 1 · Foundation review

Sahaj 1.0.0-alpha01 targets Android 16 and supports Android 8.0 and later.
This is a source preview. A production signing key was not used.

## Automated results

[Before changes](https://github.com/itspsr/sahaj-launcher/actions/runs/52583801722) · [Build and tests](https://github.com/itspsr/sahaj-launcher/actions/runs/52587055386) · [Emulator checks](https://github.com/itspsr/sahaj-launcher/actions/runs/52587055259)

Debug and release builds passed with 35 JVM tests. The minified release signed with a disposable CI key was 138,128 bytes, below the 3 MB limit.

Android 13 and 16 emulator checks passed for the weather opt-in prompt, list and grid, Camera lookup, query retention after resizing, Back to Home and tablet-sized Home. The Android 16 release probe measured 3,107 ms median startup, 6.80 ms median search callback and 16.84 ms median pre-draw (39.65 ms p95). No Android 16 baseline was taken.

| Android 13 emulator, release probe | Original median / p95 | Phase 1 median / p95 |
| --- | ---: | ---: |
| Process start to home callback | 2,114 / 2,499 ms | 2,192 / 2,514 ms |
| Search callback, 300 entries | 7.73 / 40.27 ms | 6.07 / 31.56 ms |
| Input to pre-draw, 300 entries | 16.57 / 50.39 ms | 19.06 / 51.22 ms |

On Android 13, synchronous search time fell, while median startup and pre-draw times rose. Cold start exceeded 500 ms and search pre-draw exceeded 50 ms at p95. The physical performance targets remain open.

These measurements are from different shared CI runners. They cannot establish a speedup or a physical phone result. The original run used the existing SDK 34 app plus the probe. The new run includes the SDK and build tool upgrades.

### Reproduce

1. Use an empty, dedicated emulator with ADB, JDK 17, Android SDK 36 and Build Tools 34 (probe signing) and 35 (build). Keep any personal launcher installation on a different device.
2. From the committed checkout run `SAHAJ_BENCH_DEVICE=disposable bash tools/measure.sh`. The script builds a temporary copy of HEAD with timing hooks, signs with a disposable key and removes its installation on exit. It refuses to replace an existing install.
3. Compare the three force-stopped launches and 90 timed edits in the BENCH lines. Each launch skips ten warm-up edits. Start time ends two animation callbacks after app data is bound. Search uses setText with 300 synthetic labels, measures synchronous work and waits for pre-draw. These proxies exclude keyboard dispatch and final display latency. With three launches the reported p95 is the slowest launch.
4. For the physical test use an uninstrumented release on a 4 GB phone, record model, build, battery and refresh rate. Force-stop and launch with ADB, trace process creation through the first interactive home frame in Perfetto. With 300 real apps, capture one key event through the corresponding presented results frame. Record median, p95 and maximum. Check at least ten drawer opens and alphabet sweeps per supported refresh rate in FrameTimeline.

## Physical acceptance

All physical checks remain **untested**. Record Pass, Fail or Untested per device and attach traces before making performance claims.

| Check | Samsung | Xiaomi | Vivo/Oppo | Pixel |
| --- | --- | --- | --- | --- |
| Upgrade with matching key, restore v6 backup, check folders, order, hidden apps, work profile and renamed apps | Untested | Untested | Untested | Untested |
| Decline optional prompts, set Home, switch back and reboot | Untested | Untested | Untested | Untested |
| Rotate with query, keyboard, scrolled grid and pending widget picker | Untested | Untested | Untested | Untested |
| Fold and unfold, check hinge clearance, split screen, tablet, cutout and three-button navigation | Untested | Untested | Untested | Untested |
| Cancel predictive Back halfway, then commit, clear search and close drawer | Untested | Untested | Untested | Untested |
| Change clock, favourite, focus and theme, verify unrelated state stays intact | Untested | Untested | Untested | Untested |
| 4 GB release, cold home under 500 ms and 300-app search under 50 ms | Untested | Untested | Untested | Untested |
| Zero dropped drawer and rail frames at 60, 90 and 120 Hz | Untested | Untested | Untested | Untested |
| Check idle network and battery traces for polling and wake locks | Untested | Untested | Untested | Untested |

Wide layouts use window dimensions. Physical hinge geometry and OEM-specific fold behaviour remain unverified. No runtime library or new permission was added.
