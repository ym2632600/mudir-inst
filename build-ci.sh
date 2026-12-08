#!/bin/bash
# بناء على GitHub Actions: APK موقّع بمفتاح debug عشان يتثبت على الموبايل مباشرة.
# المفتاح بيتولّد جوه الـrunner كل مرة (مش متخزّن في المستودع)، فالتوقيع ثابت على مستوى
# التشغيلة الواحدة بس: أي نسخة جديدة لازم تتثبت فوق القديمة بنفس المفتاح، ولو المفتاح اتغير
# لازم تشيل التطبيق الأول. التطبيق الرسمي متوقّع بمفتاح تاني، فالتثبيت فوقه مش هيشتغل.
set -e
SDK=${ANDROID_HOME:-$HOME/android-sdk}
BT=$SDK/build-tools/34.0.0
AJ=$SDK/platforms/android-34/android.jar
cd "$(dirname "$0")"
rm -rf out build; mkdir -p out build/gen build/classes build/dex
$BT/aapt2 compile --dir app/res -o build/res.zip 2>/dev/null || $BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o out/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip --java build/gen -A assets --min-sdk-version 26 --target-sdk-version 33 --auto-add-overlay
find src build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -cp "$AJ" -d build/classes @build/sources.txt
$BT/d8 --lib "$AJ" --min-api 26 --output build/dex $(find build/classes -name '*.class')
cd out && cp base.apk unsigned.apk && (cd ../build/dex && zip -q ../../out/unsigned.apk classes.dex) && cd ..
$BT/zipalign -f 4 out/unsigned.apk out/aligned.apk

KS=build/debug.keystore
KS_PASS=${DEBUG_KEYSTORE_PASS:-android}
KS_ALIAS=${DEBUG_KEYSTORE_ALIAS:-androiddebugkey}
if [ -n "$DEBUG_KEYSTORE_B64" ]; then
  # مفتاح ثابت من سيكرت المستودع: كل بناء بيوقّع بنفس المفتاح، فالنسخة الجديدة بتتثبت فوق القديمة.
  printf '%s' "$DEBUG_KEYSTORE_B64" | base64 -d > "$KS"
  echo "signing with repository keystore"
else
  # مفتاح جديد كل تشغيلة: التثبيت فوق نسخة قديمة من CI محتاج تشيل التطبيق الأول.
  keytool -genkeypair -v -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
  KS_PASS=android
  KS_ALIAS=androiddebugkey
  echo "signing with a per-run keystore"
fi
$BT/apksigner sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --ks-key-alias "$KS_ALIAS" --out out/mudir-inst-debug.apk out/aligned.apk
$BT/apksigner verify --print-certs out/mudir-inst-debug.apk | head -3
$BT/aapt2 dump badging out/mudir-inst-debug.apk | head -2
ls -la out/mudir-inst-debug.apk
