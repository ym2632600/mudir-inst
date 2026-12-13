#!/bin/bash
# يفتح التطبيق على المحاكي ويصوّر كل تبويب بحجم شاشة حقيقي.
set -e
mkdir -p shots
PKG=com.abdullah.mudirinst

adb root || true
adb install -r out/mudir-inst-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
adb shell input keyevent 82 || true

adb shell am start -n $PKG/.MainActivity
sleep 8
adb exec-out screencap -p > shots/00-home.png

W=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | head -1 | cut -dx -f1 | tr -d '\r')
H=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | head -1 | cut -dx -f2 | tr -d '\r')
D=$(adb shell wm density | grep -o '[0-9]*' | head -1 | tr -d '\r')
echo "screen ${W}x${H} @ ${D}dpi"

# الشريط السفلي: خمس خانات متساوية. الترتيب من اليمين للشمال (RTL)،
# فالشخبطة على أقصى الشمال = آخر تبويب، والاسم لازم يطابق اللي انفتح فعلًا.
DPX=$(( D ))
Y=$(( H - 70 * DPX / 160 ))
NAMES=(settings log access perms home)
for col in 0 1 2 3 4; do
  X=$(( (col * W + W / 2) / 5 ))
  adb shell input tap $X $Y
  sleep 3
  adb exec-out screencap -p > shots/tab-$((4-col))-${NAMES[$col]}.png
done

# ارجع للرئيسية ومرّر لتحت
adb shell input tap $(( W / 10 )) $Y
sleep 2
adb shell input swipe $(( W / 2 )) $(( H * 7 / 10 )) $(( W / 2 )) $(( H * 3 / 10 )) 400
sleep 2
adb exec-out screencap -p > shots/06-home-scrolled.png

# القائمة الجانبية/شاشات ثانية لو موجودة: شاشة الربط
adb shell am start -n $PKG/.PairActivity || true
sleep 3
adb exec-out screencap -p > shots/07-pair.png
adb shell am start -n $PKG/.BackendActivity || true
sleep 3
adb exec-out screencap -p > shots/08-backend.png
adb shell am start -n $PKG/.DevicesActivity || true
sleep 3
adb exec-out screencap -p > shots/09-devices.png
adb shell am start -n $PKG/.CheckActivity || true
sleep 4
adb exec-out screencap -p > shots/10-check.png
adb shell am start -n $PKG/.AppsActivity || true
sleep 4
adb exec-out screencap -p > shots/apps.png
# حقل البحث في التركيز: ده الوقت اللي الزجاج بيتحكم فيه
adb shell input tap $(( W / 2 )) $(( H / 4 ))
# استنى الكيبورد يفتح فعلًا بدل ما نعتمد على وقت ثابت
for i in 1 2 3 4 5 6 7 8 9 10; do
  adb shell dumpsys input_method | grep -q "mInputShown=true" && break
  sleep 1
done
adb shell input text "chr"
sleep 4
adb exec-out screencap -p > shots/apps-search-focused.png

adb shell am start -n $PKG/.MainActivity
sleep 3
adb exec-out screencap -p > shots/12-home-again.png
ls -la shots
