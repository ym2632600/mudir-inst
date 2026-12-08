package com.abdullah.mudirinst;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * خطوات سريعة على الشاشة الحالية عبر خدمة الوصول.
 *
 * <p>الفئة دي كانت جسمها ضايع في ملف الـAPK (JADX ما قدرش يسترجعها)، والتنفيذ ده
 * إعادة كتابة من الصفر بنفس الواجهة اللي باقي الكود بينادي بيها: مدخل
 * {@code {package?, steps:[...]}} ومخرج فيه نتيجة كل خطوة ووصف الشاشة النهائي.
 *
 * <p>الخطوات المدعومة: {@code tap} (text | desc | id | point)، {@code type}
 * (text، وinto اختياري)، {@code scroll} (direction)، {@code back}،
 * {@code wait} (seconds 1..10)، {@code assert_text} (text)، {@code read}.
 *
 * <p>كل فعل بيمر على {@link UiService}، فكل الحراس اللي هناك (منع الحقول الحساسة،
 * منع الأسرار، حدود الجلسة) بتفضل شغالة زي ما هي.
 */
public final class UiAct {
    static final int MAX_STEPS = 8;

    private static final long STEP_GAP_MS = 700L;
    private static final long GUARD_MS = 4000L;
    private static final long ASSERT_TRIES = 4L;
    private static final long ASSERT_GAP_MS = 1200L;

    UiAct() {
    }

    public static JSONObject run(JSONObject params) throws Exception {
        JSONObject p = params == null ? new JSONObject() : params;
        JSONArray steps = p.optJSONArray("steps");
        if (steps == null || steps.length() == 0) {
            throw new IllegalArgumentException("params.steps required");
        }
        if (steps.length() > MAX_STEPS) {
            throw new IllegalArgumentException("max " + MAX_STEPS + " steps");
        }
        String pkg = p.optString("package", "");
        JSONArray done = new JSONArray();
        JSONObject out = new JSONObject();
        for (int i = 0; i < steps.length(); i++) {
            JSONObject step = steps.getJSONObject(i);
            String error;
            try {
                error = one(pkg, step);
            } catch (Exception e) {
                String m = e.getMessage();
                error = m == null || m.isEmpty() ? String.valueOf(e) : m;
            }
            if (error != null) {
                out.put("ok", false);
                out.put("failedStep", i + 1);
                out.put("error", "الخطوة " + (i + 1) + ": " + error);
                out.put("done", done);
                out.put("screen", screen());
                return out;
            }
            done.put(describe(step));
            Thread.sleep(STEP_GAP_MS);
        }
        out.put("ok", true);
        out.put("steps", steps.length());
        out.put("done", done);
        out.put("screen", screen());
        return out;
    }

    /** خطوة واحدة: null معناها نجحت، وأي نص معناه رسالة الفشل. */
    private static String one(String pkg, JSONObject step) throws Exception {
        String what = step.optString("do", "");
        String guard = guard(pkg);
        if (guard != null) {
            return guard;
        }
        if ("wait".equals(what)) {
            int seconds = step.optInt("seconds", 1);
            if (seconds < 1 || seconds > 10) {
                return "wait seconds 1..10";
            }
            Thread.sleep(seconds * 1000L);
            return null;
        }
        if ("assert_text".equals(what)) {
            return assertText(step.optString("text", ""));
        }
        if ("read".equals(what)) {
            UiService.exec("ui_read", new JSONObject());
            return null;
        }
        if ("back".equals(what)) {
            UiService.exec("ui_back", new JSONObject());
            Thread.sleep(900L);
            return after(step);
        }
        if ("scroll".equals(what)) {
            JSONObject arg = new JSONObject();
            arg.put("direction", step.optString("direction", "down"));
            if (step.has("amount")) {
                arg.put("amount", step.optInt("amount"));
            }
            UiService.exec("ui_scroll", arg);
            Thread.sleep(900L);
            return after(step);
        }
        if ("type".equals(what)) {
            String text = step.optString("text", "");
            if (text.isEmpty()) {
                return "type needs text";
            }
            JSONObject arg = new JSONObject();
            arg.put("text", text);
            if (step.has("into")) {
                arg.put("into", step.optString("into"));
            }
            UiService.exec("ui_type", arg);
            Thread.sleep(800L);
            return after(step);
        }
        if ("tap".equals(what)) {
            JSONObject arg = new JSONObject();
            if (step.has("point")) {
                JSONArray point = step.getJSONArray("point");
                arg.put("x", point.getInt(0));
                arg.put("y", point.getInt(1));
            } else {
                String text = step.optString("text", "");
                String desc = step.optString("desc", "");
                String id = step.optString("id", "");
                if (text.isEmpty() && desc.isEmpty() && id.isEmpty()) {
                    return "tap needs text|desc|id|point";
                }
                if (!text.isEmpty()) {
                    arg.put("text", text);
                }
                if (!desc.isEmpty()) {
                    arg.put("desc", desc);
                }
                if (!id.isEmpty()) {
                    arg.put("id", id);
                }
            }
            UiService.exec("ui_tap", arg);
            Thread.sleep(1000L);
            return after(step);
        }
        return "unknown do: " + what;
    }

