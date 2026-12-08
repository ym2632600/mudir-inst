package com.abdullah.mudirinst;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class UiService extends AccessibilityService {
    static volatile UiService inst;

    @Override // android.accessibilityservice.AccessibilityService
    public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onInterrupt() {
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected void onServiceConnected() {
        inst = this;
    }

    @Override // android.app.Service
    public boolean onUnbind(Intent intent) {
        inst = null;
        UiSess.end("خدمة الوصول اتفصلت");
        return super.onUnbind(intent);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean enabled() {
        return inst != null;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean planTap(String str, boolean z) {
        UiService uiService = inst;
        if (uiService == null) {
            return false;
        }
        try {
            AccessibilityNodeInfo rootInActiveWindow = uiService.getRootInActiveWindow();
            if (rootInActiveWindow == null) {
                return false;
            }
            AccessibilityNodeInfo findExact = z ? uiService.findExact(rootInActiveWindow, str) : uiService.byMatch(rootInActiveWindow, str, null, null);
            if (findExact != null) {
                return uiService.tapNode(findExact);
            }
            return false;
        } catch (Exception unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean planTapSend() {
        AccessibilityNodeInfo rootInActiveWindow = null;
        UiService uiService = inst;
        if (uiService == null) {
            return false;
        }
        try {
            rootInActiveWindow = uiService.getRootInActiveWindow();
        } catch (Exception unused) {
        }
        if (rootInActiveWindow == null) {
            return false;
        }
        for (AccessibilityNodeInfo accessibilityNodeInfo : uiService.nodes(rootInActiveWindow)) {
            if (accessibilityNodeInfo.isVisibleToUser() && !sensitive(accessibilityNodeInfo)) {
                CharSequence contentDescription = accessibilityNodeInfo.getContentDescription();
                String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
                String str = "";
                String lowerCase = contentDescription == null ? "" : contentDescription.toString().toLowerCase(Locale.ROOT);
                if (viewIdResourceName != null) {
                    str = viewIdResourceName.toLowerCase(Locale.ROOT);
                }
                if (lowerCase.contains("send") || lowerCase.contains("إرسال") || str.endsWith("/send") || str.endsWith("_send") || str.equals("send")) {
                    try {
                        return uiService.tapNode(accessibilityNodeInfo);
                    } catch (Exception e) {
                        return false;
                    }
                }
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean planType(String str) {
        AccessibilityNodeInfo rootInActiveWindow = null;
        UiService uiService = inst;
        if (uiService == null) {
            return false;
        }
        try {
            rootInActiveWindow = uiService.getRootInActiveWindow();
        } catch (Exception unused) {
        }
        if (rootInActiveWindow == null) {
            return false;
        }
        for (AccessibilityNodeInfo accessibilityNodeInfo : uiService.nodes(rootInActiveWindow)) {
            if (accessibilityNodeInfo.isEditable() && accessibilityNodeInfo.isVisibleToUser() && !sensitive(accessibilityNodeInfo)) {
                Bundle bundle = new Bundle();
                bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", str);
                accessibilityNodeInfo.performAction(1);
                return accessibilityNodeInfo.performAction(2097152, bundle);
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Code restructure failed: missing block: B:28:0x005f, code lost:
    
        if (r5.length() <= 0) goto L55;
     */
    /* JADX WARN: Code restructure failed: missing block: B:31:0x0065, code lost:
    
        if (r5.length() >= 40) goto L56;
     */
    /* JADX WARN: Code restructure failed: missing block: B:33:0x0067, code lost:
    
        r4.add(r5.toString());
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static java.lang.String planTexts() {
        UiService uiService = inst;
        if (uiService == null) {
            return "";
        }
        try {
            AccessibilityNodeInfo root = uiService.getRootInActiveWindow();
            if (root == null) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (AccessibilityNodeInfo node : uiService.nodes(root)) {
                CharSequence text = node.getText();
                if (text == null || text.length() == 0 || sensitive(node)) {
                    continue;
                }
                String value = text.toString().trim();
                if (value.isEmpty()) {
                    continue;
                }
                if (sb.length() + value.length() > 500) {
                    break;
                }
                sb.append(value).append(" | ");
            }
            return String.valueOf(root.getPackageName()) + ": " + sb;
        } catch (Exception e) {
            return "";
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean planScreenHas(String str) {
        AccessibilityNodeInfo rootInActiveWindow = null;
        CharSequence text;
        UiService uiService = inst;
        if (uiService == null) {
            return false;
        }
        try {
            rootInActiveWindow = uiService.getRootInActiveWindow();
        } catch (Exception unused) {
        }
        if (rootInActiveWindow == null) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        for (AccessibilityNodeInfo accessibilityNodeInfo : uiService.nodes(rootInActiveWindow)) {
            if (!sensitive(accessibilityNodeInfo) && (text = accessibilityNodeInfo.getText()) != null && text.toString().toLowerCase().contains(lowerCase)) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static String foregroundPkg() {
        UiService uiService = inst;
        if (uiService == null) {
            return null;
        }
        try {
            AccessibilityNodeInfo rootInActiveWindow = uiService.getRootInActiveWindow();
            if (rootInActiveWindow != null && rootInActiveWindow.getPackageName() != null) {
                return rootInActiveWindow.getPackageName().toString();
            }
        } catch (Exception unused) {
        }
        return null;
    }

    private AccessibilityNodeInfo guardedRoot() throws Exception {
        if (!UiSess.active()) {
            throw new IllegalStateException("no_active_session");
        }
        String str = UiSess.pkg;
        if (Policy.blockedReason(str) != null) {
            throw new IllegalStateException("blocked_category");
        }
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        if (rootInActiveWindow == null) {
            throw new IllegalStateException("screen_not_available");
        }
        if (!str.contentEquals(rootInActiveWindow.getPackageName() == null ? "" : rootInActiveWindow.getPackageName())) {
            throw new IllegalStateException("not_in_approved_app");
        }
        UiSess.touch();
        return rootInActiveWindow;
    }

    private static boolean sensitive(AccessibilityNodeInfo accessibilityNodeInfo) {
        if (accessibilityNodeInfo.isPassword()) {
            return true;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(accessibilityNodeInfo.getViewIdResourceName() == null ? "" : accessibilityNodeInfo.getViewIdResourceName());
        sb.append(" ");
        sb.append((Object) (accessibilityNodeInfo.getHintText() != null ? accessibilityNodeInfo.getHintText() : ""));
        return sb.toString().toLowerCase(Locale.US).matches(".*(pass|pwd|cvv|cvc|otp|\\bpin\\b|card.?num).*");
    }

    private void walk(AccessibilityNodeInfo accessibilityNodeInfo, List<AccessibilityNodeInfo> list, int i) {
        if (accessibilityNodeInfo == null || list.size() >= 400 || i > 40) {
            return;
        }
        if (accessibilityNodeInfo.isVisibleToUser()) {
            list.add(accessibilityNodeInfo);
        }
        for (int i2 = 0; i2 < accessibilityNodeInfo.getChildCount(); i2++) {
            walk(accessibilityNodeInfo.getChild(i2), list, i + 1);
        }
    }

    private List<AccessibilityNodeInfo> nodes(AccessibilityNodeInfo accessibilityNodeInfo) {
        ArrayList arrayList = new ArrayList();
        walk(accessibilityNodeInfo, arrayList, 0);
        return arrayList;
    }

    JSONObject read() throws Exception {
        List<AccessibilityNodeInfo> nodes = nodes(guardedRoot());
        JSONArray jSONArray = new JSONArray();
        StringBuilder sb = new StringBuilder();
        Rect rect = new Rect();
        for (int i = 0; i < nodes.size(); i++) {
            AccessibilityNodeInfo accessibilityNodeInfo = nodes.get(i);
            String str = "";
            String charSequence = accessibilityNodeInfo.getText() == null ? "" : accessibilityNodeInfo.getText().toString();
            String charSequence2 = accessibilityNodeInfo.getContentDescription() == null ? "" : accessibilityNodeInfo.getContentDescription().toString();
            boolean sensitive = sensitive(accessibilityNodeInfo);
            if (sensitive) {
                charSequence2 = "";
            } else {
                str = charSequence;
            }
            if (!str.isEmpty() || !charSequence2.isEmpty() || accessibilityNodeInfo.isClickable() || accessibilityNodeInfo.isEditable() || accessibilityNodeInfo.isScrollable() || accessibilityNodeInfo.isCheckable()) {
                accessibilityNodeInfo.getBoundsInScreen(rect);
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("ref", "u" + i);
                String valueOf = String.valueOf(accessibilityNodeInfo.getClassName());
                jSONObject.put("cls", valueOf.substring(valueOf.lastIndexOf(46) + 1));
                if (!str.isEmpty()) {
                    jSONObject.put("text", str.length() > 200 ? str.substring(0, 200) : str);
                }
                if (!charSequence2.isEmpty()) {
                    if (charSequence2.length() > 120) {
                        charSequence2 = charSequence2.substring(0, 120);
                    }
                    jSONObject.put("desc", charSequence2);
                }
                if (accessibilityNodeInfo.getViewIdResourceName() != null) {
                    String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
                    jSONObject.put("id", viewIdResourceName.substring(viewIdResourceName.indexOf(47) + 1));
                }
                if (accessibilityNodeInfo.isClickable()) {
                    jSONObject.put("clickable", true);
                }
                if (accessibilityNodeInfo.isEditable()) {
                    jSONObject.put("editable", true);
                }
                if (accessibilityNodeInfo.isScrollable()) {
                    jSONObject.put("scrollable", true);
                }
                if (accessibilityNodeInfo.isCheckable()) {
                    jSONObject.put("checked", accessibilityNodeInfo.isChecked());
                }
                if (sensitive) {
                    jSONObject.put("secret", true);
                }
                jSONObject.put("bounds", rect.left + "," + rect.top + "," + rect.right + "," + rect.bottom);
                jSONArray.put(jSONObject);
                if (!str.isEmpty() && sb.length() < 20000) {
                    sb.append(str);
                    sb.append('\n');
                }
            }
        }
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put("package", UiSess.pkg);
        jSONObject2.put("elements", jSONArray);
        jSONObject2.put("text", sb.toString());
        return jSONObject2;
    }

    private AccessibilityNodeInfo byRef(AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        try {
            int parseInt = Integer.parseInt(str.replaceAll("[^0-9]", ""));
            List<AccessibilityNodeInfo> nodes = nodes(accessibilityNodeInfo);
            if (parseInt < 0 || parseInt >= nodes.size()) {
                return null;
            }
            return nodes.get(parseInt);
        } catch (Exception unused) {
            return null;
        }
    }

    private AccessibilityNodeInfo byText(AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        for (AccessibilityNodeInfo accessibilityNodeInfo2 : accessibilityNodeInfo.findAccessibilityNodeInfosByText(str)) {
            if (accessibilityNodeInfo2.isVisibleToUser() && !sensitive(accessibilityNodeInfo2)) {
                return accessibilityNodeInfo2;
            }
        }
        return null;
    }

    private AccessibilityNodeInfo byMatch(AccessibilityNodeInfo accessibilityNodeInfo, String str, String str2, String str3) {
        String viewIdResourceName;
        CharSequence contentDescription;
        CharSequence text;
        for (AccessibilityNodeInfo accessibilityNodeInfo2 : nodes(accessibilityNodeInfo)) {
            if (accessibilityNodeInfo2.isVisibleToUser() && !sensitive(accessibilityNodeInfo2) && (str == null || ((text = accessibilityNodeInfo2.getText()) != null && text.toString().toLowerCase().contains(str.toLowerCase())))) {
                if (str2 == null || ((contentDescription = accessibilityNodeInfo2.getContentDescription()) != null && contentDescription.toString().toLowerCase().contains(str2.toLowerCase()))) {
                    if (str3 == null || ((viewIdResourceName = accessibilityNodeInfo2.getViewIdResourceName()) != null && viewIdResourceName.toLowerCase().contains(str3.toLowerCase()))) {
                        return accessibilityNodeInfo2;
                    }
                }
            }
        }
        return null;
    }

    private AccessibilityNodeInfo findExact(AccessibilityNodeInfo accessibilityNodeInfo, String str) {
        CharSequence text;
        String trim = str.trim();
        for (AccessibilityNodeInfo accessibilityNodeInfo2 : nodes(accessibilityNodeInfo)) {
            if (accessibilityNodeInfo2.isVisibleToUser() && !sensitive(accessibilityNodeInfo2) && (text = accessibilityNodeInfo2.getText()) != null && text.toString().trim().equalsIgnoreCase(trim)) {
                return accessibilityNodeInfo2;
            }
        }
        return null;
    }

    private boolean tapNode(AccessibilityNodeInfo accessibilityNodeInfo) throws Exception {
        AccessibilityNodeInfo accessibilityNodeInfo2 = accessibilityNodeInfo;
        while (accessibilityNodeInfo2 != null && !accessibilityNodeInfo2.isClickable()) {
            accessibilityNodeInfo2 = accessibilityNodeInfo2.getParent();
        }
        if (accessibilityNodeInfo2 != null && accessibilityNodeInfo2.performAction(16)) {
            return true;
        }
        Rect rect = new Rect();
        accessibilityNodeInfo.getBoundsInScreen(rect);
        if (rect.width() <= 0 || rect.height() <= 0) {
            return false;
        }
        gesture(rect.centerX(), rect.centerY(), rect.centerX(), rect.centerY(), 60L);
        return true;
    }

    JSONObject tap(JSONObject jSONObject) throws Exception {
        AccessibilityNodeInfo byMatch;
        AccessibilityNodeInfo guardedRoot = guardedRoot();
        JSONObject jSONObject2 = new JSONObject();
        if (jSONObject.has("x") && jSONObject.has("y")) {
            gesture(jSONObject.getInt("x"), jSONObject.getInt("y"), jSONObject.getInt("x"), jSONObject.getInt("y"), 60L);
            jSONObject2.put("tapped", "point");
            return jSONObject2;
        }
        if (jSONObject.has("ref")) {
            byMatch = byRef(guardedRoot, jSONObject.optString("ref"));
        } else if (jSONObject.has("desc") || jSONObject.has("id")) {
            byMatch = byMatch(guardedRoot, jSONObject.has("text") ? jSONObject.optString("text") : null, jSONObject.has("desc") ? jSONObject.optString("desc") : null, jSONObject.has("id") ? jSONObject.optString("id") : null);
        } else {
            byMatch = byText(guardedRoot, jSONObject.optString("text"));
        }
        if (byMatch == null) {
            throw new IllegalArgumentException("element_not_found");
        }
        if (sensitive(byMatch)) {
            throw new IllegalArgumentException("refused: sensitive field");
        }
        AccessibilityNodeInfo accessibilityNodeInfo = byMatch;
        while (accessibilityNodeInfo != null && !accessibilityNodeInfo.isClickable()) {
            accessibilityNodeInfo = accessibilityNodeInfo.getParent();
        }
        if (accessibilityNodeInfo != null && accessibilityNodeInfo.performAction(16)) {
            jSONObject2.put("tapped", "click");
            return jSONObject2;
        }
        Rect rect = new Rect();
        byMatch.getBoundsInScreen(rect);
        gesture(rect.centerX(), rect.centerY(), rect.centerX(), rect.centerY(), 60L);
        jSONObject2.put("tapped", "gesture");
        return jSONObject2;
    }

    JSONObject type(JSONObject jSONObject) throws Exception {
        AccessibilityNodeInfo findFocus;
        AccessibilityNodeInfo guardedRoot = guardedRoot();
        if (jSONObject.has("ref")) {
            findFocus = byRef(guardedRoot, jSONObject.optString("ref"));
        } else if (jSONObject.has("into")) {
            String optString = jSONObject.optString("into");
            for (AccessibilityNodeInfo accessibilityNodeInfo : nodes(guardedRoot)) {
                if (accessibilityNodeInfo.isEditable() && accessibilityNodeInfo.isVisibleToUser() && !sensitive(accessibilityNodeInfo)) {
                    CharSequence text = accessibilityNodeInfo.getText();
                    CharSequence contentDescription = accessibilityNodeInfo.getContentDescription();
                    String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
                    String lowerCase = optString.toLowerCase();
                    if ((text != null && text.toString().toLowerCase().contains(lowerCase)) || ((contentDescription != null && contentDescription.toString().toLowerCase().contains(lowerCase)) || (viewIdResourceName != null && viewIdResourceName.toLowerCase().contains(lowerCase)))) {
                        findFocus = accessibilityNodeInfo;
                        break;
                    }
                }
            }
            findFocus = null;
        } else {
            findFocus = guardedRoot.findFocus(1);
        }
        if (findFocus == null) {
            throw new IllegalArgumentException("field_not_found");
        }
        if (!findFocus.isEditable()) {
            throw new IllegalArgumentException("not_a_text_field");
        }
        if (sensitive(findFocus)) {
            throw new IllegalArgumentException("refused: sensitive field");
        }
        String optString2 = jSONObject.optString("text");
        Bundle bundle = new Bundle();
        bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", optString2);
        findFocus.performAction(1);
        if (!findFocus.performAction(2097152, bundle)) {
            throw new IllegalStateException("set_text_failed");
        }
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put("typed", true);
        jSONObject2.put("length", optString2.length());
        if (jSONObject.optBoolean("submit") && Build.VERSION.SDK_INT >= 30) {
            Thread.sleep(300L);
            findFocus.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
            jSONObject2.put("submitted", true);
        }
        return jSONObject2;
    }

    JSONObject scroll(JSONObject jSONObject) throws Exception {
        int i;
        AccessibilityNodeInfo guardedRoot = guardedRoot();
        boolean z = !"up".equalsIgnoreCase(jSONObject.optString("direction", "down"));
        for (AccessibilityNodeInfo accessibilityNodeInfo : nodes(guardedRoot)) {
            if (accessibilityNodeInfo.isScrollable()) {
                if (accessibilityNodeInfo.performAction(z ? 4096 : 8192)) {
                    JSONObject jSONObject2 = new JSONObject();
                    jSONObject2.put("scrolled", z ? "down" : "up");
                    return jSONObject2;
                }
            }
        }
        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        int i2 = displayMetrics.widthPixels / 2;
        int i3 = (displayMetrics.heightPixels * 7) / 10;
        int i4 = (displayMetrics.heightPixels * 3) / 10;
        if (z) {
            i = i3;
            i3 = i4;
        } else {
            i = i4;
        }
        gesture(i2, i, i2, i3, 300L);
        JSONObject jSONObject3 = new JSONObject();
        jSONObject3.put("scrolled", z ? "down(gesture)" : "up(gesture)");
        return jSONObject3;
    }

    JSONObject back() throws Exception {
        guardedRoot();
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("back", performGlobalAction(1));
        return jSONObject;
    }

    private void gesture(int i, int i2, int i3, int i4, long j) throws Exception {
        Path path = new Path();
        path.moveTo(i, i2);
        if (i != i3 || i2 != i4) {
            path.lineTo(i3, i4);
        }
        GestureDescription build = new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0L, j)).build();
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        dispatchGesture(build, new AccessibilityService.GestureResultCallback() { // from class: com.abdullah.mudirinst.UiService.1
            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCompleted(GestureDescription gestureDescription) {
                countDownLatch.countDown();
            }

            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCancelled(GestureDescription gestureDescription) {
                countDownLatch.countDown();
            }
        }, null);
        countDownLatch.await(3L, TimeUnit.SECONDS);
    }

    JSONObject screenshot() throws Exception {
        Bitmap bitmap;
        ByteArrayOutputStream byteArrayOutputStream;
        Iterator<AccessibilityNodeInfo> it = nodes(guardedRoot()).iterator();
        while (it.hasNext()) {
            if (sensitive(it.next())) {
                throw new IllegalStateException("screenshot refused: a password field is on the screen");
            }
        }
        if (Build.VERSION.SDK_INT < 30) {
            throw new IllegalStateException("screenshot_needs_android_11");
        }
        final Bitmap[] bitmapArr = new Bitmap[1];
        final String[] strArr = new String[1];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        takeScreenshot(0, getMainExecutor(), new AccessibilityService.TakeScreenshotCallback() { // from class: com.abdullah.mudirinst.UiService.2
            @Override // android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
            public void onSuccess(AccessibilityService.ScreenshotResult screenshotResult) {
                try {
                    bitmapArr[0] = Bitmap.wrapHardwareBuffer(screenshotResult.getHardwareBuffer(), screenshotResult.getColorSpace()).copy(Bitmap.Config.ARGB_8888, false);
                    screenshotResult.getHardwareBuffer().close();
                } catch (Throwable unused) {
                    strArr[0] = "decode_failed";
                }
                countDownLatch.countDown();
            }

            @Override // android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
            public void onFailure(int i) {
                strArr[0] = "screenshot_failed_" + i;
                countDownLatch.countDown();
            }
        });
        if (!countDownLatch.await(10L, TimeUnit.SECONDS) || (bitmap = bitmapArr[0]) == null) {
            String str = strArr[0];
            if (str == null) {
                str = "screenshot_timeout";
            }
            throw new IllegalStateException(str);
        }
        int min = Math.min(540, bitmap.getWidth());
        int height = (bitmap.getHeight() * min) / bitmap.getWidth();
        Bitmap createScaledBitmap = Bitmap.createScaledBitmap(bitmap, min, height, true);
        int i = 60;
        do {
            byteArrayOutputStream = new ByteArrayOutputStream();
            createScaledBitmap.compress(Bitmap.CompressFormat.JPEG, i, byteArrayOutputStream);
            i -= 15;
            if (byteArrayOutputStream.size() <= 150000) {
                break;
            }
        } while (i > 10);
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("format", "jpeg_base64");
        jSONObject.put("width", min);
        jSONObject.put("height", height);
        jSONObject.put("image", Base64.encodeToString(byteArrayOutputStream.toByteArray(), 2));
        return jSONObject;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject exec(String str, JSONObject jSONObject) throws Exception {
        UiService uiService = inst;
        if (uiService == null) {
            throw new IllegalStateException("accessibility_not_enabled");
        }
        if (!Policy.canControl(uiService, UiSess.pkg)
                && (str.equals("ui_tap") || str.equals("ui_type") || str.equals("ui_scroll")
                || str.equals("ui_act"))) {
            throw new IllegalStateException("app_read_only: التطبيق مسموح للقراءة بس، افتح له التحكم من تبويب الوصول");
        }
        str.hashCode();
        char c = 65535;
        switch (str.hashCode()) {
            case -906492200:
                if (str.equals("ui_scroll")) {
                    c = 0;
                    break;
                }
                break;
            case -845460377:
                if (str.equals("ui_act")) {
                    c = 1;
                    break;
                }
                break;
            case -845442184:
                if (str.equals("ui_tap")) {
                    c = 2;
                    break;
                }
                break;
            case -439440462:
                if (str.equals("ui_back")) {
                    c = 3;
                    break;
                }
                break;
            case -438960031:
                if (str.equals("ui_read")) {
                    c = 4;
                    break;
                }
                break;
            case -438880763:
                if (str.equals("ui_type")) {
                    c = 5;
                    break;
                }
                break;
            case 1372235761:
                if (str.equals("ui_screenshot")) {
                    c = 6;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                return uiService.scroll(jSONObject);
            case 1:
                return UiAct.run(jSONObject);
            case 2:
                return uiService.tap(jSONObject);
            case 3:
                return uiService.back();
            case 4:
                return uiService.read();
            case 5:
                return uiService.type(jSONObject);
            case 6:
                return uiService.screenshot();
            default:
                throw new IllegalArgumentException("unsupported");
        }
    }
}
