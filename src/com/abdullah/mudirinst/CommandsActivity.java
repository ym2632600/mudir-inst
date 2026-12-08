package com.abdullah.mudirinst;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * كل الأوامر اللي التطبيق بيفهمها، مقسّمة حسب نوع الأثر: قراءة، تحكم في الشاشة،
 * متصفح، وتغيير على الجهاز. الصفحة دي مرجع سريع لصاحب الجهاز مش قائمة إعدادات.
 */
public class CommandsActivity extends Activity {

    private static final String[][] GROUPS = {
            {"قراءة بس", "بترجع معلومة ومش بتغيّر حاجة على الجهاز",
                    "wifi battery storage memory network internet device apps app_info browsers ui_read ui_screenshot browser_read browser_screenshot storage_full big_files files_list apps_storage perms_report app_log"},
            {"تحكم في الشاشة", "بتحرّك تطبيق مسموح خطوة بخطوة، وأي تطبيق مش في القائمة بيترفض",
                    "ui_control ui_tap ui_type ui_scroll ui_back ui_close ui_act ui_plan app_test open_app"},
            {"متصفح", "جلسة متصفح على الشاشة، وبتقفل لوحدها بعد ١٠ دقايق",
                    "browser_open browser_click browser_type browser_scroll browser_back browser_close browser_fill_login browser_save_login"},
            {"تغيير على الجهاز", "بتغيّر حاجة فعلية، وكلها بتمر على موافقتك أو على القواعد اللي سمحت بيها",
                    "write_file download_file delete_file move_file uninstall_app install_app set_brightness set_screen_timeout set_ringer set_volume ring_phone"},
    };

    private LinearLayout listBox;
    private EditText search;
    private TextView countLine;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Theme.BG);
        getWindow().setNavigationBarColor(Theme.BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ds.glassField(this));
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
        root.addView(Ds.headline(this, "الأوامر المدعومة"));

        TextView sub = Ds.body(this, "دي كل الأنواع اللي التطبيق بيفهمها من الباكند. أي نوع مش موجود هنا بيترفض قبل التنفيذ. أنواع القراءة بس تقدر تجرّبها من هنا بضغطة وتشوف نتيجتها، من غير أمر ومن غير موافقة، لأنها مش بتغيّر حاجة.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP4));
        root.addView(sub);

        search = Ds.field(this, "دوّر باسم الأمر أو بالنوع");
        root.addView(search);

        countLine = Ds.meta(this, "");
        countLine.setPadding(0, Theme.dp(this, Theme.SP3), 0, Theme.dp(this, Theme.SP3));
        root.addView(countLine);

        listBox = Ds.column(this);
        root.addView(listBox);
        setContentView(scroll);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                render();
            }
        });
        render();
    }

    /** أنواع القراءة بس هي اللي بتشتغل من هنا: مفيش تنفيذ لتغيير من غير أمر وموافقة. */
    private void runOne(final String type) {
        Safe.toast(this, "بجمع " + Collector.label(type) + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text;
                try {
                    org.json.JSONObject r = Collector.run(CommandsActivity.this, type, new org.json.JSONObject());
                    text = MainActivity.flatten(r, "");
                    if (text.trim().isEmpty()) {
                        text = r.toString(2);
                    }
                    Audit.add(CommandsActivity.this, "try", type, "المستخدم", "تجربة أمر من شاشة الأوامر");
                } catch (Throwable e) {
                    text = "فشل: " + e;
                    Audit.add(CommandsActivity.this, "try", type, "المستخدم", "فشلت التجربة: " + e);
                }
                final String out = text.length() > 4000 ? text.substring(0, 4000) + "…" : text;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        Safe.dialog(CommandsActivity.this, Collector.label(type), out);
                    }
                });
            }
        }).start();
    }

    private void render() {
        listBox.removeAllViews();
        String q = search == null ? "" : search.getText().toString().trim().toLowerCase();
        int shown = 0;
        int total = 0;
        for (int gi = 0; gi < GROUPS.length; gi++) {
            String[] group = GROUPS[gi];
            final boolean readOnly = gi == 0;
            String[] types = group[2].split(" ");
            int inGroup = 0;
            LinearLayout card = Ds.cardWithRows(this);
            for (String type : types) {
                total++;
                String label = Collector.label(type);
                if (!q.isEmpty()
                        && !label.toLowerCase().contains(q)
                        && !type.toLowerCase().contains(q)) {
                    continue;
                }
                final String t = type;
                View.OnClickListener tap = readOnly ? new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        runOne(t);
                    }
                } : null;
                card.addView(Ds.listRow(this, null, label, readOnly ? type + " · اضغط للتجربة" : type, null, tap));
                card.addView(Ds.divider(this));
                inGroup++;
                shown++;
            }
            if (inGroup == 0) {
                continue;
            }
            listBox.addView(Ds.section(this, group[0], group[1]));
            listBox.addView(card);
        }
        if (shown == 0) {
            listBox.addView(Ds.empty(this, "search", "مفيش أمر بالاسم ده",
                    "جرّب كلمة من الاسم العربي أو اكتب النوع زي ui_plan.", null, null));
        }
        countLine.setText(shown + " من " + total + " أمر");
    }
}
