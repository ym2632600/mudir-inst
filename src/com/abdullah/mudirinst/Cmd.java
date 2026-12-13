package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashSet;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import org.json.JSONObject;

/** كل أمر لازم: توقيع بمفتاح إنست + مش منتهي + مش مكرر. أي رفض بيتسجل. */
final class Cmd {
    private Cmd() {
    }

    static JSONObject verify(Context context, String id, JSONObject o) {
        if (o == null) {
            return null;
        }
        if (!Pair.linked(context)) {
            reject(context, id, "الجهاز مش مربوط");
            return null;
        }
        long expiresAt = o.optLong("expiresAt", 0L);
        if (expiresAt > 0 && Clock.now(context) > expiresAt) {
            reject(context, id, "الأمر منتهي");
            return null;
        }
        try {
            String type = o.optString("type");
            String pj = o.optString("pj");
            if (Pair.keyMode(context)) {
                String sig = o.optString("sig");
                if (sig.isEmpty()) {
                    reject(context, id, "توقيع ناقص");
                    return null;
                }
                String devUid = Auth.uid(context);
                String canonical = devUid + "\n" + id + "\n" + type + "\n" + pj + "\n" + o.optLong("createdAt") + "\n" + o.optLong("expiresAt");
                Signature s = Signature.getInstance("SHA256withECDSA");
                s.initVerify(KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.decode(Pair.ownerPub(context), 2))));
                s.update(canonical.getBytes(StandardCharsets.UTF_8));
                if (!s.verify(Base64.decode(sig, 2))) {
                    reject(context, id, "توقيع غير صحيح");
                    return null;
                }
            } else {
                String expect = Pair.tokenHash(context);
                String got = o.optString("tokenHash");
                if (expect.isEmpty() || !expect.equals(got)) {
                    reject(context, id, "الرمز مش مطابق");
                    return null;
                }
            }
            if (executed(context, id)) {
                reject(context, id, "أمر مكرر");
                return null;
            }
            o.put("params", new JSONObject(pj.isEmpty() ? "{}" : pj));
            return o;
        } catch (Exception e) {
            reject(context, id, "تعذر التحقق");
            return null;
        }
    }

    /**
     * سجل «اتنفذ» بوقت لكل معرّف: بنشيل الأقدم من ناحية الوقت، مش أي واحد،
     * وبنسيب 48 ساعة بس. ده اللي بيمنع تنفيذ أمر مكرر بعد شهور.
     */
    static void markExecuted(Context context, String id) {
        try {
            SharedPreferences p = context.getSharedPreferences(Dev.PREFS, 0);
            JSONObject done;
            try {
                done = new JSONObject(p.getString("doneAt", "{}"));
            } catch (Exception e) {
                done = new JSONObject();
            }
            done.put(id, System.currentTimeMillis());
            long now = System.currentTimeMillis();
            java.util.Iterator<String> it = done.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (Pure.tooOld(done.optLong(k, 0L), now, 48L * 3600L * 1000L)) {
                    it.remove();
                }
            }
            while (done.length() > 500) {
                String oldest = null;
                long oldestAt = Long.MAX_VALUE;
                java.util.Iterator<String> it2 = done.keys();
                while (it2.hasNext()) {
                    String k = it2.next();
                    long at = done.optLong(k, 0L);
                    if (at < oldestAt) {
                        oldestAt = at;
                        oldest = k;
                    }
                }
                if (oldest == null) {
                    break;
                }
                done.remove(oldest);
            }
            p.edit().putString("doneAt", done.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    private static boolean executed(Context context, String id) {
        try {
            SharedPreferences p = context.getSharedPreferences(Dev.PREFS, 0);
            JSONObject done = new JSONObject(p.getString("doneAt", "{}"));
            if (done.has(id)) {
                return true;
            }
            // توافق مع الشكل القديم اللي كان مخزّن كـSet.
            return p.getStringSet("done", new HashSet<String>()).contains(id);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void reject(Context context, String id, String reason) {
        SessLog.add(context, "رفض أمر " + (id != null && id.length() > 6 ? id.substring(0, 6) : id) + ": " + reason);
    }
}