    /** التحقق الاختياري بعد الخطوة: النص اللي لازم يبان على الشاشة. */
    private static String after(JSONObject step) throws Exception {
        String until = step.optString("until", "");
        if (until.isEmpty()) {
            until = step.optString("assert_text", "");
        }
        if (until.isEmpty()) {
            return null;
        }
        return assertText(until);
    }

    private static String assertText(String text) throws Exception {
        if (text == null || text.isEmpty()) {
            return "assert_text needs text";
        }
        for (int i = 0; i < ASSERT_TRIES; i++) {
            String seen = UiService.exec("ui_read", new JSONObject()).optString("text", "");
            if (seen.toLowerCase().contains(text.toLowerCase())) {
                return null;
            }
            Thread.sleep(ASSERT_GAP_MS);
        }
        return "الشاشة لا تحتوي «" + text + "»";
    }

    /**
     * حارس التطبيق: لو الطلب حدد package، لازم يكون هو اللي في المقدمة.
     * ولو في المقدمة تطبيق تاني مش ضمن الجلسة، الخطوة بتتوقف.
     */
    private static String guard(String pkg) throws Exception {
        if (pkg == null || pkg.isEmpty()) {
            return null;
        }
        long deadline = System.currentTimeMillis() + GUARD_MS;
        String last = null;
        while (System.currentTimeMillis() < deadline) {
            String front = UiService.foregroundPkg();
            if (front != null) {
                last = front;
            }
            if (pkg.equals(front)) {
                return null;
            }
            if (front != null && !front.equals(pkg) && !UiSess.allowed(front)
                    && !front.equals("com.abdullah.mudirinst")) {
                return "شاشة غير متوقعة: " + front;
            }
            Thread.sleep(400L);
        }
        return "التطبيق " + pkg + " مش في المقدمة" + (last == null ? "" : " (المقدمة: " + last + ")");
    }

    /** وصف الشاشة الحالية بشكل مختصر وآمن للإرسال. */
    private static JSONObject screen() {
        try {
            return compact(UiService.exec("ui_read", new JSONObject()));
        } catch (Exception e) {
            JSONObject out = new JSONObject();
            try {
                out.put("error", String.valueOf(e.getMessage() == null ? e : e.getMessage()));
            } catch (Exception ignored) {
            }
            return out;
        }
    }

    private static String describe(JSONObject step) {
        String what = step.optString("do", "");
        if ("tap".equals(what)) {
            if (step.has("point")) {
                return "ضغط عند " + step.optString("point");
            }
            if (!step.optString("text", "").isEmpty()) {
                return "ضغط «" + step.optString("text") + "»";
            }
            if (!step.optString("desc", "").isEmpty()) {
                return "ضغط زر «" + step.optString("desc") + "»";
            }
            return "ضغط " + step.optString("id");
        }
        if ("type".equals(what)) {
            return "كتابة «" + step.optString("text") + "»";
        }
        if ("wait".equals(what)) {
            return "انتظار " + step.optInt("seconds") + " ثانية";
        }
        if ("assert_text".equals(what)) {
            return "التأكد أن الشاشة تحتوي «" + step.optString("text") + "»";
        }
        return what;
    }

    static JSONObject compact(JSONObject jSONObject) throws Exception {
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put("package", jSONObject.optString("package"));
        String optString = jSONObject.optString("text", "");
        if (optString.length() > 500) {
            optString = optString.substring(0, 500);
        }
        jSONObject2.put("text", optString);
        JSONArray optJSONArray = jSONObject.optJSONArray("elements");
        JSONArray jSONArray = new JSONArray();
        if (optJSONArray != null) {
            for (int i = 0; i < optJSONArray.length() && jSONArray.length() < 40; i++) {
                JSONObject jSONObject3 = optJSONArray.getJSONObject(i);
                String optString2 = jSONObject3.optString("text", "");
                String optString3 = jSONObject3.optString("desc", "");
                String optString4 = jSONObject3.optString("id", "");
                if ((!optString2.isEmpty() || !optString3.isEmpty() || !optString4.isEmpty()) && (jSONObject3.optBoolean("clickable") || jSONObject3.has("editable") || !optString2.isEmpty() || !optString3.isEmpty())) {
                    JSONObject jSONObject4 = new JSONObject();
                    jSONObject4.put("ref", jSONObject3.optString("ref"));
                    if (!optString2.isEmpty()) {
                        if (optString2.length() > 40) {
                            optString2 = optString2.substring(0, 40);
                        }
                        jSONObject4.put("t", optString2);
                    }
                    if (!optString3.isEmpty()) {
                        if (optString3.length() > 40) {
                            optString3 = optString3.substring(0, 40);
                        }
                        jSONObject4.put("d", optString3);
                    }
                    if (!optString4.isEmpty()) {
                        jSONObject4.put("id", optString4);
                    }
                    jSONArray.put(jSONObject4);
                }
            }
        }
        jSONObject2.put("elements", jSONArray);
        return jSONObject2;
    }
}
