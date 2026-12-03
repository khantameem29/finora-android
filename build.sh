#!/usr/bin/env bash
# Builds the Finora APK with the Android SDK command-line tools (no Gradle).
# Works on Windows (Git Bash), macOS and Linux. Requires: ANDROID_HOME set, build-tools 36.x, platform android-36, JDK 17+.
# Usage: KS=path/to/keystore KS_PASS=secret KS_ALIAS=alias ./build.sh
set -euo pipefail
BT="$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -1)"
JAR="$ANDROID_HOME/platforms/android-36/android.jar"
# Tool names differ on Windows (d8.bat, apksigner.bat, aapt2.exe): find whichever exists.
t() { for e in "" .exe .bat; do [ -e "$BT/$1$e" ] && { echo "$BT/$1$e"; return; }; done; echo "missing build tool: $1" >&2; exit 1; }
AAPT2=$(t aapt2); AAPT=$(t aapt); D8=$(t d8); ZIPALIGN=$(t zipalign); APKSIGNER=$(t apksigner)
rm -rf build; mkdir -p build/gen build/classes build/dex
"$AAPT2" compile --dir res -o build/res.zip
"$AAPT2" link -I "$JAR" --manifest AndroidManifest.xml -o build/base.apk --java build/gen build/res.zip
javac -Xlint:-options -source 11 -target 11 -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$D8" --release --min-api 24 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk && (cd build/dex && "$AAPT" add ../unsigned.apk classes.dex)
"$ZIPALIGN" -f -p 4 build/unsigned.apk build/aligned.apk
"$APKSIGNER" sign --ks "$KS" --ks-pass "pass:$KS_PASS" --ks-key-alias "$KS_ALIAS" --out apk/Finora.apk build/aligned.apk
