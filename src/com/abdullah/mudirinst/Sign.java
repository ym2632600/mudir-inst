package com.abdullah.mudirinst;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * توقيع الأوامر بـ HMAC-SHA256.
 *
 * <p>السر بيتولد على الجهاز ومش بيتبعت لأي مكان. اللي بيكتب الأمر لازم يوقّع
 * نص قانوني واحد، والتطبيق بيحسب نفس النص ويقارن. الوضع ثلاث درجات:
 * مقفول، تحقق لو الأمر جاي بتوقيع، وإلزامي.
 */
final class Sign {
    static final int OFF = 0;
    static final int IF_PRESENT = 1;
    static final int REQUIRED = 2;

    private Sign() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sign", 0);
    }

    static int mode(Context c) {
        return prefs(c).getInt("mode", OFF);
    }

    static void setMode(Context c, int m) {
        prefs(c).edit().putInt("mode", m).apply();
    }

    static String modeLabel(int m) {
        if (m == IF_PRESENT) {
            return "تحقق لو موجود";
        }
        if (m == REQUIRED) {
            return "إلزامي";
        }
        return "مقفول";
    }

    static int next(int m) {
        return (m + 1) % 3;
    }

    /** السر الحالي، وبيتولّد أول مرة بس. */
    static String secret(Context c) {
        String s = prefs(c).getString("secret", "");
        if (s == null || s.length() != 64) {
            s = generate();
            prefs(c).edit().putString("secret", s).apply();
        }
        return s;
    }

    static String rotate(Context c) {
        String s = generate();
        prefs(c).edit().putString("secret", s).apply();
        Audit.add(c, "sign", "sign", "المستخدم", "سر التوقيع اتغيّر، أي توقيع قديم بقى مرفوض");
        return s;
    }

    private static String generate() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format(java.util.Locale.US, "%02x", x));
        }
        return sb.toString();
    }

    static void copy(Context c, String value) {
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("sign", value));
                Safe.toast(c, "اتنسخ. الصقه في إعداد اللي بيكتب الأوامر.");
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * النص القانوني: المعرّف | النوع | وسيطات مرتبة أبجديًا.
     * أي طرف بيكتب أمر لازم يبني نفس النص ده بالحرف.
     */
    static String canonical(String id, String type, JSONObject params) {
        return id + "|" + type + "|" + canon(params == null ? new JSONObject() : params);
    }

    private static String canon(Object o) {
        if (o == null || o == JSONObject.NULL) {
            return "null";
        }
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            List<String> keys = new ArrayList<>();
            Iterator<String> it = j.keys();
            while (it.hasNext()) {
                keys.add(it.next());
            }
            Collections.sort(keys);
            StringBuilder sb = new StringBuilder("{");
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(keys.get(i)).append('=').append(canon(j.opt(keys.get(i))));
            }
            return sb.append('}').toString();
        }
        if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < a.length(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(canon(a.opt(i)));
            }
            return sb.append(']').toString();
        }
        return String.valueOf(o);
    }

    static String hmac(Context c, String id, String type, JSONObject params) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hex(secret(c)), "HmacSHA256"));
            byte[] out = mac.doFinal(canonical(id, type, params).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : out) {
                sb.append(String.format(java.util.Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static byte[] hex(String s) {
        int n = s.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    /**
     * بيرجع null لو الأمر مقبول، أو سبب الرفض.
     * الوضع «إلزامي» بيرفض الأمر اللي جاي من غير توقيع.
     */
    static String check(Context c, String id, String type, JSONObject params, String sig) {
        int mode = mode(c);
        if (mode == OFF) {
            return null;
        }
        boolean has = sig != null && !sig.trim().isEmpty();
        if (!has) {
            return mode == REQUIRED ? "signature_required" : null;
        }
        String want = hmac(c, id, type, params);
        if (want.isEmpty()) {
            return "signature_error";
        }
        boolean same = MessageDigest.isEqual(want.getBytes(), sig.trim().toLowerCase(java.util.Locale.US).getBytes());
        return same ? null : "signature_mismatch";
    }
}
