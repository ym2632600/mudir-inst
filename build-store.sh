#!/bin/bash
# بناء نسخة المتجر: نفس الكود، بمانيفست مسموح في Google Play وtargetSdk 34.
# المفتاح هنا للاختبار المحلي؛ الرفع لـPlay محتاج مفتاح رفع خاص بصاحب الحساب.
set -e
SDK=${ANDROID_HOME:-$HOME/android-sdk}
BT=$SDK/build-tools/34.0.0
AJ=$SDK/platforms/android-34/android.jar
cd "$(dirname "$0")"
rm -rf out-store build-store
mkdir -p out-store build-store/gen build-store/classes build-store/dex
$BT/aapt2 compile --dir res -o build-store/res.zip
$BT/aapt2 link -o out-store/base.apk -I "$AJ" \
  --manifest AndroidManifest.store.xml -R build-store/res.zip \
  --java build-store/gen -A assets \
  --min-sdk-version 26 --target-sdk-version 34 --auto-add-overlay
find src build-store/gen -name '*.java' > build-store/sources.txt
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -cp "$AJ" \
  -d build-store/classes @build-store/sources.txt 2>build-store/javac.log \
  || { echo "JAVAC FAILED"; grep -v warning build-store/javac.log | head -40; exit 1; }
$BT/d8 --lib "$AJ" --min-api 26 --output build-store/dex $(find build-store/classes -name '*.class')
cd out-store && cp base.apk unsigned.apk && (cd ../build-store/dex && zip -q ../../out-store/unsigned.apk classes.dex) && cd ..
$BT/zipalign -f 4 out-store/unsigned.apk out-store/aligned.apk

KS=build-store/debug.keystore
KS_PASS=${DEBUG_KEYSTORE_PASS:-android}
KS_ALIAS=${DEBUG_KEYSTORE_ALIAS:-androiddebugkey}
if [ -n "$DEBUG_KEYSTORE_B64" ]; then
  printf '%s' "$DEBUG_KEYSTORE_B64" | base64 -d > "$KS"
else
  keytool -genkeypair -v -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
  KS_PASS=android
  KS_ALIAS=androiddebugkey
fi
$BT/apksigner sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --ks-key-alias "$KS_ALIAS" --out out-store/mudir-inst-store.apk out-store/aligned.apk
$BT/apksigner verify --print-certs out-store/mudir-inst-store.apk | head -3
$BT/aapt2 dump badging out-store/mudir-inst-store.apk | head -3
$BT/aapt2 dump permissions out-store/mudir-inst-store.apk | head -20
ls -la out-store/mudir-inst-store.apk
