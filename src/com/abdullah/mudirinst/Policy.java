package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/* loaded from: classes.dex */
final class Policy {
    private static final String[] BLOCK = {"bank", "banque", "paypal", "wallet", "instapay", "fawry", "cash", "pay", "paymob", "authenticator", "otp", "keepass", "bitwarden", "lastpass", "1password", "onepassword", "dashlane", "com.android.settings", "com.android.vending", "packageinstaller", "permissioncontroller", "com.abdullah.mudirinst", "safecenter", "securitycenter", "com.coloros.safecenter", "com.oplus.safecenter", "accessibility"};

    Policy() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static String blockedReason(String str) {
        String lowerCase = str == null ? "" : str.toLowerCase(Locale.US);
        for (String str2 : BLOCK) {
            if (lowerCase.contains(str2)) {
                return "blocked_category";
            }
        }
        return null;
    }

    private static void seed(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("allow", 0);
        if (sharedPreferences.getBoolean("seed193", false)) {
            return;
        }
        HashSet hashSet = new HashSet(sharedPreferences.getStringSet("pk", new HashSet()));
        hashSet.add("com.google.android.apps.photos");
        hashSet.add("com.whatsapp");
        hashSet.add("com.coloros.gallery3d");
        sharedPreferences.edit().putStringSet("pk", hashSet).putBoolean("seed193", true).apply();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static Set<String> allowed(Context context) {
        seed(context);
        return new TreeSet(context.getSharedPreferences("allow", 0).getStringSet("pk", new HashSet()));
    }

    static boolean isAllowed(Context context, String str) {
        return blockedReason(str) == null && allowed(context).contains(str);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean add(Context context, String str) {
        if (blockedReason(str) != null) {
            return false;
        }
        Set<String> allowed = allowed(context);
        allowed.add(str);
        context.getSharedPreferences("allow", 0).edit().putStringSet("pk", allowed).apply();
        return true;
    }

    static final int SCOPE_READ = 0;
    static final int SCOPE_CONTROL = 1;

    /** مستوى الصلاحية لكل تطبيق مسموح: قراءة بس، أو قراءة وتحكم. */
    static int scope(Context context, String str) {
        // التطبيقات اللي كانت مسموحة قبل التحديث بتفضل بتحكم كامل، والجديد بيبدأ قراءة بس.
        return context.getSharedPreferences("allow", 0).getInt("sc_" + str, SCOPE_CONTROL);
    }

    static void setScope(Context context, String str, int scope) {
        context.getSharedPreferences("allow", 0).edit().putInt("sc_" + str, scope).apply();
    }

    static String scopeLabel(Context context, String str) {
        return scope(context, str) == SCOPE_CONTROL ? "تحكم كامل" : "قراءة بس";
    }

    /** التحكم (ضغط/كتابة/تمرير) محتاج مستوى تحكم، والقراءة مسموحة بأي مستوى. */
    static boolean canControl(Context context, String str) {
        return str != null && blockedReason(str) == null && allowed(context).contains(str)
                && scope(context, str) == SCOPE_CONTROL;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void remove(Context context, String str) {
        Set<String> allowed = allowed(context);
        allowed.remove(str);
        context.getSharedPreferences("allow", 0).edit().putStringSet("pk", allowed).apply();
    }
}
