package com.abdullah.mudirinst;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class WatcherService extends Service {
    static final String CH_REQ = "req";
    static final String CH_SVC = "svc";
    static volatile boolean connected = false;
    private Thread thread;
    private PowerManager.WakeLock wl;
    private volatile boolean running = false;
    private final Set<String> notified = new HashSet();

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void start(Context context) {
        Intent intent = new Intent(context, (Class<?>) WatcherService.class);
        if (Build.VERSION.SDK_INT >= 26) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void stop(Context context) {
        context.stopService(new Intent(context, (Class<?>) WatcherService.class));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void channels(Context context) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
        notificationManager.createNotificationChannel(new NotificationChannel(CH_SVC, "حالة الاستماع", 1));
        NotificationChannel notificationChannel = new NotificationChannel(CH_REQ, "طلبات الموافقة", 4);
        notificationChannel.enableVibration(true);
        notificationManager.createNotificationChannel(notificationChannel);
    }

    static Notification.Builder builder(Context context, String str) {
        return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(context, str) : new Notification.Builder(context);
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        channels(this);
        startForeground(1, builder(this, CH_SVC).setSmallIcon(R.drawable.ic_stat).setContentTitle("مدير inst يستمع للمهام").setContentText("لا يتم تنفيذ أي شيء إلا بعد موافقتك").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).build());
        if (!Tasks.enabled(this) || !Pair.linked(this)) {
            stopSelf();
            return 2;
        }
        if (!this.running) {
            this.running = true;
            Thread thread = new Thread(new Runnable() { // from class: com.abdullah.mudirinst.WatcherService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    WatcherService.this.loop();
                }
            }, "watcher");
            this.thread = thread;
            thread.start();
        }
        return 1;
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.running = false;
        connected = false;
        Thread thread = this.thread;
        if (thread != null) {
            thread.interrupt();
        }
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loop() {
        int backoff = 2000;
        while (this.running && Tasks.enabled(this)) {
            HttpURLConnection connection = null;
            long started = 0L;
            try {
                connection = Api.stream();
                started = System.currentTimeMillis();
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                connected = true;
                try {
                    Outbox.flush(this);
                } catch (Exception ignored) {
                }
                scan();
                heartbeat();
                backoff = 2000;
                String line;
                while (this.running && (line = reader.readLine()) != null) {
                    if (line.startsWith("event:")) {
                        String event = line.substring(6).trim();
                        if (event.equals("auth_revoked") || event.equals("cancel")) {
                            break;
                        }
                        if (event.equals("put") || event.equals("patch")) {
                            scan();
                        }
                    }
                    if (System.currentTimeMillis() - started > 2700000L) {
                        break;
                    }
                }
            } catch (Exception e) {
                if (!this.running) {
                    break;
                }
                try {
                    Thread.sleep(backoff);
                } catch (InterruptedException ie) {
                    break;
                }
                backoff = Math.min(backoff * 2, 60000);
            } finally {
                connected = false;
                if (connection != null) {
                    try {
                        connection.disconnect();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    private void heartbeat() {
        Pair.heartbeat(this);
    }

    private void scan() {
        try {
            Rules.evaluate(this);
        } catch (Throwable ignored) {
        }
        try {
            JSONObject tasks = Api.tasks();
            // نمسك بس الأوامر اللي لسه موجودة، عشان الذاكرة ما تكبرش مع الليل.
            try {
                Set<String> live = new HashSet<>();
                Iterator<String> it = tasks.keys();
                while (it.hasNext()) {
                    live.add(it.next());
                }
                this.notified.retainAll(live);
            } catch (Exception ignored) {
            }
            long currentTimeMillis = System.currentTimeMillis();
            Iterator<String> keys = tasks.keys();
            while (keys.hasNext()) {
                final String next = keys.next();
                final JSONObject optJSONObject = tasks.optJSONObject(next);
                if (optJSONObject != null && Tasks.pending(optJSONObject)
                        && currentTimeMillis > optJSONObject.optLong("expiresAt", 0L)) {
                    // الأمر فات وقته وهو لسه بانتظار قرار: بنقفله بدل ما يفضل معلق للأبد.
                    if (this.notified.add(next)) {
                        try {
                            Tasks.set(next, "status", "\"expired\"");
                        } catch (Exception ignored) {
                        }
                        Audit.add(this, next, optJSONObject.optString("type"), "استلام", "انتهت المهلة قبل القرار");
                    }
                }
                if (optJSONObject != null && Tasks.pending(optJSONObject)
                        && currentTimeMillis <= optJSONObject.optLong("expiresAt", 0L)
                        && !Collector.allowed(optJSONObject.optString("type"))) {
                    // نوع مش موجود في التطبيق: بنقوله بصراحة بدل ما نتجاهله.
                    String unknown = optJSONObject.optString("type");
                    if (this.notified.add(next)) {
                        try {
                            Tasks.set(next, "status", "\"rejected\"");
                            Tasks.set(next, "error", org.json.JSONObject.quote("نوع غير مدعوم: " + unknown));
                        } catch (Exception ignored) {
                        }
                        Audit.add(this, next, unknown, "استلام", "اترفض: نوع الأمر مش مدعوم");
                        SessLog.add(this, "أمر بنوع غير مدعوم اترفض: " + unknown);
                    }
                }
                if (optJSONObject != null && Tasks.pending(optJSONObject) && currentTimeMillis <= optJSONObject.optLong("expiresAt", 0L) && Collector.allowed(optJSONObject.optString("type"))) {
                    String optString = optJSONObject.optString("type");
                    String sigBad = Sign.check(this, next, optString,
                            optJSONObject.optJSONObject("params"), optJSONObject.optString("sig"));
                    if (sigBad != null) {
                        try {
                            Tasks.set(next, "status", "\"rejected\"");
                        } catch (Exception ignored) {
                        }
                        Audit.add(this, next, optString, "توقيع", "اترفض: " + sigBad);
                        SessLog.add(this, "أمر " + optString + " اترفض: " + sigBad);
                        continue;
                    }
                    if (this.notified.add(next)) {
                        try {
                            Tasks.set(next, "status", "\"pending\"");
                        } catch (Exception ignored) {
                        }
                        int autoMode = Auto.mode(this, optString);
                        if (autoMode == Auto.BLOCK) {
                            try {
                                Tasks.set(next, "status", "\"rejected\"");
                            } catch (Exception ignored) {
                            }
                            Audit.add(this, next, optString, "ممنوع", "اترفض تلقائيًا حسب الإعداد");
                            SessLog.add(this, "أمر " + optString + " اترفض: نوعه ممنوع في الإعدادات");
                            continue;
                        }
                        boolean forceAsk = "install_app".equals(optString);
                        if (!forceAsk && (autoMode == Auto.AUTO || autoMode == Auto.NOTIFY)
                                && !Auto.allow(this)) {
                            try {
                                Tasks.set(next, "status", "\"rejected\"");
                            } catch (Exception ignored) {
                            }
                            Audit.add(this, next, optString, "حد الأوامر", "اترفض: تعدّينا الحد في الساعة");
                            SessLog.add(this, "أمر " + optString + " اترفض: حد الأوامر في الساعة");
                            continue;
                        }
                        if (!forceAsk && (autoMode == Auto.AUTO || autoMode == Auto.NOTIFY)) {
                            final String autoId = next;
                            final String autoType = optString;
                            final boolean tell = autoMode == Auto.NOTIFY;
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    String r = Tasks.decide(WatcherService.this, autoId, true);
                                    if (tell) {
                                        notifyDone(autoId, autoType, r);
                                    }
                                }
                            }).start();
                            continue;
                        }
                        if (optString.equals("ui_plan")) {
                            notifyTask(next, optJSONObject);
                        } else if (optString.startsWith("ui_")) {
                            if (optString.equals("ui_control")) {
                                notifyTask(next, optJSONObject);
                            } else {
                                new Thread(new Runnable() { // from class: com.abdullah.mudirinst.WatcherService$$ExternalSyntheticLambda1
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        UiRun.auto(next, optJSONObject);
                                    }
                                }).start();
                            }
                        } else if (Browser.isBrowser(optString)) {
                            if (optString.equals("browser_fill_login")) {
                                notifyTask(next, optJSONObject);
                            } else if (Sess.active()) {
                                new Thread(new Runnable() { // from class: com.abdullah.mudirinst.WatcherService$$ExternalSyntheticLambda2
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        Browser.autoRun(next, optJSONObject);
                                    }
                                }).start();
                            } else if (optString.equals("browser_open")) {
                                notifyTask(next, optJSONObject);
                            } else {
                                try {
                                    Browser.fail(next, "no_active_session: send browser_open first");
                                } catch (Exception unused) {
                                }
                            }
                        } else {
                            notifyTask(next, optJSONObject);
                        }
                    }
                }
            }
        } catch (Exception unused2) {
        }
    }

    /** إشعار بنتيجة أمر اتنفذ أوتوماتيك، عشان المستخدم يعرف من غير ما يفتح التطبيق. */
    private void notifyDone(String id, String type, String result) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NotificationManager.class);
            Notification n = builder(this, CH_REQ)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle("إنست نفّذ: " + Collector.label(type))
                    .setContentText(String.valueOf(result))
                    .setAutoCancel(true)
                    .build();
            nm.notify(("done" + id).hashCode(), n);
        } catch (Exception ignored) {
        }
    }

    private PendingIntent act(String str, boolean z) {
        Intent intent = new Intent(this, (Class<?>) ActionReceiver.class);
        intent.setAction(z ? "approve" : "reject");
        intent.putExtra("id", str);
        return PendingIntent.getBroadcast(this, (str + z).hashCode(), intent, 201326592);
    }

    private PendingIntent approveIntent(String str, String str2) {
        if (Mutation.isMutation(str2) || "ui_plan".equals(str2)) {
            return PendingIntent.getActivity(this, (str + "c").hashCode(), new Intent(this, (Class<?>) ConfirmActivity.class).putExtra("id", str).addFlags(268435456), 201326592);
        }
        if ("open_app".equals(str2) || "ui_control".equals(str2)) {
            return PendingIntent.getActivity(this, (str + "o").hashCode(), new Intent(this, (Class<?>) OpenAppActivity.class).putExtra("id", str).addFlags(268435456), 201326592);
        }
        if (!Browser.isBrowser(str2)) {
            return act(str, true);
        }
        return PendingIntent.getActivity(this, (str + "b").hashCode(), new Intent(this, (Class<?>) BrowserActivity.class).putExtra("id", str).addFlags(805306368), 201326592);
    }

    /** وصف مقروء لوسيطات الأمر بدل ما نرمي JSON خام في الإشعار. */
    private static String describeParams(Context c, String type, JSONObject p) {
        if (p == null || p.length() == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try {
            String pkg = p.optString("package", "");
            if (!pkg.isEmpty()) {
                sb.append("التطبيق: ").append(appLabel(c, pkg)).append('\n');
            }
            if (p.has("steps")) {
                org.json.JSONArray steps = p.optJSONArray("steps");
                sb.append("الخطوات: ").append(steps == null ? "0" : String.valueOf(steps.length())).append('\n');
            }
            String url = p.optString("url", "");
            if (!url.isEmpty()) {
                sb.append("الرابط: ").append(host(url)).append('\n');
            }
            String sha = p.optString("sha256", "");
            if (!sha.isEmpty()) {
                sb.append("الهاش: ").append(sha.length() > 12 ? sha.substring(0, 12) + "…" : sha).append('\n');
            }
            String path = p.optString("path", "");
            if (!path.isEmpty()) {
                sb.append("المسار: ").append(path).append('\n');
            }
            String text = p.optString("text", "");
            if (!text.isEmpty()) {
                sb.append("النص: ").append(text.length() > 60 ? text.substring(0, 60) + "…" : text).append('\n');
            }
            if (sb.length() == 0) {
                java.util.Iterator<String> it = p.keys();
                int n = 0;
                while (it.hasNext() && n < 3) {
                    String k = it.next();
                    sb.append(k).append(": ").append(String.valueOf(p.opt(k))).append('\n');
                    n++;
                }
            }
        } catch (Exception e) {
            return "\n" + p.toString();
        }
        String out = sb.toString().trim();
        return out.isEmpty() ? "" : "\n" + out;
    }

    private static String appLabel(Context c, String pkg) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    private static String host(String url) {
        try {
            String h = android.net.Uri.parse(url).getHost();
            return h == null ? url : h;
        } catch (Exception e) {
            return url;
        }
    }

    private void notifyTask(String str, JSONObject jSONObject) {
        String str2;
        String optString = jSONObject.optString("type");
        JSONObject optJSONObject = jSONObject.optJSONObject("params");
        str2 = describeParams(this, optString, optJSONObject);
        PendingIntent activity = PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592);
        long max = Math.max(1000L, jSONObject.optLong("expiresAt") - System.currentTimeMillis());
        Notification.Builder contentText = builder(this, CH_REQ).setSmallIcon(R.drawable.ic_stat).setContentTitle("طلب من إنست: " + Collector.label(optString)).setContentText("اضغط موافقة للتنفيذ أو رفض للإلغاء");
        Notification.BigTextStyle bigTextStyle = new Notification.BigTextStyle();
        StringBuilder sb = new StringBuilder("إنست يطلب: ");
        sb.append(Collector.label(optString));
        sb.append("\nالجهاز: ").append(Dev.name(this));
        sb.append(str2);
        sb.append(Browser.isBrowser(optString) ? "\nالموافقة تفتح جلسة متصفح مدتها 10 دقائق تظهر على الشاشة، ويمكنك إيقافها بأي وقت." : "ui_plan".equals(optString) ? "\nخطة من عدة خطوات: الموافقة تعرض شاشة بكل الخطوات بالترتيب، ولا يبدأ شيء قبل ضغطك تنفيذ." : Mutation.isMutation(optString) ? "\nمهمة تغيير: الموافقة تعرض شاشة تأكيد باسم الهدف بالضبط، ولا يحدث شيء قبل ضغطك تنفيذ." : "\nالمهمة للقراءة فقط وبتنتهي خلال دقيقة.");
        Notification.Builder addAction = contentText.setStyle(bigTextStyle.bigText(sb.toString())).setContentIntent(activity).setAutoCancel(true).setPriority(1).setDefaults(-1).addAction(new Notification.Action.Builder((Icon) null, "موافقة", approveIntent(str, optString)).build()).addAction(new Notification.Action.Builder((Icon) null, "رفض", act(str, false)).build());
        if (Build.VERSION.SDK_INT >= 26) {
            addAction.setTimeoutAfter(max);
        }
        ((NotificationManager) getSystemService("notification")).notify(str.hashCode(), addAction.build());
    }
}
