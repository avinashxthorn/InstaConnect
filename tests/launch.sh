#!/usr/bin/env bash
set -eu
apk="${1:-InstaConnect.apk}"
adb install -r "$apk"
adb shell am start -W -n in.avi.instaconnect/.Main
sleep 3
adb shell dumpsys activity activities > /tmp/activities.txt
grep -E '(topResumedActivity|mResumedActivity).*in.avi.instaconnect/.Main' /tmp/activities.txt
adb shell uiautomator dump /sdcard/launch.xml
adb exec-out cat /sdcard/launch.xml > /tmp/launch.xml
grep -q 'Pair this phone' /tmp/launch.xml
grep -q 'Connect securely' /tmp/launch.xml
echo "Verified unpaired startup on Android"
