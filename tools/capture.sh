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
# Locate buttons from their actual Android accessibility bounds.
tap_label() {
  adb shell uiautomator dump /sdcard/view.xml >/dev/null
  adb pull /sdcard/view.xml /tmp/current.xml
  local coords
  coords=$(python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as ET
nodes=list(ET.parse('/tmp/current.xml').iter('node'))
for el in sorted(nodes,key=lambda e:(e.get('class')!='android.widget.Switch',
        sys.argv[1] not in (e.get('text','').lower(), e.get('content-desc','').lower()))):
    if el.get('resource-id') == sys.argv[1] or el.get('text','').lower().startswith(sys.argv[1]) or el.get('content-desc','').lower().startswith(sys.argv[1]):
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
sleep 7
capture home
# A fresh Android 13 device presents a one-time immersive tutorial.
if grep -q 'android:id/immersive_cling_title' captures/home.xml; then
  tap_label 'android:id/ok'
  capture home
fi
python3 - <<'CHECK'
import xml.etree.ElementTree as ET
nodes = ET.parse('captures/home.xml').iter('node')
labels = [e.get('content-desc','') for e in nodes if 'Long-press to change.' in e.get('content-desc','')]
print('Home row',labels)
assert len(labels)==4 and all('. Dock '+str(i+1) in d for i,d in enumerate(labels))
assert labels[0].startswith('Phone.') and labels[1].startswith(('Messages.','Messaging.'))
assert labels[2].startswith('Velvet Browser.') and labels[3].startswith('Camera.')
CHECK
adb shell input swipe 14 1580 14 480 180
capture drawer
sleep 1
adb shell input keyevent HOME
sleep 2
tap_label "search apps" || adb shell input tap 440 2000
sleep 1
adb shell input text cam
capture search
adb shell input keyevent HOME
sleep 2
adb shell input swipe 14 1580 14 480 180
sleep 2
if tap_label "themes"; then capture themes; fi
# Record live transitions on the same fresh emulator, with no overlays.
adb shell input keyevent HOME
sleep 2
adb shell screenrecord --size 720x1560 --bit-rate 4000000 --time-limit 14 /sdcard/tour.mp4 &
recorder=$!
sleep 3
adb shell input swipe 14 1580 14 480 180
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
adb shell input swipe 14 1580 14 480 180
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
adb shell input swipe 14 1350 14 1350 950
capture menu
grep -q 'Add widget' captures/menu.xml
grep -q 'Settings' captures/menu.xml
tap_label 'add widget'
capture widgets
grep -q 'Choose a widget' captures/widgets.xml
adb shell input keyevent BACK
sleep 1
adb shell input swipe 14 1350 14 1350 950
sleep 1
tap_label 'themes and wallpapers'
capture studio
tap_label 'bloom'
sleep 3
adb shell input keyevent HOME
sleep 3
capture bloom
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml | grep -q 'name="theme_id" value="200"'
adb shell input swipe 14 1350 14 1350 950
sleep 1
tap_label 'panel'
capture panel
grep -q 'Optional access' captures/panel.xml
for mode in dark amoled white normal; do
  tap_label "$mode"
  capture "panel-$mode"
  grep -qi "text=\"$mode\"[^>]*selected=\"true\"" "captures/panel-$mode.xml"
done
adb shell input keyevent BACK
sleep 2
adb shell input swipe 14 1350 14 1350 950
  sleep 1
  tap_label 'settings'
capture settings
tap_label 'home layout'
capture positions
adb shell input keyevent BACK
sleep 1
tap_label 'labels'
capture labels
adb shell input keyevent BACK
sleep 1
tap_label 'motion & effects'
sleep 1
tap_label 'fade'
sleep 1
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml | grep -q 'name="drawer_motion" value="1"'
tap_label 'zoom'
sleep 1
adb shell input keyevent BACK
sleep 1
tap_label 'clock & search'
sleep 1
adb shell input swipe 500 1500 500 1150 560
capture scrolled
# Toggle an actual rebuilding switch below the fold. Confirm it remains visible.
for attempt in 1 2 3; do
  if grep -q 'content-desc="Greeting label' captures/scrolled.xml; then break; fi
  adb shell input swipe 530 1550 530 1060 500
  capture scrolled
done
tap_label 'greeting label'
capture toggled
grep -q 'Greeting label' captures/toggled.xml
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml | grep -q 'name="greeting_on" value="true"'
adb shell input keyevent HOME
sleep 2
adb shell cmd notification allow_listener "$pkg/.PanelListener"
sleep 2
adb shell 'cmd notification post -t "Sahaj test" sample "Local panel check"'
adb shell input swipe 14 1380 14 2020 180
capture inbox
grep -q 'Local panel check' captures/inbox.xml
adb shell cmd notification disallow_listener "$pkg/.PanelListener"
if grep -q "Process: $pkg," captures/crash.txt; then exit 1; fi

# Render every free Studio scene from its persisted wallpaper ID on this clean AVD.
for id in 209 210 211 201 202 203 204 205 206 207 208; do
  adb shell am force-stop "$pkg"
  printf '<map><int name="wallpaper_id" value="%s"/><boolean name="wallpaper_amoled" value="false"/><int name="wallpaper_dim" value="0"/><int name="clock_style" value="1"/></map>\n' "$id" |
    adb shell -T run-as "$pkg" tee shared_prefs/sahaj.xml >/dev/null
  adb shell am start -W -n "$pkg/.MainActivity"
  capture "look-$id"
  grep -q 'Velvet Browser. Dock 3' "captures/look-$id.xml"
done
if grep -q "Process: $pkg," captures/crash.txt; then exit 1; fi

# Exercise a real system widget on the disposable AOSP image.
adb shell input swipe 14 1350 14 1350 950
sleep 1
tap_label 'add widget'
sleep 1
tap_label 'analog clock'
capture bind
if grep -q 'package="com.android.settings"' captures/bind.xml; then
  tap_label 'android:id/button1'
fi
capture hosted
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml | grep -Eq 'name="home_widgets">[0-9]+:1'
adb shell dumpsys appwidget > captures/providers.txt
grep -qi 'analog' captures/providers.txt
if grep -q "Process: $pkg," captures/crash.txt; then exit 1; fi

# Configure Signature through real long presses. The hosted clock remains bound.
for feature in "glass surfaces" "power pill" "orbit scene" "widget stack"; do
  adb shell input swipe 14 1560 14 1560 950
  sleep 1
  tap_label "signature home"
  sleep 1
  tap_label "$feature"
  sleep 1
done
capture signature
grep -q 'Open calendar for' captures/signature.xml
grep -q 'Today.*1 / 2' captures/signature.xml
tap_label 'next widget'
capture widget-page
grep -q 'Widget.*2 / 2' captures/widget-page.xml
tap_label 'previous widget'
# Do not kill the process between the injected tap and SharedPreferences.apply().
capture previous
grep -q 'Today.*1 / 2' captures/previous.xml
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml | grep -q 'name="stack_page" value="0"'
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.MainActivity"
capture signature-restart
grep -q 'Today.*1 / 2' captures/signature-restart.xml
adb shell run-as "$pkg" cat shared_prefs/sahaj.xml > captures/choices.xml
for key in home_orbit power_pill home_stack home_frost; do
  grep -q "name=\"$key\" value=\"true\"" captures/choices.xml
done

# Check actual particle motion in a region clear of the system bars, clock and widgets.
cat > /tmp/CompareOrbit.java <<'JAVA'
import java.io.File;
import javax.imageio.ImageIO;
class CompareOrbit {
  public static void main(String[] args) throws Exception {
    var a = ImageIO.read(new File(args[0]));
    var b = ImageIO.read(new File(args[1]));
    int changes = 0;
    for (int y=1320;y<1550;y++) for(int x=70;x<1010;x++)
      if (a.getRGB(x,y) != b.getRGB(x,y)) changes++;
    System.out.println(args[2] + " changed pixels: " + changes);
    if ("premium".equals(args[2]) ? changes < 50 : changes != 0)
      throw new AssertionError(args[2]);
  }
}
JAVA
for experience in premium lite; do
  adb shell input swipe 14 1350 14 1350 950
  sleep 1
  tap_label 'settings'
  sleep 1
  tap_label "motion & effects"
  sleep 1
  tap_label "$experience"
  sleep 1
  adb shell input keyevent HOME
  sleep 3
  adb exec-out screencap -p > "captures/$experience-a.png"
  sleep 1
  adb exec-out screencap -p > "captures/$experience-b.png"
  java /tmp/CompareOrbit.java "captures/$experience-a.png" "captures/$experience-b.png" "$experience"
done
adb shell dumpsys battery set level 62
adb shell dumpsys battery set status 2
capture charging
adb shell dumpsys battery reset
grep -q 'Charging.*62%' captures/charging.xml

# The Standard package has only local shortcuts and must never register a listener.
adb install -r app/build/outputs/apk/standard/app-standard.apk
adb shell am start -W -n "$pkg/.MainActivity"
capture standard-home
tap_label 'velvet browser. dock 3'
sleep 3
adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity|ResumedActivity' > captures/resumed.txt
grep -q 'VelvetActivity' captures/resumed.txt
adb shell input keyevent HOME
sleep 2
adb shell input swipe 14 1350 14 1350 950
sleep 1
tap_label 'panel'
capture standard-panel
grep -q 'Standard edition does not read notifications' captures/standard-panel.xml
grep -q 'Bluetooth' captures/standard-panel.xml
if grep -q 'Manage notification access' captures/standard-panel.xml; then exit 1; fi
adb shell dumpsys package "$pkg" > captures/standard-package.txt
if grep -qi 'PanelListener' captures/standard-package.txt; then exit 1; fi
if grep -q "Process: $pkg," captures/crash.txt; then exit 1; fi
