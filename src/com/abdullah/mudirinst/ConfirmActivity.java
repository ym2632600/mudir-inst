package com.abdullah.mudirinst;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

/**
 * شاشة التأكيد: مهمة تغيير واحدة، تفاصيلها كاملة، وزرين بس.
 * الشكل بقى شيت واحد مقفول: مين، إيه، على إيه، وبعدين تنفيذ أو إلغاء.
 */
public class ConfirmActivity extends Activity {
    private TextView detail;
    private TextView countdown;
    private TextView go;
    private TextView note;
    private String id;
    private long expiresAt;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        id = getIntent().getStringExtra("id");
        if (id == null) {
            finish();
            return;
        }
        getWindow().setBackgroundDrawable(new ColorDrawable(Theme.BG));
        getWindow().setStatusBarColor(Theme.BG);
        getWindow().setNavigationBarColor(Theme.BG);

        LinearLayout root = Ds.column(this);
        root.setBackgroundColor(Theme.BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP4),
                Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP5));

        TextView brand = Ds.text(this, "تأكيد مهمة", Theme.MICRO, Theme.ACCENT, true);
        brand.setLetterSpacing(0.14f);
        root.addView(brand);

        TextView title = Ds.text(this, "…", Theme.HEADLINE, Theme.INK, true);
        title.setId(android.R.id.title);
        title.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP2));
        root.addView(title);

        countdown = Ds.text(this, "", Theme.META, Theme.INK3, false);
        root.addView(countdown);

        LinearLayout card = Ds.card(this);
        Ds.setMargins(card, 0, Theme.SP4, 0, 0, this);
        ScrollView scroll = new ScrollView(this);
        detail = Ds.text(this, "جاري تحميل التفاصيل…", Theme.SUBTITLE, Theme.INK2, false);
        detail.setTextIsSelectable(true);
        scroll.addView(detail);
        card.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(card, new LinearLayout.LayoutParams(-1, 0, 1f));

        note = Ds.text(this, "التنفيذ بيمشي على الجهاز فورًا ومش بيرجع.", Theme.META, Theme.INK3, false);
        note.setPadding(Theme.dp(this, 2), Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP3));
        root.addView(note);

        LinearLayout actions = Ds.row(this);
        TextView cancel = Ds.button(this, "إلغاء", Ds.BTN_OUTLINED);
        cancel.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 52), 1f));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reject();
            }
        });
        go = Ds.button(this, "تنفيذ", Ds.BTN_DANGER);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, Theme.dp(this, 52), 1f);
        gp.setMarginStart(Theme.dp(this, Theme.SP3));
        go.setLayoutParams(gp);
        go.setEnabled(false);
        go.setAlpha(0.45f);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                execute();
            }
        });
        actions.addView(cancel);
        actions.addView(go);
        root.addView(actions);

        setContentView(root);
        load(title);
    }

    private void load(final TextView title) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text;
                String head = "مهمة تغيير";
                String ownerLine = "";
                boolean ok;
                try {
                    JSONObject task = Api.task(ConfirmActivity.this.id);
                    if (task == null) {
                        throw new IllegalStateException("المهمة غير موجودة أو غير موقّعة");
                    }
                    if (!Tasks.pending(task)) {
                        throw new IllegalStateException("المهمة لم تعد بانتظار القرار");
                    }
                    expiresAt = task.optLong("expiresAt", 0L);
                    if (System.currentTimeMillis() > expiresAt) {
                        throw new IllegalStateException("انتهت مهلة المهمة");
                    }
                    String type = task.optString("type");
                    if (!Mutation.isMutation(type) && !"ui_plan".equals(type)) {
                        throw new IllegalStateException("نوع غير متوقع");
                    }
                    head = Collector.label(type);
                    JSONObject params = task.optJSONObject("params") == null ? new JSONObject() : task.optJSONObject("params");
                    String owner = task.optString("accountName");
                    if (owner.isEmpty()) {
                        owner = Pair.keyMode(ConfirmActivity.this)
                                ? "مفتاح إنست · بصمة " + Pair.keyFp(ConfirmActivity.this)
                                : "ربط بالكود · بصمة " + Pair.keyFp(ConfirmActivity.this);
                    }
                    ownerLine = "من حساب: " + owner + "\n\n";
                    text = ownerLine + ("ui_plan".equals(type)
                            ? UiPlan.describe(ConfirmActivity.this, params)
                            : Mutation.detail(ConfirmActivity.this, type, params));
                    ok = true;
                } catch (Exception e) {
                    text = "لا يمكن تنفيذ المهمة:\n" + e.getMessage();
                    ok = false;
                }
                final String fHead = head;
                final String fText = text;
                final boolean fOk = ok;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        title.setText(fHead);
                        detail.setText(fText);
                        if (fOk) {
                            go.setEnabled(true);
                            go.setAlpha(1f);
                            note.setText("التنفيذ بيمشي على الجهاز فورًا ومش بيرجع.");
                            note.setTextColor(Theme.INK3);
                            tick();
                        } else {
                            go.setEnabled(false);
                            go.setAlpha(0.45f);
                            note.setText("المهمة دي مش قابلة للتنفيذ. اقفل الشاشة.");
                            note.setTextColor(Theme.DANGER);
                        }
                    }
                });
            }
        }).start();
    }

    private void tick() {
        if (expiresAt <= 0) {
            return;
        }
        long left = expiresAt - System.currentTimeMillis();
        if (left <= 0) {
            countdown.setText("انتهت المهلة");
            countdown.setTextColor(Theme.DANGER);
            go.setEnabled(false);
            go.setAlpha(0.45f);
            return;
        }
        countdown.setText("باقي " + (left / 1000) + " ثانية على انتهاء المهلة");
        countdown.setTextColor(left < 15000 ? Theme.WARN : Theme.INK3);
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 1000L);
    }

    private void execute() {
        go.setEnabled(false);
        go.setAlpha(0.45f);
        go.setText("جاري التنفيذ…");
        final Context ctx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text;
                try {
                    JSONObject task = Api.task(ConfirmActivity.this.id);
                    if (task == null || !Tasks.pending(task)) {
                        throw new IllegalStateException("المهمة لم تعد بانتظار القرار");
                    }
                    if (System.currentTimeMillis() > task.optLong("expiresAt", 0L)) {
                        Tasks.set(ConfirmActivity.this.id, "status", "\"expired\"");
                        throw new IllegalStateException("انتهت مهلة المهمة");
                    }
                    String type = task.optString("type");
                    JSONObject params = task.optJSONObject("params") == null ? new JSONObject() : task.optJSONObject("params");
                    Tasks.set(ConfirmActivity.this.id, "decidedAt", String.valueOf(System.currentTimeMillis()));
                    Tasks.set(ConfirmActivity.this.id, "status", "\"approved\"");
                    JSONObject run = "ui_plan".equals(type) ? UiPlan.run(ctx, params) : Mutation.run(ctx, type, params);
                    SessLog.add(ctx, type + " نجح");
                    Tasks.set(ConfirmActivity.this.id, "result", run.toString());
                    Tasks.set(ConfirmActivity.this.id, "status", "\"done\"");
                    text = "تم التنفيذ";
                } catch (Exception e) {
                    try {
                        SessLog.add(ctx, "مهمة تغيير فشلت");
                        Tasks.set(ConfirmActivity.this.id, "error",
                                JSONObject.quote(String.valueOf(e.getMessage() == null ? e : e.getMessage())));
                        Tasks.set(ConfirmActivity.this.id, "status", "\"error\"");
                    } catch (Exception ignored) {
                    }
                    text = "فشل: " + e.getMessage();
                }
                final String f = text;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(ConfirmActivity.this, f, Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
            }
        }).start();
    }

    private void reject() {
        final Context ctx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Tasks.set(ConfirmActivity.this.id, "decidedAt", String.valueOf(System.currentTimeMillis()));
                    Tasks.set(ConfirmActivity.this.id, "status", "\"rejected\"");
                    SessLog.add(ctx, "مهمة تغيير رُفضت من شاشة التأكيد");
                } catch (Exception ignored) {
                }
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        finish();
                    }
                });
            }
        }).start();
    }
}
