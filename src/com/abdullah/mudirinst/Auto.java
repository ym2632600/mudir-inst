package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * وضع الموافقة لكل نوع أمر، والحدود اللي بتمنع أي حلقة.
 *
 * <p>أربع حالات: اسألني (الافتراضي)، نفّذ وبلّغني، نفّذ على طول، وممنوع.
 * كل نوع أمر بيتحول لتصنيف واحد من أربعة، والتصنيف هو اللي ليه وضع.
 */
final class Auto {
    static final int ASK = 0;
    static final int NOTIFY = 1;
    static final int AUTO = 2;
    static final int BLOCK = 3;

    static final String[] CATS = {"read", "control", "change", "session"};

    static final String[] CAT_LABELS = {
            "قراءة المعلومات",
            "تحكم في الشاشة والتطبيقات",
            "تغيير ملفات وتثبيت",
            "جلسات متعددة الخطوات",
    };

    private static final String[] READ = {"battery", "wifi", "storage", "memory", "network", "internet",
            "device", "apps", "app_info", "browsers", "storage_full", "big_files", "files_list",
            "apps_storage", "perms_report", "app_log", "ui_read", "ui_screenshot", "browser_read",
            "browser_screenshot"};

    private static final String[] CHANGE = {"write_file", "delete_file", "move_file", "uninstall_app", "install_app"};

    private static final String[] SESSION = {"ui_act", "ui_plan", "app_test"};

    private Auto() {
    }

    static String category(String type) {
        String t = type == null ? "" : type;
        for (String s : READ) {
            if (s.equals(t)) {
                return "read";
            }
        }
        for (String s : CHANGE) {
            if (s.equals(t)) {
                return "change";
            }
        }
        for (String s : SESSION) {
            if (s.equals(t)) {
                return "session";
            }
        }
        return "control";
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("auto", 0);
    }

    static int mode(Context c, String type) {
        return prefs(c).getInt("m_" + category(type), ASK);
    }

    static int modeOf(Context c, String cat) {
        return prefs(c).getInt("m_" + cat, ASK);
    }

    static void setMode(Context c, String cat, int mode) {
        prefs(c).edit().putInt("m_" + cat, mode).apply();
    }

    static String modeLabel(int mode) {
        if (mode == NOTIFY) {
            return "نفّذ وبلّغني";
        }
        if (mode == AUTO) {
            return "نفّذ على طول";
        }
        if (mode == BLOCK) {
            return "ممنوع";
        }
        return "اسألني";
    }

    /** الترتيب اللي بيتمشي عليه الضغط على الوضع. */
    static int next(int mode) {
        return (mode + 1) % 4;
    }

    static int perHour(Context c) {
        return prefs(c).getInt("per_hour", 60);
    }

    static void setPerHour(Context c, int n) {
        prefs(c).edit().putInt("per_hour", Math.max(5, Math.min(600, n))).apply();
    }

    /** حصة الساعة: بيرجع false لما نعدي الحد. */
    static synchronized boolean allow(Context c) {
        long hour = System.currentTimeMillis() / 3600000L;
        SharedPreferences p = prefs(c);
        long bucket = p.getLong("bucket", 0L);
        int used = p.getInt("used", 0);
        if (bucket != hour) {
            used = 0;
            bucket = hour;
        }
        if (used >= perHour(c)) {
            p.edit().putLong("bucket", bucket).putInt("used", used).apply();
            return false;
        }
        p.edit().putLong("bucket", bucket).putInt("used", used + 1).apply();
        return true;
    }

    static int usedThisHour(Context c) {
        SharedPreferences p = prefs(c);
        long hour = System.currentTimeMillis() / 3600000L;
        return p.getLong("bucket", 0L) == hour ? p.getInt("used", 0) : 0;
    }
}
