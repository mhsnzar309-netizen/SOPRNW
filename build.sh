#!/usr/bin/env bash
set -eu
tools="$ANDROID_HOME/build-tools/36.0.0"
sdk="$ANDROID_HOME/platforms/android-36/android.jar"
build=$(mktemp -d)
mkdir "$build/classes"
"$tools/aapt2" compile --dir android/res -o "$build/res.zip"
"$tools/aapt2" link -I "$sdk" --manifest android/AndroidManifest.xml --java "$build" -o "$build/base.apk" "$build/res.zip"
javac --release 8 -encoding UTF-8 -cp "$sdk" -d "$build/classes" core/*.java android/*.java "$build/com/soprnw/ice/R.java"
"$tools/d8" --lib "$sdk" --min-api 26 --release --output "$build" "$build"/classes/ice/*.class "$build"/classes/com/soprnw/ice/*.class
zip -jq "$build/base.apk" "$build/classes.dex"
"$tools/zipalign" -f 4 "$build/base.apk" "$build/aligned.apk"
"$tools/apksigner" sign --ks "$ICE_KEY" --ks-pass env:ICE_PASS --out Frostline.apk "$build/aligned.apk"
test "$(stat -c %s Frostline.apk)" -lt 200000000
"$tools/apksigner" verify --print-certs Frostline.apk
ls -l Frostline.apk
