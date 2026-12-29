#!/usr/bin/env bash
# Only use on a fresh emulator or a dedicated, empty test device.
set -euo pipefail
test "${SAHAJ_BENCH_DEVICE:-}" = disposable
pkg=com.itspsr.sahaj
if adb shell pm path "$pkg" | grep -q package:; then
  echo "Benchmark requires an empty test device"; exit 1
fi
tmp=$(mktemp -d)
cleanup() {
  if [[ -e "$tmp/installed" ]]; then adb uninstall "$pkg" || true; fi
  rm -rf "$tmp"
}
trap cleanup EXIT
# Build a separate instrumented copy. No benchmark code in shipping sources.
git archive HEAD | tar -x -C "$tmp"
cd "$tmp"
unset SAHAJ_KEYSTORE SAHAJ_STORE_PASSWORD SAHAJ_KEY_ALIAS SAHAJ_KEY_PASSWORD
python3 - <<'PY'
from pathlib import Path
f=Path('app/src/main/java/com/itspsr/sahaj/MainActivity.kt')
s=f.read_text()
needle='prefetchIcons()\n                handler.postDelayed'
assert s.count(needle)==1
s=s.replace(needle,'''prefetchIcons()
                if (!probeStarted) {
                    probeStarted = true
                    benchmark()
                }
                handler.postDelayed''')
s=s.replace('    companion object {','''
    private var probeStarted = false

    private fun benchmark() {
        root.postOnAnimation {
            root.postOnAnimation {
                reportFullyDrawn()
                android.util.Log.i("SahajBench", "usable_ms=" +
                    (android.os.SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime()))
                val user = android.os.Process.myUserHandle()
                allApps = List(300) { i ->
                    AppEntry(listOf("Camera", "Gallery", "Settings", "Clock", "Google Pay")[i % 5] +
                        " $i", "sample.$i", "Launcher", user)
                }
                openDrawer()
                rebuildRows()
                searchBox.requestFocus()
                val keys = listOf("c","ca","cam","g","gp","p","ph","photo","photo wala","94")
                fun step(n: Int) {
                    if (n == 40) {
                        android.util.Log.i("SahajBench", "complete")
                        return
                    }
                    val t = System.nanoTime()
                    searchBox.setText(keys[n % keys.size])
                    val sync = System.nanoTime() - t
                    val listener = object : android.view.ViewTreeObserver.OnPreDrawListener {
                        override fun onPreDraw(): Boolean {
                            root.viewTreeObserver.removeOnPreDrawListener(this)
                            if (n >= 10) android.util.Log.i("SahajBench",
                                "search_us=" + (sync / 1000) + " predraw_us=" + ((System.nanoTime()-t)/1000))
                            root.postDelayed({ step(n+1) }, 60)
                            return true
                        }
                    }
                    root.viewTreeObserver.addOnPreDrawListener(listener)
                    root.invalidate()
                }
                root.postDelayed({ step(0) }, 900)
            }
        }
    }

    companion object {''')
f.write_text(s)
PY
bash gradlew assembleRelease --console=plain
export BENCH_PASS="$(openssl rand -hex 18)"
keytool -genkeypair -alias bench -keyalg RSA -keystore test.jks -storepass:env BENCH_PASS -keypass:env BENCH_PASS -dname CN=Benchmark -validity 2
"$ANDROID_HOME/build-tools/34.0.0/apksigner" sign --ks test.jks --ks-pass env:BENCH_PASS --out bench.apk app/build/outputs/apk/release/app-release-unsigned.apk
adb install bench.apk
touch installed
adb shell input keyevent 82
for trial in 1 2 3; do
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/.MainActivity"
  pid=$(adb shell pidof -s "$pkg" | tr -d '\r')
  for i in {1..45}; do
    adb logcat -d --pid="$pid" -s SahajBench:I > result
    if grep -q complete result; then break; fi
    sleep 1
  done
  cat result
  grep -q complete result
  cat result >> samples
done
python3 - <<'PY'
import re,statistics
s=open('samples').read()
for name,div,n in [('usable_ms',1,3),('search_us',1000,90),('predraw_us',1000,90)]:
    vals=sorted(int(x)/div for x in re.findall(name+r'=(\d+)',s))
    assert len(vals)==n
    print('BENCH',name,'samples',n,'median_ms',statistics.median(vals),'p95_ms',vals[int(n*.95)])
PY
