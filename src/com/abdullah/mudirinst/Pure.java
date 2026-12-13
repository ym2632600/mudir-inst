package com.abdullah.mudirinst;

/**
 * حسابات صافية، من غير أي حاجة من أندرويد، عشان تتختبر على الكمبيوتر قبل ما تدخل التطبيق.
 * كل حاجة هنا دالة على أرقام وبس: مفيش Context ولا SharedPreferences.
 */
final class Pure {
    /** أقل فترة جدولة مسموح بها. أقل من كده النظام نفسه مش بيدّي دقة. */
    static final int MIN_EVERY = 5;

    /** كل قد إيه الحارس بيصحى يطمن على الخدمة. */
    static final long KEEP_MS = 15 * 60 * 1000L;

    /** لو آخر نبضة أقدم من كده، يبقى الخدمة مش شغالة. */
    static final long STALE_MS = 12 * 60 * 1000L;

    private Pure() {
    }

    static int clampEvery(int minutes) {
        return minutes < MIN_EVERY ? MIN_EVERY : minutes;
    }

    /**
     * الميعاد الجاي، مبني على الميعاد اللي فات مش على «دلوقتي»،
     * فالفترة مش بتتزحلق كل ما نعدّل حاجة.
     */
    static long nextAt(long prevNext, long now, int every) {
        long step = clampEvery(every) * 60000L;
        if (prevNext <= 0) {
            return now + step;
        }
        long next = prevNext + step;
        if (next <= now) {
            // فاتت فترة كاملة أو أكتر: منعوّضش كل اللي فات، بننفّذ مرة ونبدأ من دلوقتي.
            next = now + step;
        }
        return next;
    }

    /** هل فاتت الجدولة أكتر من فترة، فمحتاجة تنفيذ فوري بدل ما تستنى؟ */
    static boolean catchUp(long prevNext, long now, int every) {
        if (prevNext <= 0) {
            return false;
        }
        long step = clampEvery(every) * 60000L;
        return now - prevNext > step;
    }

    /** وقت السيرفر، مع سقف عقلاني لو الرقم اللي رجع تالف. */
    static long serverNow(long deviceNow, long offset) {
        long max = 24L * 3600L * 1000L;
        if (offset > max) {
            offset = max;
        }
        if (offset < -max) {
            offset = -max;
        }
        return deviceNow + offset;
    }

    static boolean beatStale(long lastBeat, long now) {
        return lastBeat <= 0 || now - lastBeat > STALE_MS;
    }

    /** هل معاد التسليح قرّب يخلص، فلازم نسلّح من جديد؟ */
    static boolean armDue(long lastArm, long now) {
        return lastArm <= 0 || now - lastArm > KEEP_MS - 60000L;
    }

    static String shortErr(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim().replace('\n', ' ');
        if (s.length() > 90) {
            s = s.substring(0, 90) + "…";
        }
        return s;
    }

    /** نمسك الأحدث بس لما السجل يكبر: بيرجع عدد السطور اللي لازم تتشال من الأول. */
    static int dropCount(int size, int max) {
        return size <= max ? 0 : size - max;
    }

    static boolean tooOld(long at, long now, long ttl) {
        return at <= 0 || now - at > ttl;
    }
}
