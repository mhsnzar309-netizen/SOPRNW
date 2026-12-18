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
for arch in arm64-v8a amd64; do
  abi=$arch
  if [ "$arch" = amd64 ]; then abi=x86_64; fi
  archive="${XRAY_CACHE:-$build}/$arch.zip"
  if [ ! -f "$archive" ]; then
    curl -fsSL "https://github.com/XTLS/Xray-core/releases/download/v26.11.9/Xray-android-$arch.zip" -o "$archive"
  fi
  digest=edcefc25b9b3195b11e18624c8269a969d6aabc39c6298a9a5ab29de15d46f3b
  if [ "$arch" = amd64 ]; then digest=48c266cdb9660dade968814e2f91d84e6aff534b7c3762ca3e385fb8aa475bd8; fi
  echo "$digest  $archive" | sha256sum -c -
  mkdir -p "$build/lib/$abi"
  unzip -p "$archive" xray > "$build/lib/$abi/libxray.so"
  unzip -p "$archive" LICENSE > "$build/Xray-LICENSE"
done
(cd "$build" && zip -q base.apk lib/*/*.so Xray-LICENSE)
"$tools/zipalign" -f 4 "$build/base.apk" "$build/aligned.apk"
"$tools/apksigner" sign --ks "$ICE_KEY" --ks-pass env:ICE_PASS --out Frostline.apk "$build/aligned.apk"
test "$(stat -c %s Frostline.apk)" -lt 200000000
"$tools/apksigner" verify --print-certs Frostline.apk
ls -l Frostline.apk
