#!/bin/sh
# Ubuntu: apt install default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
set -e
cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out; mkdir -p out/gen out/cls
python3 assets.py
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -I $J -F out/a.apk -0 arsc -0 wav
javac -nowarn -source 8 -target 8 -bootclasspath $J -d out/cls $(find src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex >/dev/null)
zipalign -f -p 4 out/a.apk out/b.apk
# Signing: set KEYSTORE and KS_PASS to your own key (alias "snake"). Never commit either one.
if [ -z "$KEYSTORE" ]; then
  KEYSTORE=out/test.keystore; KS_PASS=testing123; export KS_PASS
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -alias snake -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Test"
fi
export KS_PASS
apksigner sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out Dumb-Bricks.apk out/b.apk
apksigner verify --verbose Dumb-Bricks.apk
