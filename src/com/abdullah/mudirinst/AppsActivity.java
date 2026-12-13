package com.abdullah.mudirinst;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * إضافة التطبيقات: قائمة كاملة قابلة للبحث، اختيار متعدد بضغطة، ومستوى صلاحية لكل تطبيق.
 *
 * <p>الحالات الثلاث: مسموح بتحكم كامل، مسموح للقراءة بس، ومحمي مش بيتفتح أبدًا.
 */
public class AppsActivity extends Activity {
    private static final int F_ALL = 0;
    private static final int F_ALLOWED = 1;
    private static final int F_PROTECTED = 2;

    private final List<String> labels = new ArrayList<>();
    private final List<String> pkgs = new ArrayList<>();
    private final List<String> blocked = new ArrayList<>();

    private LinearLayout listBox;
    private TextView countLine;
    private EditText search;
    private TextView chipAll;
    private TextView chipAllowed;
    private TextView chipProtected;
    private int filter = F_ALL;
    private static final int PAGE = 40;
    private int limit = PAGE;
    private boolean loaded = false;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        SessLog.add(this, "شاشة التطبيقات: بدأت");
        try {
            buildScreen();
        } catch (Throwable screenError) {
            SessLog.add(this, "شاشة التطبيقات فشلت: " + screenError);
            Crash.note(this, screenError);
            showFailure(screenError);
        }
    }

    /** لو الشاشة نفسها فشلت، نعرض السبب بدل ما التطبيق يقفل. */
    private void showFailure(Throwable error) {
        try {
            ScrollView s = new ScrollView(this);
            s.setBackground(Ds.glassField(this));
            s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            LinearLayout box = Ds.column(this);
            int pad = Theme.dp(this, Theme.SP5);
            box.setPadding(pad, Theme.dp(this, Theme.SP4), pad, Theme.dp(this, Theme.SP6));
            TextView back = Ds.button(this, "رجوع", Ds.BTN_TEXT);
            back.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
            box.addView(back);
            box.addView(Ds.headline(this, "إضافة التطبيقات"));
            box.addView(Ds.empty(this, "shield", "تعذر فتح قائمة التطبيقات",
                    String.valueOf(error), null, null));
            s.addView(box);
            setContentView(s);
        } catch (Throwable ignored) {
        }
    }

    private void buildScreen() {
        getWindow().setStatusBarColor(Theme.BG);
        getWindow().setNavigationBarColor(Theme.BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ds.glassField(this));
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = Ds.column(this);
        int pad = Theme.dp(this, Theme.SP5);
        root.setPadding(pad, Theme.dp(this, Theme.SP4), pad, Theme.dp(this, Theme.SP6));
        scroll.addView(root);

        LinearLayout bar = Ds.row(this);
        TextView back = Ds.button(this, "رجوع", Ds.BTN_TEXT);
        back.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        root.addView(bar);

        root.addView(Ds.headline(this, "إضافة التطبيقات"));
        TextView sub = Ds.body(this, "اختار التطبيقات اللي إنست يقدر يشتغل عليها. الضغط على التطبيق بيضيفه أو بيشيله، والضغط على حالته بيغيّر مستوى الصلاحية.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP4));
        root.addView(sub);

        search = Ds.field(this, "دوّر باسم التطبيق أو الباكدج");
        root.addView(search);

        LinearLayout chips = Ds.row(this);
        chips.setPadding(0, Theme.dp(this, Theme.SP3), 0, 0);
        chipAll = chip("الكل");
        chipAllowed = chip("المسموح");
        chipProtected = chip("المحمي");
        chips.addView(chipAll);
        chips.addView(Ds.hSpacer(this, Theme.SP2));
        chips.addView(chipAllowed);
        chips.addView(Ds.hSpacer(this, Theme.SP2));
        chips.addView(chipProtected);
        root.addView(chips);

        countLine = Ds.meta(this, "");
        countLine.setPadding(0, Theme.dp(this, Theme.SP3), 0, Theme.dp(this, Theme.SP2));
        root.addView(countLine);

        listBox = Ds.column(this);
        root.addView(listBox);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                limit = PAGE;
                render();
            }
        });

        listBox.addView(Ds.empty(this, "shield", "بنجهّز القائمة", "ثانية واحدة…", null, null));
        setContentView(scroll);
        SessLog.add(this, "شاشة التطبيقات: ظهرت");
        load();
    }

    private TextView chip(String label) {
        final int which = label.equals("المسموح") ? F_ALLOWED : (label.equals("المحمي") ? F_PROTECTED : F_ALL);
        final TextView t = Ds.button(this, label, Ds.BTN_OUTLINED);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Theme.dp(this, 40));
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filter = which;
                limit = PAGE;
                render();
            }
        });
        return t;
    }

    /** قراءة قائمة التطبيقات من النظام بتحصل في خيط منفصل، والشاشة تفضل مستجيبة. */
    private void load() {
        SessLog.add(this, "قائمة التطبيقات: بدء التحميل");
        final PackageManager pm = getPackageManager();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<String[]> rows = new ArrayList<>();
                int total = 0;
                try {
                    List<ResolveInfo> apps = pm.queryIntentActivities(
                            new Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER"), 0);
                    if (apps != null) {
                        total = apps.size();
                        for (ResolveInfo ri : apps) {
                            if (ri == null || ri.activityInfo == null || ri.activityInfo.packageName == null) {
                                continue;
                            }
                            String pkg = ri.activityInfo.packageName;
                            String label;
                            try {
                                label = String.valueOf(ri.loadLabel(pm));
                            } catch (Throwable e) {
                                label = pkg;
                            }
                            rows.add(new String[]{label, pkg});
                        }
                    }
                } catch (Throwable e) {
                    SessLog.add(AppsActivity.this, "قائمة التطبيقات فشلت: " + e);
                }
                Collections.sort(rows, new Comparator<String[]>() {
                    @Override
                    public int compare(String[] a, String[] b) {
                        return a[0].compareToIgnoreCase(b[0]);
                    }
                });
                final int count = total;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        labels.clear();
                        pkgs.clear();
                        blocked.clear();
                        for (String[] r : rows) {
                            labels.add(r[0]);
                            pkgs.add(r[1]);
                            blocked.add(Policy.blockedReason(r[1]));
                        }
                        loaded = true;
                        SessLog.add(AppsActivity.this, "قائمة التطبيقات: " + count + " تطبيق");
                        render();
                    }
                });
            }
        }).start();
    }

    private void render() {
        listBox.removeAllViews();
        if (!loaded) {
            listBox.addView(Ds.empty(this, "shield", "بنجهّز القائمة", "ثانية واحدة…", null, null));
            return;
        }
        String q = search == null ? "" : search.getText().toString().trim().toLowerCase();
        int shown = 0;
        int matched = 0;
        java.util.Set<String> allowedNow = Policy.allowed(this);
        int allowedCount = allowedNow.size();
        for (int i = 0; i < pkgs.size(); i++) {
            String pkg = pkgs.get(i);
            String label = labels.get(i);
            boolean isBlocked = blocked.get(i) != null;
            boolean isAllowed = !isBlocked && allowedNow.contains(pkg);
            if (filter == F_ALLOWED && !isAllowed) {
                continue;
            }
            if (filter == F_PROTECTED && !isBlocked) {
                continue;
            }
            if (!q.isEmpty() && !label.toLowerCase().contains(q) && !pkg.toLowerCase().contains(q)) {
                continue;
            }
            matched++;
            if (shown >= limit) {
                continue;
            }
            try {
                listBox.addView(row(label, pkg, isBlocked, isAllowed));
                listBox.addView(Ds.divider(this));
                shown++;
            } catch (Throwable rowError) {
                SessLog.add(this, "صف تطبيق فشل: " + pkg + " " + rowError);
            }
        }
        if (matched == 0) {
            listBox.addView(Ds.empty(this, "shield", "مفيش نتايج",
                    "جرّب كلمة تانية، أو غيّر الفلتر.", null, null));
        } else if (matched > shown) {
            TextView more = Ds.button(this, "المزيد (" + (matched - shown) + " فاضل)", Ds.BTN_OUTLINED);
            more.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    limit += PAGE;
                    render();
                }
            });
            listBox.addView(more);
        }
        int blockedCount = 0;
        for (String b : blocked) {
            if (b != null) {
                blockedCount++;
            }
        }
        countLine.setText(shown + " من " + matched + "، " + allowedCount + " مسموح، " + blockedCount + " محمي");
        styleChip(chipAll, filter == F_ALL);
        styleChip(chipAllowed, filter == F_ALLOWED);
        styleChip(chipProtected, filter == F_PROTECTED);
    }

    private void styleChip(TextView t, boolean on) {
        if (t == null) {
            return;
        }
        t.setTextColor(on ? Theme.ON_ACCENT : Theme.INK2);
        t.setBackground(Ds.shape(on ? Theme.ACCENT : Theme.S1, Theme.R_CHIP, Theme.OUTLINE, this));
    }

    private View row(final String label, final String pkg, final boolean isBlocked, final boolean isAllowed) {
        LinearLayout r = Ds.row(this);
        r.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP2));
        r.setMinimumHeight(Theme.dp(this, 64));
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);

        LinearLayout texts = Ds.column(this);
        TextView nameView = Ds.text(this, label, Theme.BODY, Theme.INK, true);
        nameView.setSingleLine(true);
        nameView.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(nameView);
        TextView pkgView = Ds.text(this, pkg, Theme.META, Theme.INK3, false);
        pkgView.setSingleLine(true);
        pkgView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        pkgView.setTextDirection(View.TEXT_DIRECTION_LTR);
        pkgView.setGravity(android.view.Gravity.RIGHT);
        texts.addView(pkgView);
        r.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));

        // الحالة شكلها شيبس، والإضافة ليها حد وعلامة + بدل نص عايم على الشمال
        final TextView state = Ds.chip(this,
                isBlocked ? "محمي" : (isAllowed
                        ? (Policy.scope(this, pkg) == Policy.SCOPE_CONTROL ? "تحكم كامل" : "قراءة بس")
                        : "+ إضافة"),
                isBlocked ? "muted" : (isAllowed ? "ok" : "accent"));
        state.setMinWidth(Theme.dp(this, 96));
        state.setGravity(android.view.Gravity.CENTER);
        state.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isBlocked) {
                    Safe.toast(AppsActivity.this, "التطبيق ده محمي: بنوك أو دفع أو كلمات سر أو إعدادات.");
                    return;
                }
                if (!Policy.allowed(AppsActivity.this).contains(pkg)) {
                    Policy.add(AppsActivity.this, pkg);
                    Policy.setScope(AppsActivity.this, pkg, Policy.SCOPE_READ);
                } else if (Policy.scope(AppsActivity.this, pkg) == Policy.SCOPE_READ) {
                    Policy.setScope(AppsActivity.this, pkg, Policy.SCOPE_CONTROL);
                } else {
                    Policy.setScope(AppsActivity.this, pkg, Policy.SCOPE_READ);
                }
                Audit.add(AppsActivity.this, pkg, "app_scope", "المستخدم",
                        "المستوى: " + Policy.scopeLabel(AppsActivity.this, pkg));
                render();
            }
        });
        r.addView(state);

        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isBlocked) {
                    Safe.toast(AppsActivity.this, "التطبيق ده محمي ومش بيتفتح أبدًا.");
                    return;
                }
                if (Policy.allowed(AppsActivity.this).contains(pkg)) {
                    Policy.remove(AppsActivity.this, pkg);
                    Audit.add(AppsActivity.this, pkg, "app_scope", "المستخدم", "اتشال من القائمة");
                } else {
                    Policy.add(AppsActivity.this, pkg);
                    Policy.setScope(AppsActivity.this, pkg, Policy.SCOPE_READ);
                    Audit.add(AppsActivity.this, pkg, "app_scope", "المستخدم", "اتضاف للقائمة");
                }
                render();
            }
        });
        return r;
    }
}
