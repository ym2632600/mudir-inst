package com.abdullah.mudirinst;

/** اختبارات الحسابات الصافية. بتشتغل على الكمبيوتر، مش على الموبايل. */
public class PureTest {
    private static int pass = 0;
    private static int fail = 0;

    private static void eq(String name, long want, long got) {
        if (want == got) {
            pass++;
        } else {
            fail++;
            System.out.println("FAIL " + name + ": expected " + want + " got " + got);
        }
    }

    private static void eq(String name, String want, String got) {
        if (want.equals(got)) {
            pass++;
        } else {
            fail++;
            System.out.println("FAIL " + name + ": expected [" + want + "] got [" + got + "]");
        }
    }

    private static void ok(String name, boolean cond) {
        if (cond) {
            pass++;
        } else {
            fail++;
            System.out.println("FAIL " + name);
        }
    }

    public static void main(String[] args) {
        long min = 60000L;
        long hour = 60 * min;

        // clamp
        eq("clamp 1", 5, Pure.clampEvery(1));
        eq("clamp 5", 5, Pure.clampEvery(5));
        eq("clamp 60", 60, Pure.clampEvery(60));
        eq("clamp negative", 5, Pure.clampEvery(-30));

        // nextAt
        eq("first fire", 1000L + hour, Pure.nextAt(0L, 1000L, 60));
        eq("no drift", 1000L + hour, Pure.nextAt(1000L, 1000L, 60));
        eq("half way", 1000L + hour, Pure.nextAt(1000L, 1000L + hour / 2, 60));
        eq("just before", 1000L + hour, Pure.nextAt(1000L, 1000L + hour - 1, 60));
        // الجهاز كان نايم فترة كاملة: منعوّضش كل اللي فات، بنعدّي مرة من دلوقتي
        long slept = 1000L + 5 * hour;
        eq("missed many", slept + hour, Pure.nextAt(1000L, slept, 60));
        // فترة أقل من الحد الأدنى بتتحسب على 5 دقايق
        eq("min every applied", 1000L + 5 * min, Pure.nextAt(0L, 1000L, 1));

        // catchUp
        ok("no catch up fresh", !Pure.catchUp(1000L, 1000L, 60));
        ok("no catch up inside window", !Pure.catchUp(1000L, 1000L + hour - 1, 60));
        ok("catch up when late", Pure.catchUp(1000L, 1000L + hour + 1, 60));
        ok("catch up never for new", !Pure.catchUp(0L, 9_999_999L, 60));

        // serverNow
        eq("no offset", 5_000L, Pure.serverNow(5_000L, 0L));
        eq("positive offset", 8_000L, Pure.serverNow(5_000L, 3_000L));
        eq("negative offset", 2_000L, Pure.serverNow(5_000L, -3_000L));
        eq("absurd offset clamped", 5_000L + 24L * 3600L * 1000L, Pure.serverNow(5_000L, 99L * 24L * 3600L * 1000L));

        // beatStale
        ok("never beaten is stale", Pure.beatStale(0L, 1_000_000L));
        ok("fresh beat", !Pure.beatStale(1_000_000L - Pure.STALE_MS + 1, 1_000_000L));
        ok("old beat", Pure.beatStale(1_000_000L - Pure.STALE_MS - 1, 1_000_000L));

        // armDue
        ok("never armed", Pure.armDue(0L, 1_000_000L));
        ok("armed recently", !Pure.armDue(1_000_000L - 60000L, 1_000_000L));
        ok("arm due", Pure.armDue(1_000_000L - Pure.KEEP_MS - 1, 1_000_000L));

        // shortErr
        eq("short keeps", "db 500", Pure.shortErr("db 500"));
        eq("short strips newline", "a b", Pure.shortErr("a\nb"));
        eq("short null", "", Pure.shortErr(null));
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            big.append('x');
        }
        String cut = Pure.shortErr(big.toString());
        eq("short cuts length", 91, cut.length());
        ok("short cuts tail", cut.endsWith("…"));

        // misc
        eq("drop none", 0, Pure.dropCount(10, 10));
        eq("drop some", 5, Pure.dropCount(15, 10));
        ok("too old", Pure.tooOld(1_000L, 1_000L + 100L, 50L));
        ok("not too old", !Pure.tooOld(1_000L, 1_000L + 40L, 50L));

        // محاكاة ١: جدولة كل ساعة على جهاز بيصحى كل ٧ دقايق.
        // المفروض تتنفذ ١٠ مرات في ١٠ ساعات و٥٥ دقيقة، من غير ما الفترة تتزحلق.
        long next = Pure.nextAt(0L, 0L, 60);
        int fires = 0;
        long clock = 0;
        long lastFire = 0;
        for (int i = 0; i < 1000; i++) {
            clock += 7 * min;
            if (clock > 655 * min) {
                break;
            }
            if (clock >= next) {
                lastFire = clock;
                next = Pure.nextAt(next, clock, 60);
                fires++;
            }
        }
        eq("hourly fires on a sleepy device", 10, fires);
        ok("no drift: last fire near the 10th hour", lastFire <= 630 * min + 7 * min);
        ok("next stays in the future", next > clock);

        // محاكاة ٢: جهاز نام ٦ ساعات. المفروض تنفيذ واحد بس عند الصحيان،
        // مش ٦ تنفيذات متتالية.
        long next2 = Pure.nextAt(0L, 0L, 60);
        long clock2 = 6 * hour;
        int fires2 = 0;
        while (clock2 >= next2) {
            next2 = Pure.nextAt(next2, clock2, 60);
            fires2++;
        }
        eq("one catch-up after a long sleep", 1, fires2);
        ok("after catch-up next is one period out", next2 == clock2 + hour);

        // أمر منتهي بساعة الجهاز لكن لسه صالح بوقت السيرفر
        long expiresAt = 1_000_000L;
        long deviceNow = expiresAt + 5_000L;
        ok("device clock says expired", deviceNow > expiresAt);
        ok("server clock says valid", Pure.serverNow(deviceNow, -30_000L) <= expiresAt);

        System.out.println("pass=" + pass + " fail=" + fail);
        if (fail > 0) {
            System.exit(1);
        }
    }
}
