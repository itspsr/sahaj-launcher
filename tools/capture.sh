#!/usr/bin/env bash
# Run only on a fresh, disposable Android emulator.
set -euo pipefail
[[ "$(adb get-serialno)" == emulator-* ]] || exit 1
mkdir -p captures
pkg=com.itspsr.sahaj
adb shell wm size 1080x2340
adb shell wm density 400
adb shell input keyevent 82
adb shell settings put secure show_ime_with_hard_keyboard 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity "$pkg/.MainActivity"
adb shell am start -W -n "$pkg/.MainActivity"
capture() {
  sleep 2
  adb exec-out screencap -p > "captures/$1.png"
  adb shell uiautomator dump /sdcard/view.xml >/dev/null && adb pull /sdcard/view.xml "captures/$1.xml" || true
  adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' || true
  adb logcat -b crash -d > captures/crash.txt
}
sleep 7
capture home
adb shell input swipe 520 1580 520 480 180
capture drawer
sleep 1
# Locate buttons from their actual Android accessibility bounds.
tap_label() {
  adb shell uiautomator dump /sdcard/view.xml >/dev/null
  adb pull /sdcard/view.xml /tmp/current.xml
  local coords
  coords=$(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as ET
for el in ET.parse('/tmp/current.xml').iter('node'):
    if el.get('text','').lower().startswith(sys.argv[1]) or el.get('content-desc','').lower().startswith(sys.argv[1]):
        x,y,r,b = map(int,re.findall(r'\d+',el.get('bounds')))
        print((x+r)//2,(y+b)//2)
        break
else:
    sys.exit(1)
PY
  ) || return 1
  if [[ "$1" == "search apps" ]]; then search_position=$coords; fi
  adb shell input tap $coords
}
adb shell input keyevent HOME
sleep 2
tap_label "search apps" || adb shell input tap 440 2000
sleep 1
adb shell input text cam
capture search
adb shell input keyevent HOME
sleep 2
adb shell input swipe 520 1580 520 480 180
sleep 2
if tap_label "themes"; then capture themes; fi
# Record live transitions on the same fresh emulator, with no overlays.
adb shell input keyevent HOME
sleep 2
adb shell screenrecord --size 720x1560 --bit-rate 4000000 --time-limit 14 /sdcard/tour.mp4 &
recorder=$!
sleep 3
adb shell input swipe 520 1580 520 480 180
sleep 3
adb shell input keyevent HOME
sleep 2
adb shell input tap ${search_position:-440 2010}
sleep 1
for key in c a m; do
  adb shell input text "$key"
  sleep .4
done
sleep 2
adb shell input keyevent HOME
if wait "$recorder"; then adb pull /sdcard/tour.mp4 captures/; fi

# Exercise the grid using the debug build's normal saved setting.
adb shell am force-stop "$pkg"
adb shell run-as "$pkg" mkdir -p shared_prefs
printf '%s\n' '<map><boolean name="grid" value="true" /></map>' |
  adb shell -T run-as "$pkg" tee shared_prefs/sahaj.xml >/dev/null
adb shell am start -W -n "$pkg/.MainActivity"
sleep 3
adb shell input swipe 520 1580 520 480 180
capture grid

# Fail if the actual Camera search regresses.
for view in search; do
  grep -qi 'text="Camera"' "captures/$view.xml" || {
    echo "Missing Camera in $view"
    exit 1
  }
done
grep -q 'class="android.widget.ListView"' captures/drawer.xml
grep -q 'class="android.widget.GridView"' captures/grid.xml

adb shell input keyevent HOME
sleep 2
adb shell input swipe 540 1350 540 1350 950
capture menu
grep -q 'Add widget' captures/menu.xml
grep -q 'Settings' captures/menu.xml
tap_label 'themes and wallpapers'
capture studio
tap_label 'bloom'
sleep 3
adb shell input keyevent HOME
capture bloom
tap_label 'panel'
capture panel
grep -q 'Optional access' captures/panel.xml
for mode in dark amoled white normal; do
  tap_label "$mode"
  capture "panel-$mode"
done
adb shell input keyevent BACK
sleep 2
tap_label 'settings'
capture settings
tap_label 'zoom'
sleep 1
adb shell input swipe 500 1760 500 510 540
capture scrolled
adb shell input keyevent HOME
sleep 2
adb shell cmd notification allow_listener "$pkg/.PanelListener"
sleep 2
adb shell cmd notification post -t "Sahaj test" sample "Local panel check"
adb shell input swipe 540 1110 540 1720 180
capture inbox
grep -q 'Local panel check' captures/inbox.xml
adb shell cmd notification disallow_listener "$pkg/.PanelListener"
if grep -q "Process: $pkg," captures/crash.txt; then exit 1; fi
