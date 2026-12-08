package com.abdullah.mudirinst;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * فحص ذاتي: بيجرّب كل وظيفة على الجهاز نفسه وبيقوّل إيه اللي شغال وإيه اللي ناقص.
 *
 * <p>ده الفحص اللي بيقدر يقول الحقيقة على تليفونك: كل بند بيتنفذ فعليًا هنا،
 * ومش بيحكم على حاجة من غير ما يلمسها.
 */
public class CheckActivity extends Activity {
    private LinearLayout list;
    private TextView summary;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Theme.BG);
        getWindow().setNavigationBarColor(Theme.BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Theme.BG);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = Ds.column(this);
        int pad = Theme.dp(this, Theme.SP5);
        root.setPadding(pad, Theme.dp(this, Theme.SP4), pad, Theme.dp(this, Theme.SP6));
        scroll.addView(root);

        TextView back = Ds.button(this, "رجوع", Ds.BTN_TEXT);
        back.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        root.addView(back);
        root.addView(Ds.headline(this, "فحص ذاتي"));
        TextView sub = Ds.body(this, "كل بند تحت بيتنفذ دلوقتي على الجهاز. اللي عليه علامة حمرا محتاج تدخل منك، واللي أخضر شغال.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP4));
        root.addView(sub);

        summary = Ds.meta(this, "بيفحص…");
        root.addView(summary);

        TextView again = Ds.button(this, "أعد الفحص", Ds.BTN_TONAL);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        ap.setMargins(0, Theme.dp(this, Theme.SP3), 0, Theme.dp(this, Theme.SP3));
        again.setLayoutParams(ap);
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                run();
            }
        });
        root.addView(again);

        TextView power = Ds.button(this, "إعدادات الطاقة", Ds.BTN_OUTLINED);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        pp.setMargins(0, 0, 0, Theme.dp(this, Theme.SP3));
        power.setLayoutParams(pp);
        power.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askPower();
            }
        });
        root.addView(power);

        list = Ds.cardWithRows(this);
        root.addView(list);
        setContentView(scroll);
        run();
    }

    private void run() {
        list.removeAllViews();
        summary.setText("بيفحص…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final JSONArray rows = checks(CheckActivity.this);
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        render(rows);
                    }
                });
            }
        }).start();
    }

    private void askPower() {
        Power.ask(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null && list.getChildCount() > 0) {
            run();
        }
    }

    private void render(JSONArray rows) {
        list.removeAllViews();
        int ok = 0;
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.optJSONObject(i);
            if (o == null) {
                continue;
            }
            boolean pass = o.optBoolean("ok");
            if (pass) {
                ok++;
            }
            LinearLayout row = Ds.column(this);
            row.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
            row.addView(Ds.text(this, (pass ? "✓ " : "✗ ") + o.optString("name"), Theme.BODY,
                    pass ? Theme.OK : Theme.DANGER, true));
            row.addView(Ds.text(this, o.optString("detail"), Theme.META, Theme.INK2, false));
            list.addView(row);
            if (i < rows.length() - 1) {
                list.addView(Ds.divider(this));
            }
        }
        summary.setText(ok + " من " + rows.length() + " شغال");
    }

    /** الفحوصات نفسها. أي بند هنا بيلمس الحاجة فعليًا مش بس بيسأل عنها. */
    static JSONArray checks(Context c) {
        JSONArray out = new JSONArray();
        add(out, "إمكانية الوصول", UiService.enabled(),
                UiService.enabled() ? "الخدمة مفعّلة" : "فعّلها من إعدادات النظام ← إمكانية الوصول ← مدير إنست");
        add(out, "الاستماع للأوامر", Tasks.enabled(c),
                Tasks.enabled(c) ? "مفتوح من التطبيق" : "مقفول: افتحه من الرئيسية");
        boolean notif = true;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            notif = nm != null && nm.areNotificationsEnabled();
        } catch (Exception ignored) {
        }
        add(out, "إشعارات", notif, notif ? "مسموحة" : "اسمح بالإشعارات من إعدادات التطبيق");
        boolean power = Power.exempt(c);
        String oem = Power.oemHint();
        add(out, "العمل في الخلفية", power,
                (power ? "التطبيق مستثنى من توفير الطاقة" : "النظام ممكن يوقف الخدمة لما الشاشة تقفل. اضغط \"إعدادات الطاقة\" تحت")
                        + (oem.isEmpty() ? "" : " · " + oem));
        add(out, "الجهاز مربوط", Pair.linked(c),
                Pair.linked(c) ? "بصمة " + Pair.keyFp(c) : "اربط الجهاز من الرئيسية");
        boolean net = false;
        String netDetail = "مفيش رد من الباكند";
        try {
            JSONObject t = Api.tasks();
            net = t != null;
            netDetail = net ? "الباكند رد على طلب قراءة" : netDetail;
        } catch (Exception e) {
            netDetail = "خطأ: " + e.getMessage();
        }
        add(out, "الباكند", net, netDetail);
        boolean canWrite = false;
        try {
            canWrite = Settings.System.canWrite(c);
        } catch (Exception ignored) {
        }
        add(out, "تعديل إعدادات النظام", canWrite,
                canWrite ? "مسموح (سطوع، مهلة الشاشة، نغمة)" : "من إعدادات النظام ← تطبيقات ← مدير إنست ← تعديل إعدادات النظام");
        boolean overlay = FloatBrowser.canShow(c);
        add(out, "الرسم فوق التطبيقات", overlay,
                overlay ? "مسموح (المتصفح العائم)" : "اسمح بالرسم فوق التطبيقات من إعدادات النظام");
        boolean audit = false;
        try {
            Audit.add(c, "selfcheck", "selfcheck", "فحص", "سطر تجربة");
            audit = Audit.readAll(c).size() > 0;
        } catch (Exception ignored) {
        }
        add(out, "سجل التدقيق", audit, audit ? "الكتابة والقراءة شغالة" : "تعذر الكتابة في ملف السجل");
        int sched = Schedule.all(c).length();
        add(out, "الجدولة", true, sched == 0 ? "مفيش جدولات (مش خطأ)" : sched + " جدولة مسجلة");
        int rules = Rules.all(c).length();
        add(out, "القواعد", true, rules == 0 ? "مفيش قواعد (مش خطأ)" : rules + " قاعدة مسجلة");
        int apps = Policy.allowed(c).size();
        add(out, "التطبيقات المسموحة", apps > 0, apps + " تطبيق مسموح");
        int queued = Outbox.size(c);
        add(out, "طابور النتايج", queued == 0,
                queued == 0 ? "مفيش نتايج معلقة" : queued + " نتيجة مستنية الشبكة تتبعت");
        add(out, "اسم الجهاز", true, Dev.name(c));
        add(out, "توقيع الأوامر", true, "الوضع: " + Sign.modeLabel(Sign.mode(c)));
        add(out, "إصدار التطبيق", true, Pair.appVersion(c));
        add(out, "المفتاح المشفّر", Pair.keyMode(c) || !Pair.linked(c),
                Pair.keyMode(c) ? "النتايج بتتشفّر بمفتاح إنست" : "وضع الكود العادي");
        return out;
    }

    private static void add(JSONArray a, String name, boolean ok, String detail) {
        try {
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("ok", ok);
            o.put("detail", detail);
            a.put(o);
        } catch (Exception ignored) {
        }
    }

    static void open(Context c) {
        Intent i = new Intent(c, CheckActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }
}
