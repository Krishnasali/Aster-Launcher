#!/usr/bin/env bash
set -euo pipefail
mkdir -p screens
trap 'adb logcat -d -s AndroidRuntime:E > screens/crash.txt || true' EXIT
pkg=dev.krishnasali.aster
adb install -r dist/*.apk
adb shell am start -W -n "$pkg/.MainActivity"
sleep 3
shot() {
    adb exec-out screencap -p > "screens/$1.png"
}
wait_for() {
    for i in {1..5}; do
        adb shell uiautomator dump /sdcard/aster.xml >/dev/null || continue
        adb exec-out cat /sdcard/aster.xml >screens/latest.xml
        if grep -Fq "=\"$1\"" screens/latest.xml; then return; fi
        sleep 1
    done
    echo "Missing control $1"
    cat screens/latest.xml
    exit 1
}
tap() {
    wait_for "$1"
    read -r x y < <(node ci/center.js "$1")
    adb shell input tap "$x" "$y"
    sleep 1
}
wait_for "Everyday"
shot home
tap Focus
tap "Start 25 min"
wait_for "End session"
shot focus
tap "End session"
tap Everyday
tap "All apps"
wait_for "Close"
shot apps
tap Close
tap Customize
wait_for "Set as home app"
shot customize
tap Glacier
tap Close
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.MainActivity"
wait_for "Everyday"
shot glacier
tap "Search apps"
adb shell input text settings
wait_for "Settings"
adb shell input keyevent 66
sleep 2
adb shell dumpsys window | grep -i "mCurrentFocus.*settings"
adb shell cmd package set-home-activity --user 0 "$pkg/.MainActivity"
adb shell input keyevent KEYCODE_HOME
wait_for "Everyday"
tap Customize
wait_for "Change home app"
tap "Change home app"
sleep 1
shot chooser
echo "Home, focus, customization, search, launch and default app checks completed."
