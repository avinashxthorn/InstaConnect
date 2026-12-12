#!/usr/bin/env bash
set -eu
apk="${1:-InstaConnect.apk}"
adb install -r "$apk"
adb shell am start -W -n in.avi.instaconnect/.Main
sleep 3
adb shell dumpsys activity activities > /tmp/activities.txt
grep -E '(topResumedActivity|mResumedActivity).*in.avi.instaconnect/.Main' /tmp/activities.txt
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w in.avi.instaconnect.test/in.avi.instaconnect.LaunchCheck | tee /tmp/result.txt
grep -q 'launchCheck=passed' /tmp/result.txt
echo "Verified unpaired startup on Android"
