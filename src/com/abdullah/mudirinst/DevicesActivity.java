package com.abdullah.mudirinst;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/** أجهزة الحساب: قائمة واضحة، والجهاز اللي في إيدك متعلّم، وفك الربط في الآخر. */
public class DevicesActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout listBox;
    private TextView statusChipHolder;
    private TextView statusLine;
    private TextView unpair;
    private TextView refresh;
    private volatile boolean finished;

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

        root.addView(Ds.headline(this, "أجهزتك"));
        TextView sub = Ds.body(this, "كل جهاز مربوط بحساب صاحبه، ومحدش يقدر يتحكم في جهاز حد.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        root.addView(sub);

        LinearLayout head = Ds.card(this);
        statusLine = Ds.subtitle(this, "…");
        head.addView(statusLine);
        statusChipHolder = Ds.chip(this, "…", "muted");
        LinearLayout chipRow = Ds.row(this);
        chipRow.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        chipRow.addView(statusChipHolder);
        head.addView(chipRow);
        TextView model = Ds.meta(this, "الجهاز ده: " + Build.MANUFACTURER + " " + Build.MODEL);
        model.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        head.addView(model);
        root.addView(head);

        root.addView(Ds.section(this, "هوية الجهاز ده", ""));
        LinearLayout ident = Ds.cardWithRows(this);
        root.addView(ident);
        ident.addView(identRow("اسم الجهاز", Dev.name(this), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final android.widget.EditText input = Ds.field(DevicesActivity.this, "اسم الجهاز");
                input.setText(Dev.name(DevicesActivity.this));
                new AlertDialog.Builder(DevicesActivity.this)
                        .setTitle("اسم الجهاز")
                        .setView(input)
                        .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                Dev.setName(DevicesActivity.this, input.getText().toString());
                                Audit.add(DevicesActivity.this, "dev", "device", "المستخدم",
                                        "اسم الجهاز: " + Dev.name(DevicesActivity.this));
                                recreate();
                            }
                        })
                        .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                        .show();
            }
        }));
        ident.addView(Ds.divider(this));
        String uidValue = "";
        String fpValue = "";
        try {
            uidValue = Auth.uid(this);
            fpValue = Pair.keyFp(this);
        } catch (Exception ignored) {
        }
        final String uid = uidValue;
        ident.addView(identRow("معرّف الجهاز", uid.isEmpty() ? "—" : uid, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyTo(uid);
            }
        }));
        ident.addView(Ds.divider(this));
        final String fp = fpValue;
        ident.addView(identRow("بصمة الحساب", fp.isEmpty() ? "—" : fp, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyTo(fp);
            }
        }));
        ident.addView(Ds.divider(this));
        ident.addView(identRow("إصدار التطبيق", Pair.appVersion(this), null));

        root.addView(Ds.section(this, "الأجهزة المربوطة", ""));
        listBox = Ds.cardWithRows(this);
        root.addView(listBox);

        refresh = Ds.button(this, "تحديث", Ds.BTN_TONAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        rp.setMargins(0, Theme.dp(this, Theme.SP4), 0, 0);
        refresh.setLayoutParams(rp);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });
        root.addView(refresh);

        unpair = Ds.button(this, "فك ربط الجهاز ده", Ds.BTN_OUTLINED);
        unpair.setTextColor(Theme.DANGER);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        up.setMargins(0, Theme.dp(this, Theme.SP2), 0, 0);
        unpair.setLayoutParams(up);
        unpair.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmUnpair();
            }
        });
        root.addView(unpair);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void setStatus(String text, String chip, String tone) {
        statusLine.setText(text);
        statusChipHolder.setText(chip);
        statusChipHolder.setBackground(Ds.shape(Ds.blend(Theme.toneColor(tone), Theme.S1, 0.14f), Theme.R_CHIP, this));
        statusChipHolder.setTextColor(Theme.toneColor(tone));
    }

    private void load() {
        final boolean linked = Pair.linked(this);
        if (!linked) {
            setStatus("الجهاز مش مربوط بأي حساب", "غير مربوط", "warn");
            listBox.removeAllViews();
            listBox.addView(Ds.empty(this, "link", "مفيش ربط",
                    "من شاشة «ربط الجهاز» اعمل كود وابعته لإنست، أو الصق سطر MRKEY.", null, null));
            unpair.setVisibility(View.GONE);
            return;
        }
        unpair.setVisibility(View.VISIBLE);
        setStatus("بقرأ الأجهزة…", "جاري", "muted");
        final Runnable giveUp = new Runnable() {
            @Override
            public void run() {
                if (!finished) {
                    finished = true;
                    setStatus("تعذر قراءة الأجهزة. اتأكد من النت واضغط تحديث.", "خطأ", "danger");
                }
            }
        };
        finished = false;
        h.postDelayed(giveUp, 6000L);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean keyMode = Pair.keyMode(DevicesActivity.this);
                final String fp = Pair.keyFp(DevicesActivity.this);
                String error = null;
                JSONObject all = null;
                String uid = "";
                try {
                    uid = Auth.uid(DevicesActivity.this);
                    String raw = Net.get(DevicesActivity.this, "/owners/" + fp + "/devices").trim();
                    if (!raw.isEmpty() && !"null".equals(raw)) {
                        all = new JSONObject(raw);
                    }
                } catch (Throwable e) {
                    error = String.valueOf(e.getMessage() == null ? e : e.getMessage());
                }
                final JSONObject devices = all;
                final String uidFinal = uid;
                final String err = error;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        if (finished) {
                            return;
                        }
                        finished = true;
                        h.removeCallbacks(giveUp);
                        setStatus(keyMode ? "مربوط بمفتاح إنست" : "مربوط بالكود",
                                keyMode ? "مفتاح" : "كود", "ok");
                        listBox.removeAllViews();
                        if (err != null) {
                            listBox.addView(Ds.empty(DevicesActivity.this, "alert", "تعذر قراءة القايمة", err, null, null));
                            return;
                        }
                        if (devices == null) {
                            listBox.addView(Ds.empty(DevicesActivity.this, "device", "مفيش أجهزة مسجلة",
                                    "أول جهاز يتربط هيبان هنا.", null, null));
                            return;
                        }
                        SimpleDateFormat f = new SimpleDateFormat("d/M HH:mm", Locale.US);
                        Iterator<String> keys = devices.keys();
                        int n = 0;
                        boolean first = true;
                        while (keys.hasNext()) {
                            String id = keys.next();
                            JSONObject d = devices.optJSONObject(id);
                            if (d == null) {
                                continue;
                            }
                            n++;
                            String name = d.optString("name", d.optString("model", "جهاز"));
                            long seen = d.optLong("lastSeen", 0L);
                            String when = seen == 0 ? "آخر ظهور: غير معروف" : "آخر ظهور: " + f.format(new Date(seen));
                            boolean self = id.equals(uidFinal);
                            TextView chip = Ds.chip(DevicesActivity.this, self ? "الجهاز ده" : "جهاز", self ? "accent" : "muted");
                            if (!first) {
                                listBox.addView(Ds.divider(DevicesActivity.this));
                            }
                            listBox.addView(Ds.listRow(DevicesActivity.this, "device", name, when, chip, null));
                            first = false;
                        }
                        if (n == 0) {
                            listBox.addView(Ds.empty(DevicesActivity.this, "device", "مفيش أجهزة مسجلة",
                                    "أول جهاز يتربط هيبان هنا.", null, null));
                        }
                    }
                });
            }
        }).start();
    }

    private LinearLayout identRow(String label, String value, View.OnClickListener onClick) {
        LinearLayout row = Ds.row(this);
        row.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
        row.setMinimumHeight(Theme.dp(this, 56));
        row.addView(Ds.text(this, label, Theme.BODY, Theme.INK, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = Ds.text(this, value, Theme.BODY, Theme.INK2, true);
        v.setMaxLines(1);
        row.addView(v);
        if (onClick != null) {
            row.setOnClickListener(onClick);
        }
        return row;
    }

    private void copyTo(String value) {
        try {
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && value != null && !value.isEmpty()) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("mudir", value));
                Toast.makeText(this, "اتنسخ", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {
        }
    }

    private void confirmUnpair() {
        try {
            new AlertDialog.Builder(this)
                    .setTitle("فك الربط")
                    .setMessage("هيتشال الربط من السيرفر، والجهاز مش هيستقبل أوامر من أي حساب لحد ما تربطه تاني. متأكد؟")
                    .setPositiveButton("فك الربط", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int i) {
                            doUnpair();
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
        } catch (Throwable e) {
            SessLog.add(this, "نافذة فك الربط فشلت: " + e);
            Safe.toast(this, "تعذر فتح نافذة فك الربط");
        }
    }

    private void doUnpair() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    Pair.unpair(DevicesActivity.this);
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final String message = error;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(DevicesActivity.this,
                                message == null ? "تم فك الربط" : "تعذر: " + message, Toast.LENGTH_LONG).show();
                        load();
                    }
                });
            }
        }).start();
    }
}
