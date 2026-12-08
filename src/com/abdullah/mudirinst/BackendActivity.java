package com.abdullah.mudirinst;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** إعدادات الباكند: البلوك بيتحقق منه قبل الحفظ، والرجوع بضغطة. */
public class BackendActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private EditText input;
    private TextView status;
    private TextView apply;
    private TextView revert;
    private LinearLayout currentCard;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Api.init(this);
        getWindow().setStatusBarColor(Theme.BG);
        getWindow().setNavigationBarColor(Theme.BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ds.glassField(this));
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = Ds.column(this);
        root.setPadding(Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP4),
                Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP6));
        scroll.addView(root);
        setContentView(scroll);

        root.addView(Ds.headline(this, "إعدادات الباكند"));
        TextView sub = Ds.body(this, "الصق بلوك الإعدادات اللي إنست بعته. التطبيق بيجرّب القاعدة قبل ما يحفظ، ولو فشل بيرجع زي ما كان.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        root.addView(sub);

        currentCard = Ds.card(this);
        root.addView(currentCard);

        LinearLayout copies = Ds.row(this);
        TextView rules = Ds.button(this, "انسخ القواعد", Ds.BTN_TONAL);
        rules.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        rules.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy("القواعد", Bridge.RULES);
            }
        });
        TextView script = Ds.button(this, "انسخ السكربت", Ds.BTN_TONAL);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        sp.setMarginStart(Theme.dp(this, Theme.SP2));
        script.setLayoutParams(sp);
        script.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy("السكربت", Bridge.SCRIPT);
            }
        });
        copies.addView(rules);
        copies.addView(script);
        root.addView(copies);

        root.addView(Ds.section(this, "البلوك", ""));
        input = Ds.field(this, "db=https://…\nkey=…\ncmd=https://…");
        input.setGravity(Gravity.TOP | Gravity.LEFT);
        input.setTextDirection(View.TEXT_DIRECTION_LTR);
        input.setMinLines(6);
        input.setTextSize(Theme.META);
        root.addView(input, new LinearLayout.LayoutParams(-1, Theme.dp(this, 160)));

        status = Ds.text(this, "", Theme.BODY, Theme.INK2, false);
        status.setPadding(Theme.dp(this, 2), Theme.dp(this, Theme.SP3), 0, 0);
        root.addView(status);

        apply = Ds.button(this, "تحقق واحفظ", Ds.BTN_FILLED);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Theme.dp(this, 52));
        ap.setMargins(0, Theme.dp(this, Theme.SP4), 0, 0);
        apply.setLayoutParams(ap);
        apply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                check();
            }
        });
        root.addView(apply);

        revert = Ds.button(this, "رجوع للإعدادات القديمة", Ds.BTN_OUTLINED);
        revert.setTextColor(Theme.DANGER);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        rp.setMargins(0, Theme.dp(this, Theme.SP2), 0, 0);
        revert.setLayoutParams(rp);
        revert.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                back();
            }
        });
        root.addView(revert);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        currentCard.removeAllViews();
        boolean custom = Cfg.custom(this);
        LinearLayout head = Ds.row(this);
        head.addView(Ds.subtitle(this, custom ? "قاعدة مخصصة" : "الإعدادات الافتراضية"),
                new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(Ds.chip(this, custom ? "مربوط" : "افتراضي", custom ? "ok" : "muted"));
        currentCard.addView(head);
        TextView db = Ds.text(this, custom ? Cfg.db(this) : "قاعدة افتراضية", Theme.META, Theme.INK3, false);
        db.setTextDirection(View.TEXT_DIRECTION_LTR);
        db.setGravity(Gravity.LEFT);
        db.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        currentCard.addView(db);
        String cmd = Cfg.cmd(this);
        if (!cmd.isEmpty()) {
            TextView c = Ds.text(this, cmd, Theme.MICRO, Theme.INK3, false);
            c.setTextDirection(View.TEXT_DIRECTION_LTR);
            c.setGravity(Gravity.LEFT);
            c.setPadding(0, Theme.dp(this, Theme.SP1), 0, 0);
            currentCard.addView(c);
        }
        revert.setEnabled(Cfg.prev(this) != null);
        revert.setAlpha(Cfg.prev(this) != null ? 1f : 0.45f);
    }

    private void say(String text, int color) {
        status.setText(text);
        status.setTextColor(color);
    }

    private JSONObject parse(String text) throws Exception {
        if (text == null || text.trim().isEmpty()) {
            throw new Exception("الصق البلوك الأول");
        }
        JSONObject o = new JSONObject();
        String[] lines = text.replace("\r", "").split("\n");
        for (String raw : lines) {
            String line = raw.trim().replace("\u200f", "").replace("\u200e", "");
            int at = line.indexOf('=');
            if (at <= 0) {
                continue;
            }
            String k = line.substring(0, at).trim().toLowerCase();
            String v = line.substring(at + 1).trim();
            if (k.equals("db") || k.equals("key") || k.equals("cmd") || k.equals("dev") || k.equals("fp")) {
                o.put(k, v);
            }
        }
        String db = o.optString("db");
        if (!db.startsWith("https://") || !db.contains("firebaseio.com")) {
            throw new Exception("رابط القاعدة ناقص أو غلط");
        }
        if (o.optString("key").isEmpty()) {
            throw new Exception("مفتاح الويب ناقص");
        }
        return o;
    }

    private void check() {
        final String text = input.getText().toString();
        final JSONObject cfg;
        try {
            cfg = parse(text);
        } catch (Exception e) {
            say(e.getMessage(), Theme.DANGER);
            return;
        }
        say("بجرب الاتصال بالقاعدة الجديدة…", Theme.INK3);
        apply.setEnabled(false);
        apply.setAlpha(0.45f);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                String note = "";
                JSONObject prev = Cfg.snapshot(BackendActivity.this);
                Cfg.write(BackendActivity.this, cfg);
                try {
                    String uid = Auth.uid(BackendActivity.this);
                    String probe = String.valueOf(System.currentTimeMillis());
                    Net.patch(BackendActivity.this, "/pub/" + uid, "{\"probe\":" + probe + "}");
                    String back = Net.get(BackendActivity.this, "/pub/" + uid + "/probe").trim();
                    if (!probe.equals(back)) {
                        throw new Exception("القاعدة ردت " + back + "، غالبًا القواعد مش متظبطة");
                    }
                    Cfg.savePrev(BackendActivity.this, prev);
                    try {
                        if (!Pair.pairToken(BackendActivity.this).isEmpty()) {
                            Pair.acceptKey(BackendActivity.this, "");
                            note = " واتربط تاني على القاعدة الجديدة.";
                        }
                    } catch (Exception e2) {
                        note = " الربط محتاج «كود جديد» وربط.";
                    }
                } catch (Exception e) {
                    Cfg.restore(BackendActivity.this, prev);
                    String m = e.getMessage();
                    error = "مش اتحفظ. " + (m == null ? e.toString() : m);
                }
                final String fe = error;
                final String fn = note;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        apply.setEnabled(true);
                        apply.setAlpha(1f);
                        render();
                        if (fe != null) {
                            say(fe, Theme.DANGER);
                        } else {
                            say("تم. الباكند اتحقق واتحفظ." + fn, Theme.OK);
                        }
                    }
                });
            }
        }).start();
    }

    private void back() {
        JSONObject prev = Cfg.prev(this);
        if (prev == null) {
            say("مفيش إعدادات قديمة محفوظة", Theme.DANGER);
            return;
        }
        Cfg.restore(this, prev);
        Cfg.savePrev(this, null);
        render();
        say("رجعت للإعدادات القديمة زي ما كانت.", Theme.OK);
    }

    private void copy(String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("mudir", text));
            say("اتنسخ " + label + " (" + text.length() + " حرف)", Theme.OK);
        } catch (Exception e) {
            say("النسخ فشل: " + e.getMessage(), Theme.DANGER);
        }
    }
}
