package com.abdullah.mudirinst;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * الشاشة الرئيسية: خمس تبويبات (الرئيسية · الصلاحيات · الوصول · السجل · الإعدادات)
 * بدل سكرول واحد طويل. المنطق زي ما هو، والعرض مبني على {@link Ds}.
 */
public class MainActivity extends Activity {
    private static final int TAB_HOME = 0;
    private static final int TAB_PERMS = 1;
    private static final int TAB_ACCESS = 2;
    private static final int TAB_LOG = 3;
    private static final int TAB_SETTINGS = 4;

    private FrameLayout content;
    private LinearLayout navBar;
    private final List<View> navItems = new ArrayList<>();
    private int tab = TAB_HOME;

    // عناصر بتتحدث مع كل دورة تحديث
    private LinearLayout auditBox;
    private String auditQuery = "";

    private TextView statusText;
    private View statusDot;
    private TextView statusSub;
    private TextView deviceLine;
    private TextView syncLine;
    private Ds.Toggle listenToggle;
    private LinearLayout pendingBox;
    private LinearLayout historyBox;
    private final List<Ds.Ring> rings = new ArrayList<>();
    private final List<Long> ringDeadlines = new ArrayList<>();
    private final List<TextView> ringLabels = new ArrayList<>();

    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean visible = false;
    private String lastSig = "";
    private long lastSync;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Api.init(this);
        // الخلفية بتكمل ورا شريط الحالة، فمفيش شريط بلون تاني يقطعها من فوق
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(0x00000000);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        getWindow().setNavigationBarColor(Theme.BG);

        FrameLayout root = new GlassRoot(this);
        root.setBackground(Ds.glassField(this));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        navBar = buildNav();
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(-1, -2);
        navLp.gravity = Gravity.BOTTOM;
        navLp.setMargins(Theme.dp(this, Theme.SP3), 0, Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP3));
        root.addView(navBar, navLp);
        setContentView(root);
        applyInsets(root);

        try {
            WatcherService.channels(this);
        } catch (Throwable ignored) {
        }
        selectTab(TAB_HOME);
        try {
            if (Tasks.enabled(this)) {
                WatcherService.start(this);
            }
        } catch (Throwable e) {
            SessLog.add(this, "تشغيل الخدمة عند الفتح فشل: " + e);
        }
    }

    private void applyInsets(final View root) {
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = insets.getSystemWindowInsetTop();
                int bottom = insets.getSystemWindowInsetBottom();
                ViewGroup.LayoutParams lp = navBar.getLayoutParams();
                if (lp instanceof FrameLayout.LayoutParams) {
                    ((FrameLayout.LayoutParams) lp).bottomMargin =
                            Theme.dp(MainActivity.this, Theme.SP3) + bottom;
                    navBar.setLayoutParams(lp);
                }
                // المحتوى بيقف قبل الكبسولة: ارتفاعها + هامشها + إنست النظام، فمفيش حاجة تحتها
                content.setPadding(0, top, 0, Theme.dp(MainActivity.this, 76 + Theme.SP3 + Theme.SP4) + bottom);
                return insets;
            }
        });
    }

    // ===== التبويبات =====

    private static final String[] TAB_LABELS = {"الرئيسية", "الصلاحيات", "الوصول", "السجل", "الإعدادات"};
    private static final String[] TAB_ICONS = {"shield", "checklist", "key", "clock", "sliders"};

    private LinearLayout buildNav() {
        LinearLayout bar = Ds.glassRow(this);
        bar.setBackground(Ds.glass(bar, Theme.R_SHEET, true));
        bar.setElevation(Theme.dp(this, 8));
        bar.setPadding(Theme.dp(this, Theme.SP2), Theme.dp(this, Theme.SP3),
                Theme.dp(this, Theme.SP2), Theme.dp(this, Theme.SP3));
        View top = new View(this);
        top.setBackgroundColor(Theme.OUTLINE_SOFT);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            final int index = i;
            LinearLayout item = Ds.column(this);
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(Theme.dp(this, 52));
            item.setPadding(0, Theme.dp(this, 2), 0, Theme.dp(this, 2));
            item.setBackground(Ds.ripple(0x1AFFFFFF, Ds.shape(0x00000000, Theme.R_ROW, this)));
            item.setClickable(true);
            item.setContentDescription(TAB_LABELS[i]);
            android.widget.ImageView icon = new android.widget.ImageView(this);
            icon.setImageDrawable(Icons.of(this, TAB_ICONS[i], Theme.INK3, 22));
            item.addView(icon, new LinearLayout.LayoutParams(Theme.dp(this, 22), Theme.dp(this, 22)));
            TextView label = Ds.text(this, TAB_LABELS[i], Theme.MICRO, Theme.INK3, true);
            label.setPadding(0, Theme.dp(this, 4), 0, 0);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(index);
                }
            });
            bar.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
            navItems.add(item);
        }
        return bar;
    }

    private void paintNav() {
        for (int i = 0; i < navItems.size(); i++) {
            LinearLayout item = (LinearLayout) navItems.get(i);
            boolean active = i == tab;
            android.widget.ImageView icon = (android.widget.ImageView) item.getChildAt(0);
            TextView label = (TextView) item.getChildAt(1);
            icon.setImageDrawable(Icons.of(this, TAB_ICONS[i], active ? Theme.ACCENT : Theme.INK3, 22));
            label.setTextColor(active ? Theme.INK : Theme.INK3);
            item.setBackground(Ds.ripple(0x1AFFFFFF,
                    active ? Ds.glassStrong(item, 14) : Ds.shape(0x00000000, 14, this)));
        }
    }

    private void selectTab(int index) {
        tab = index;
        rings.clear();
        ringDeadlines.clear();
        ringLabels.clear();
        pendingBox = null;
        historyBox = null;
        statusText = null;
        statusDot = null;
        statusSub = null;
        deviceLine = null;
        syncLine = null;
        listenToggle = null;
        paintNav();
        content.removeAllViews();
        View screen;
        switch (index) {
            case TAB_PERMS:
                screen = permsScreen();
                break;
            case TAB_ACCESS:
                screen = accessScreen();
                break;
            case TAB_LOG:
                screen = logScreen();
                break;
            case TAB_SETTINGS:
                screen = settingsScreen();
                break;
            default:
                screen = homeScreen();
                break;
        }
        content.addView(screen);
        if (index == TAB_HOME) {
            refresh();
        }
    }

    private ScrollView scroller() {
        ScrollView s = new ScrollView(this);
        // شفاف عن قصد: خلفية الشاشة (glassField) هي اللي بتدي الزجاج حاجة يعكسها
        s.setBackgroundColor(0x00000000);
        s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        s.setFillViewport(true);
        return s;
    }

    private LinearLayout page() {
        LinearLayout l = Ds.column(this);
        l.setPadding(Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP4),
                Theme.dp(this, Theme.SP5), Theme.dp(this, Theme.SP6));
        return l;
    }

    // ===== الرئيسية =====

    private View homeScreen() {
        ScrollView s = scroller();
        LinearLayout page = page();
        s.addView(page);

        LinearLayout statusRow = Ds.row(this);
        statusRow.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        statusDot = Ds.dot(this, Theme.INK3);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(Theme.dp(this, 12), Theme.dp(this, 12));
        dotLp.setMarginEnd(Theme.dp(this, Theme.SP2));
        statusRow.addView(statusDot, dotLp);
        statusText = Ds.text(this, "…", Theme.HEADLINE, Theme.INK, true);
        statusText.setPadding(0, 0, 0, Theme.dp(this, 2));
        statusRow.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1f));
        page.addView(statusRow);
        statusSub = Ds.text(this, "", Theme.BODY, Theme.INK3, false);
        page.addView(statusSub);

        LinearLayout hero = Ds.card(this);
        Ds.setMargins(hero, 0, Theme.SP5, 0, 0, this);

        listenToggle = new Ds.Toggle(this);
        listenToggle.setChecked(Tasks.enabled(this) && Pair.linked(this), false);
        LinearLayout listen = Ds.switchRow(this, listenToggle, "استقبال المهام",
                "لما يكون مقفول، التطبيق مش بيقرأ أي أمر جديد", Tasks.enabled(this) && Pair.linked(this),
                new Ds.OnToggle() {
                    @Override
                    public void onToggle(boolean on) {
                        setListening(on);
                    }
                });
        hero.addView(listen);
        hero.addView(Ds.divider(this));

        if (!Power.exempt(this)) {
            LinearLayout powerRow = Ds.row(this);
            powerRow.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
            LinearLayout powerCol = Ds.column(this);
            powerCol.addView(Ds.text(this, "النظام ممكن يوقف الخدمة", Theme.BODY, Theme.DANGER, true));
            String oemHint = Power.oemHint();
            powerCol.addView(Ds.text(this, oemHint.isEmpty()
                    ? "التطبيق مش مستثنى من توفير الطاقة، فلما الشاشة تقفل ممكن يتوقف عن استقبال المهام"
                    : "التطبيق مش مستثنى من توفير الطاقة · " + oemHint, Theme.META, Theme.INK3, false));
            powerRow.addView(powerCol, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView allowPower = Ds.button(this, "اسمح", Ds.BTN_TONAL);
            allowPower.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
            allowPower.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Power.ask(MainActivity.this);
                }
            });
            powerRow.addView(allowPower);
            hero.addView(powerRow);
            hero.addView(Ds.divider(this));
        }

        if (Notif.blocked(this)) {
            LinearLayout notifRow = Ds.row(this);
            notifRow.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
            LinearLayout notifCol = Ds.column(this);
            notifCol.addView(Ds.text(this, "الإشعارات مقفولة", Theme.BODY, Theme.DANGER, true));
            notifCol.addView(Ds.text(this, "طلب الموافقة مش هيوصلك، والأمر هيفضل معلق لحد ما تفتح التطبيق",
                    Theme.META, Theme.INK3, false));
            notifRow.addView(notifCol, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView allowNotif = Ds.button(this, "اسمح", Ds.BTN_TONAL);
            allowNotif.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
            allowNotif.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    askNotifications();
                }
            });
            notifRow.addView(allowNotif);
            hero.addView(notifRow);
            hero.addView(Ds.divider(this));
        }

        LinearLayout device = Ds.row(this);
        device.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
        deviceLine = Ds.text(this, "", Theme.BODY, Theme.INK2, false);
        device.addView(deviceLine, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView open = Ds.button(this, "فتح", Ds.BTN_TEXT);
        open.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Safe.open(MainActivity.this, new Intent(MainActivity.this,
                        Pair.linked(MainActivity.this) ? DevicesActivity.class : PairActivity.class));
            }
        });
        device.addView(open);
        hero.addView(device);
        hero.addView(Ds.divider(this));
        LinearLayout kill = Ds.column(this);
        kill.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
        TextView killNote = Ds.text(this, "يقفل استقبال المهام وأي جلسة شغالة دلوقتي",
                Theme.META, Theme.INK3, false);
        killNote.setPadding(0, 0, 0, Theme.dp(this, Theme.SP2));
        kill.addView(killNote);
        TextView killGo = Ds.button(this, "إيقاف فوري", Ds.BTN_DANGER);
        killGo.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
        killGo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                killSwitch();
            }
        });
        kill.addView(killGo);
        hero.addView(kill);
        hero.addView(Ds.divider(this));
        LinearLayout syncRow = Ds.row(this);
        syncRow.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP3),
                Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
        syncLine = Ds.text(this, "", Theme.META, Theme.INK3, false);
        syncLine.setSingleLine(true);
        syncRow.addView(syncLine, new LinearLayout.LayoutParams(0, -2, 1f));
        hero.addView(syncRow);
        page.addView(hero);

        page.addView(Ds.section(this, "تقرير سريع", "من غير ما تستنى أمر"));
        LinearLayout quick = Ds.card(this);
        quick.addView(Ds.body(this, "بنجمع التقرير على الجهاز دلوقتي، ونعرضه هنا وفي سجل التدقيق."));
        // شبكة 2×2: أربع أزرار في صف واحد بتخلي «الواي فاي» أطول من عرض الزر فالنص بيلف جوه الكلمة
        final String[][] qk = {{"battery", "البطارية"}, {"storage", "المساحة"},
                {"memory", "الذاكرة"}, {"wifi", "الواي فاي"}};
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout qrow = Ds.row(this);
            qrow.setPadding(0, rowIndex == 0 ? Theme.dp(this, Theme.SP3) : Theme.dp(this, Theme.SP2), 0, 0);
            for (int col = 0; col < 2; col++) {
                final String qtype = qk[rowIndex * 2 + col][0];
                TextView b = Ds.button(this, qk[rowIndex * 2 + col][1], Ds.BTN_TONAL);
                b.setPadding(Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP2), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
                if (col > 0) {
                    lp.setMargins(Theme.dp(this, Theme.SP2), 0, 0, 0);
                }
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        quickReport(qtype);
                    }
                });
                qrow.addView(b);
            }
            quick.addView(qrow);
        }
        page.addView(quick);

        page.addView(Ds.section(this, "ملخص اليوم", ""));
        LinearLayout today = Ds.card(this);
        String stamp = new java.text.SimpleDateFormat("d/M", java.util.Locale.US).format(new java.util.Date());
        java.util.List<String> lines = Audit.readAll(this);
        int count = 0;
        String last = "—";
        for (String line : lines) {
            if (line.startsWith(stamp)) {
                count++;
                last = line;
            }
        }
        today.addView(Ds.text(this, count == 0 ? "مفيش أوامر النهاردة" : count + " أمر النهاردة", Theme.SUBTITLE, Theme.INK, true));
        TextView lastLine = Ds.text(this, count == 0 ? "أول أمر يوصلك هيبان هنا." : last, Theme.META, Theme.INK3, false);
        lastLine.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        today.addView(lastLine);
        page.addView(today);

        page.addView(Ds.section(this, "بانتظار موافقتك", ""));
        pendingBox = Ds.column(this);
        page.addView(pendingBox);

        page.addView(Ds.section(this, "آخر المهام", ""));
        historyBox = Ds.column(this);
        page.addView(historyBox);
        return s;
    }

    /** يقفل كل حاجة دلوقتي: استقبال المهام، وأي جلسة تحكم أو متصفح شغالة. */
    private void killSwitch() {
        try {
            Tasks.setEnabled(this, false);
            WatcherService.stop(this);
            UiSess.end("إيقاف فوري من المستخدم");
            Sess.end("إيقاف فوري من المستخدم");
            Audit.add(this, "kill", "kill", "المستخدم", "إيقاف فوري: الاستماع والجلسات اتقفلوا");
            SessLog.add(this, "إيقاف فوري من المستخدم");
            Safe.toast(this, "اتوقف كل حاجة. الاستقبال مقفول لحد ما تشغله.");
        } catch (Throwable e) {
            Safe.toast(this, "تعذر الإيقاف: " + e.getMessage());
        }
        refresh();
    }

    /** تقرير محلي فوري: بيتجمع على الجهاز، بيتعرض، وبيتسجل. */
    private void quickReport(final String type) {
        Safe.toast(this, "بجمع " + Collector.label(type) + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text;
                try {
                    org.json.JSONObject r = Collector.run(MainActivity.this, type, new org.json.JSONObject());
                    text = flatten(r, "");
                    Audit.add(MainActivity.this, "quick", type, "المستخدم", "تقرير سريع");
                } catch (Throwable e) {
                    text = "تعذر جمع التقرير: " + e;
                    Audit.add(MainActivity.this, "quick", type, "المستخدم", "فشل: " + e);
                }
                final String body = text;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle(Collector.label(type))
                                .setMessage(body)
                                .setPositiveButton("تمام", (DialogInterface.OnClickListener) null)
                                .setNeutralButton("نسخ", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int which) {
                                        try {
                                            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                                    getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(android.content.ClipData.newPlainText("mudir", body));
                                            Safe.toast(MainActivity.this, "اتنسخ");
                                        } catch (Exception ignored) {
                                        }
                                    }
                                })
                                .show();
                    }
                });
            }
        }).start();
    }

    /** تحويل أي JSON لسطور مقروءة، مهما كان نوع التقرير. */
    static String flatten(Object o, String prefix) {
        StringBuilder sb = new StringBuilder();
        if (o instanceof org.json.JSONObject) {
            org.json.JSONObject j = (org.json.JSONObject) o;
            java.util.Iterator<String> it = j.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = j.opt(k);
                if (v instanceof org.json.JSONObject || v instanceof org.json.JSONArray) {
                    String nested = flatten(v, prefix + k + ".");
                    if (!nested.isEmpty()) {
                        sb.append(nested);
                    }
                } else if (v != null && v != org.json.JSONObject.NULL) {
                    sb.append(prefix).append(k).append(": ").append(String.valueOf(v)).append('\n');
                }
            }
        } else if (o instanceof org.json.JSONArray) {
            org.json.JSONArray a = (org.json.JSONArray) o;
            for (int i = 0; i < a.length() && i < 12; i++) {
                Object v = a.opt(i);
                if (v instanceof org.json.JSONObject || v instanceof org.json.JSONArray) {
                    sb.append(flatten(v, prefix + i + "."));
                } else if (v != null) {
                    sb.append(prefix).append(i).append(": ").append(String.valueOf(v)).append('\n');
                }
            }
            if (a.length() > 12) {
                sb.append(prefix).append("… و").append(a.length() - 12).append(" عنصر كمان\n");
            }
        }
        return sb.toString();
    }

    /** سجل التدقيق مع بحث فوري، الأحدث أولاً. */
    private void renderAudit() {
        if (auditBox == null) {
            return;
        }
        auditBox.removeAllViews();
        java.util.List<String> all = Audit.readAll(this);
        java.util.List<String> shown = new java.util.ArrayList<>();
        String q = auditQuery == null ? "" : auditQuery.trim().toLowerCase();
        for (int i = all.size() - 1; i >= 0 && shown.size() < 60; i--) {
            String line = all.get(i);
            if (q.isEmpty() || line.toLowerCase().contains(q)) {
                shown.add(line);
            }
        }
        if (shown.isEmpty()) {
            auditBox.addView(Ds.empty(this, "shield", q.isEmpty() ? "مفيش أوامر لسه" : "مفيش نتايج",
                    q.isEmpty() ? "كل أمر بيوصل للجهاز بيتسجل هنا: نوعه، وإيه اللي اتحصل، ونتيجته."
                            : "جرّب كلمة تانية: نوع الأمر أو جزء من النتيجة.", null, null));
            return;
        }
        for (int i = 0; i < shown.size(); i++) {
            TextView at = Ds.text(this, shown.get(i), Theme.META, Theme.INK2, false);
            at.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
            auditBox.addView(at);
            if (i < shown.size() - 1) {
                auditBox.addView(Ds.divider(this));
            }
        }
        TextView acl = Ds.dangerButton(this, "مسح سجل التدقيق", 18);
        acl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Audit.clear(MainActivity.this);
                selectTab(TAB_LOG);
            }
        });
        auditBox.addView(acl);
    }

    /** وضع الموافقة لكل نوع أمر، وحد الأوامر في الساعة. */
    private void approvalSection(LinearLayout page) {
        page.addView(Ds.section(this, "الموافقة والتحكم", ""));
        LinearLayout card = Ds.cardWithRows(this);
        for (int i = 0; i < Auto.CATS.length; i++) {
            final String cat = Auto.CATS[i];
            LinearLayout row = Ds.row(this);
            row.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
            row.setMinimumHeight(Theme.dp(this, 56));
            row.addView(Ds.text(this, Auto.CAT_LABELS[i], Theme.BODY, Theme.INK, false),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            final TextView val = Ds.text(this, Auto.modeLabel(Auto.modeOf(this, cat)), Theme.BODY, Theme.INK2, true);
            row.addView(val);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int next = Auto.next(Auto.modeOf(MainActivity.this, cat));
                    Auto.setMode(MainActivity.this, cat, next);
                    val.setText(Auto.modeLabel(next));
                }
            });
            card.addView(row);
            card.addView(Ds.divider(this));
        }
        LinearLayout limit = Ds.row(this);
        limit.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
        limit.setMinimumHeight(Theme.dp(this, 56));
        limit.addView(Ds.text(this, "حد الأوامر في الساعة", Theme.BODY, Theme.INK, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView limitVal = Ds.text(this, String.valueOf(Auto.perHour(this)), Theme.BODY, Theme.INK2, true);
        limit.addView(limitVal);
        limit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int n = Auto.perHour(MainActivity.this);
                int next = n < 60 ? 60 : (n < 120 ? 120 : (n < 300 ? 300 : 30));
                Auto.setPerHour(MainActivity.this, next);
                limitVal.setText(String.valueOf(Auto.perHour(MainActivity.this)));
            }
        });
        card.addView(limit);
        page.addView(card);

        TextView note = Ds.body(this, "اضغط على أي سطر يلف بين أربع حالات: اسألني، نفّذ وبلّغني، نفّذ على طول، ممنوع. الافتراضي إنه يسألك في كل حاجة، والقراءة بس هي اللي ممكن تخليها على طول.");
        note.setPadding(Theme.dp(this, 2), Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP3));
        page.addView(note);
        TextView used = Ds.text(this, "استهلكت " + Auto.usedThisHour(this) + " من " + Auto.perHour(this) + " في الساعة الحالية", Theme.META, Theme.INK3, false);
        used.setPadding(Theme.dp(this, 2), 0, 0, Theme.dp(this, Theme.SP5));
        page.addView(used);
    }

    /** توقيع الأوامر: الوضع، والسر اللي بيتنسخ للي بيكتب الأوامر. */
    private void signSection(LinearLayout page) {
        page.addView(Ds.section(this, "توقيع الأوامر", ""));
        LinearLayout card = Ds.cardWithRows(this);
        page.addView(card);

        LinearLayout modeRow = Ds.row(this);
        modeRow.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
        modeRow.setMinimumHeight(Theme.dp(this, 56));
        modeRow.addView(Ds.text(this, "الوضع", Theme.BODY, Theme.INK, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView modeVal = Ds.text(this, Sign.modeLabel(Sign.mode(this)), Theme.BODY, Theme.INK2, true);
        modeRow.addView(modeVal);
        modeRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = Sign.next(Sign.mode(MainActivity.this));
                Sign.setMode(MainActivity.this, next);
                modeVal.setText(Sign.modeLabel(next));
                Audit.add(MainActivity.this, "sign", "sign", "المستخدم", "وضع التوقيع: " + Sign.modeLabel(next));
            }
        });
        card.addView(modeRow);
        card.addView(Ds.divider(this));

        final TextView secret = Ds.text(this, "••••••••••••••••••••••••••••••••", Theme.META, Theme.INK2, false);
        secret.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
        card.addView(secret);

        LinearLayout actions = Ds.row(this);
        actions.setPadding(Theme.dp(this, 12), 0, Theme.dp(this, 12), Theme.dp(this, Theme.SP2));
        TextView reveal = Ds.button(this, "إظهار", Ds.BTN_TEXT);
        reveal.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
        final boolean[] shown = {false};
        reveal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shown[0] = !shown[0];
                secret.setText(shown[0] ? Sign.secret(MainActivity.this)
                        : "••••••••••••••••••••••••••••••••");
            }
        });
        TextView copy = Ds.button(this, "نسخ", Ds.BTN_TEXT);
        copy.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sign.copy(MainActivity.this, Sign.secret(MainActivity.this));
            }
        });
        TextView rotate = Ds.button(this, "سر جديد", Ds.BTN_TEXT);
        rotate.setTextColor(Theme.DANGER);
        rotate.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        rotate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sign.rotate(MainActivity.this);
                secret.setText(shown[0] ? Sign.secret(MainActivity.this)
                        : "••••••••••••••••••••••••••••••••");
                Safe.toast(MainActivity.this, "سر جديد. أي توقيع قديم بقى مرفوض.");
            }
        });
        actions.addView(reveal);
        actions.addView(copy);
        actions.addView(rotate);
        card.addView(actions);

        TextView note = Ds.body(this, "لو شغّلت التوقيع، اللي بيكتب الأمر لازم يوقّع نص واحد: المعرّف، وبعده النوع، وبعده الوسيطات مرتبة أبجديًا، بينهم علامة |. التوقيع HMAC-SHA256 بالسر ده. الوضع «إلزامي» بيرفض أي أمر من غير توقيع.");
        note.setPadding(Theme.dp(this, 2), Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP4));
        page.addView(note);
    }

    /** الجدولة المحلية: أمر بيتنفذ كل فترة، وبيحترم وضع الموافقة بتاع نوعه. */
    private void scheduleSection(LinearLayout page) {
        page.addView(Ds.section(this, "الجدولة", ""));
        LinearLayout card = Ds.cardWithRows(this);
        page.addView(card);
        org.json.JSONArray all = Schedule.all(this);
        if (all.length() == 0) {
            card.addView(Ds.empty(this, "clock", "مفيش جدولة",
                    "تقدر تخلي التطبيق يبعت لك تقرير البطارية أو المساحة كل فترة، من غير ما تطلبه.",
                    "إضافة جدولة", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            addScheduleDialog();
                        }
                    }));
            return;
        }
        for (int i = 0; i < all.length(); i++) {
            final org.json.JSONObject o = all.optJSONObject(i);
            if (o == null) {
                continue;
            }
            final String id = o.optString("id");
            String type = o.optString("type");
            int every = o.optInt("every", 60);
            String everyText = every >= 1440 ? "كل يوم" : (every >= 60 ? "كل " + (every / 60) + " ساعة" : "كل " + every + " دقيقة");
            long nextAt = o.optLong("next", 0L);
            if (nextAt > 0) {
                everyText = everyText + " · الجاي " + new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
                        .format(new java.util.Date(nextAt));
            }
            TextView del = Ds.button(this, "حذف", Ds.BTN_TEXT);
            del.setTextColor(Theme.DANGER);
            del.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Schedule.remove(MainActivity.this, id);
                    Audit.add(MainActivity.this, id, "sched", "المستخدم", "الجدولة اتشالت");
                    selectTab(TAB_SETTINGS);
                }
            });
            card.addView(Ds.listRow(this, "clock", Collector.label(type),
                    everyText + " · " + Auto.modeLabel(Auto.mode(MainActivity.this, type)), del, null));
            card.addView(Ds.divider(this));
        }
        TextView add = Ds.button(this, "إضافة جدولة", Ds.BTN_TONAL);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        ap.setMargins(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
        add.setLayoutParams(ap);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addScheduleDialog();
            }
        });
        card.addView(add);
    }

    /** القواعد الأوتوماتيكية: شرط على الجهاز، وإجراء لما يتحقق. */
    private void rulesSection(LinearLayout page) {
        page.addView(Ds.section(this, "قواعد أوتوماتيكية", ""));
        LinearLayout card = Ds.cardWithRows(this);
        page.addView(card);
        org.json.JSONArray all = Rules.all(this);
        if (all.length() == 0) {
            card.addView(Ds.empty(this, "alert", "مفيش قواعد",
                    "مثال: لما البطارية تقل عن 20% ابعتلي تقرير، أو لما المساحة الفاضية تقل عن 10% نبهني.",
                    "إضافة قاعدة", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            addRuleDialog();
                        }
                    }));
            return;
        }
        for (int i = 0; i < all.length(); i++) {
            final org.json.JSONObject o = all.optJSONObject(i);
            if (o == null) {
                continue;
            }
            final String id = o.optString("id");
            TextView del = Ds.button(this, "حذف", Ds.BTN_TEXT);
            del.setTextColor(Theme.DANGER);
            del.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Rules.remove(MainActivity.this, id);
                    Audit.add(MainActivity.this, id, "rule", "المستخدم", "القاعدة اتشالت");
                    selectTab(TAB_SETTINGS);
                }
            });
            card.addView(Ds.listRow(this, "alert", Rules.metricLabel(o.optString("metric")),
                    Rules.describe(o), del, null));
            card.addView(Ds.divider(this));
        }
        TextView add = Ds.button(this, "إضافة قاعدة", Ds.BTN_TONAL);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        ap.setMargins(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
        add.setLayoutParams(ap);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addRuleDialog();
            }
        });
        card.addView(add);
    }

    private void addRuleDialog() {
        final String[] metrics = {"battery", "storage", "wifi"};
        final String[] labels = {"البطارية أقل من", "المساحة الفاضية أقل من", "الواي فاي اتصل"};
        new AlertDialog.Builder(this)
                .setTitle("القاعدة على إيه؟")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        final String metric = metrics[which];
                        if ("wifi".equals(metric)) {
                            pickRuleAction(metric, "wifi", 0);
                            return;
                        }
                        final int[] vals = {10, 20, 30, 50};
                        String[] opts = {"10%", "20%", "30%", "50%"};
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("الحد")
                                .setItems(opts, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d2, int j) {
                                        pickRuleAction(metric, "lt", vals[j]);
                                    }
                                })
                                .show();
                    }
                })
                .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                .show();
    }

    private void pickRuleAction(final String metric, final String op, final int value) {
        final String[] actions = {"notify", "battery", "storage", "apps"};
        String[] labels = {"تنبيه بس", "تقرير البطارية", "تقرير المساحة", "فحص التطبيقات"};
        new AlertDialog.Builder(this)
                .setTitle("لما يتحقق، إيه اللي يحصل؟")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Rules.add(MainActivity.this, metric, op, value, actions[which]);
                        Audit.add(MainActivity.this, "rule", metric, "المستخدم",
                                "قاعدة جديدة: " + Rules.actionLabel(actions[which]));
                        selectTab(TAB_SETTINGS);
                    }
                })
                .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                .show();
    }

    private void addScheduleDialog() {
        final String[] types = {"battery", "wifi", "storage", "apps", "apps_storage", "perms_report", "big_files"};
        final String[] labels = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            labels[i] = Collector.label(types[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle("إيه اللي يتجدول؟")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        final String type = types[which];
                        final int[] mins = {15, 60, 240, 1440};
                        String[] opts = {"كل ربع ساعة", "كل ساعة", "كل 4 ساعات", "كل يوم"};
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("كل قد إيه؟")
                                .setItems(opts, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d2, int j) {
                                        Schedule.add(MainActivity.this, type, mins[j]);
                                        Audit.add(MainActivity.this, "sched", type, "المستخدم",
                                                "جدولة كل " + mins[j] + " دقيقة");
                                        selectTab(TAB_SETTINGS);
                                    }
                                })
                                .show();
                    }
                })
                .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                .show();
    }

    private void setListening(boolean on) {
        try {
            Tasks.setEnabled(this, on);
            if (on) {
                WatcherService.start(this);
            } else {
                WatcherService.stop(this);
            }
        } catch (Throwable e) {
            SessLog.add(this, "تشغيل الاستماع فشل: " + e);
            Safe.toast(this, "تعذر تغيير حالة الاستماع: " + e.getMessage());
        }
        refresh();
    }

    // ===== الصلاحيات =====

    private static final class Perm {
        String group;
        String title;
        String why;
        boolean granted;
        String action;
        Runnable run;

        Perm(String group, String title, String why, boolean granted, String action, Runnable run) {
            this.group = group;
            this.title = title;
            this.why = why;
            this.granted = granted;
            this.action = action;
            this.run = run;
        }
    }

    private List<Perm> permissions() {
        List<Perm> list = new ArrayList<>();
        boolean notif;
        if (Build.VERSION.SDK_INT >= 33) {
            notif = checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        } else {
            NotificationManager nm = (NotificationManager) getSystemService("notification");
            notif = nm != null && nm.areNotificationsEnabled();
        }
        list.add(new Perm("أساسي", "الإشعارات", "عشان توصل طلبات الموافقة وتقدر ترد من غير ما تفتح التطبيق", notif, "السماح",
                new Runnable() {
                    @Override
                    public void run() {
                        askNotifications();
                    }
                }));
        boolean battery;
        try {
            PowerManager pm = (PowerManager) getSystemService("power");
            battery = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable e) {
            battery = false;
        }
        list.add(new Perm("أساسي", "تجاهل توفير البطارية", "عشان يفضل متصل ومش يتقفل في الخلفية", battery, "السماح",
                new Runnable() {
                    @Override
                    public void run() {
                        if (!Safe.settings(MainActivity.this, "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                                Uri.parse("package:" + getPackageName()), null)) {
                            Safe.settings(MainActivity.this, "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS",
                                    null, "تعذر فتح إعدادات البطارية");
                        }
                    }
                }));
        if (!Power.oemHint().isEmpty()) {
            list.add(new Perm("أساسي", "بدء تلقائي", "مفيش طريقة نتأكد منها من جوه التطبيق، فافتحها بنفسك مرة واحدة: "
                    + Power.oemHint(), false, "افتح", new Runnable() {
                @Override
                public void run() {
                    Power.autostart(MainActivity.this);
                }
            }));
        }
        list.add(new Perm("أساسي", "العرض فوق التطبيقات", "للمتصفح العائم اللي بيشتغل فوق أي تطبيق", FloatBrowser.canShow(this), "السماح",
                new Runnable() {
                    @Override
                    public void run() {
                        if (!FloatBrowser.canShow(MainActivity.this)) {
                            FloatBrowser.requestPermission(MainActivity.this);
                        }
                    }
                }));
        list.add(new Perm("تحكم", "السماح بالإعدادات المقيدة", "خطوة أولى قبل تفعيل خدمة الوصول، من قائمة ⋮ فوق الشاشة", false, "الإعدادات",
                new Runnable() {
                    @Override
                    public void run() {
                        Safe.settings(MainActivity.this, "android.settings.APPLICATION_DETAILS_SETTINGS",
                                Uri.parse("package:" + getPackageName()), "تعذر فتح إعدادات التطبيق");
                    }
                }));
        list.add(new Perm("تحكم", "خدمة إمكانية الوصول", "بها التطبيق يقرأ الشاشة ويضغط ويكتب، وجوه جلسة موافق عليها بس", UiService.enabled(), "الإعدادات",
                new Runnable() {
                    @Override
                    public void run() {
                        Safe.settings(MainActivity.this, "android.settings.ACCESSIBILITY_SETTINGS", null,
                                "تعذر فتح إعدادات إمكانية الوصول");
                    }
                }));
        boolean files = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager();
        list.add(new Perm("تحكم", "الوصول لكل الملفات", "لفحص التخزين وإدارة الملفات", files, "الإعدادات",
                new Runnable() {
                    @Override
                    public void run() {
                        if (Build.VERSION.SDK_INT >= 30) {
                            Safe.settings(MainActivity.this, "android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION",
                                    null, "تعذر فتح إعدادات الملفات");
                        } else {
                            Safe.toast(MainActivity.this, "الوصول لكل الملفات مش موجود في أندرويد ١٠. التطبيق بيشتغل بالمساحة اللي النظام بيسمح بها.");
                        }
                    }
                }));
        list.add(new Perm("اختياري", "إحصائيات الاستخدام", "لأحجام بيانات التطبيقات وكاشها", Files.usageGranted(this), "الإعدادات",
                new Runnable() {
                    @Override
                    public void run() {
                        Safe.settings(MainActivity.this, "android.settings.USAGE_ACCESS_SETTINGS", null,
                                "تعذر فتح إعدادات إحصائيات الاستخدام");
                    }
                }));
        list.add(new Perm("اختياري", "تعديل إعدادات النظام", "للسطوع ومهلة الشاشة", Settings.System.canWrite(this), "الإعدادات",
                new Runnable() {
                    @Override
                    public void run() {
                        Safe.settings(MainActivity.this, "android.settings.action.MANAGE_WRITE_SETTINGS",
                                Uri.parse("package:" + getPackageName()), "تعذر فتح إعدادات تعديل النظام");
                    }
                }));
        boolean loc = checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == PackageManager.PERMISSION_GRANTED;
        list.add(new Perm("اختياري", "الموقع", "لقراءة اسم شبكة الواي فاي", loc, "السماح",
                new Runnable() {
                    @Override
                    public void run() {
                        requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION"}, 2);
                    }
                }));
        return list;
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            return;
        }
        Intent i = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
        i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
        if (!Safe.open(this, i)) {
            Safe.settings(this, "android.settings.APPLICATION_DETAILS_SETTINGS",
                    Uri.parse("package:" + getPackageName()), "تعذر فتح إعدادات الإشعارات");
        }
    }

    private View permsScreen() {
        ScrollView s = scroller();
        LinearLayout page = page();
        s.addView(page);
        page.addView(Ds.headline(this, "الصلاحيات"));
        TextView sub = Ds.body(this, "كل صلاحية بتطلبها بسبب واحد مكتوب تحتها. اللي ناقص بيتقفل تلقائيًا ومش بيشتغل.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        page.addView(sub);

        List<Perm> all = permissions();
        int granted = 0;
        for (Perm p : all) {
            if (p.granted) {
                granted++;
            }
        }
        LinearLayout prog = Ds.card(this);
        prog.addView(Ds.progress(this, granted, all.size()));
        TextView note = Ds.meta(this, granted == all.size() ? "كل حاجة مظبوطة" : "كمّل اللي ناقص عشان التطبيق يشتغل كامل");
        note.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
        prog.addView(note);
        page.addView(prog);

        String lastGroup = "";
        LinearLayout groupCard = null;
        boolean firstInGroup = true;
        for (final Perm p : all) {
            if (!p.group.equals(lastGroup)) {
                lastGroup = p.group;
                page.addView(Ds.section(this, p.group, ""));
                groupCard = Ds.cardWithRows(this);
                page.addView(groupCard);
                firstInGroup = true;
            }
            TextView chip = Ds.chip(this, p.granted ? "مسموح" : "ناقص", p.granted ? "ok" : "neutral");
            LinearLayout row = Ds.listRow(this, null, p.title, p.why, chip, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    p.run.run();
                }
            });
            if (!firstInGroup) {
                groupCard.addView(Ds.divider(this));
            }
            groupCard.addView(row);
            firstInGroup = false;
        }
        return s;
    }

    // ===== الوصول =====

    private View accessScreen() {
        ScrollView s = scroller();
        LinearLayout page = page();
        s.addView(page);
        page.addView(Ds.headline(this, "الوصول"));
        TextView sub = Ds.body(this, "التطبيقات اللي إنست يقدر يفتحها ومستوى صلاحيته في كل واحد، والدخول المحفوظ، وجلسات المتصفح. كل ده على الهاتف بس.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        page.addView(sub);

        page.addView(Ds.section(this, "التطبيقات المسموح فتحها", String.valueOf(Policy.allowed(this).size())));
        LinearLayout allowCard = Ds.cardWithRows(this);
        page.addView(allowCard);
        PackageManager pm = getPackageManager();
        List<String> allowed = new ArrayList<>(Policy.allowed(this));
        if (allowed.isEmpty()) {
            allowCard.addView(Ds.empty(this, "shield", "مفيش تطبيقات مسموحة",
                    "إنست مش هيقدر يفتح أي تطبيق غير اللي تضيفه هنا. البنوك والدفع وكلمات السر والإعدادات ممنوعة دايمًا.",
                    "إضافة تطبيق", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pickApp();
                        }
                    }));
        } else {
            for (final String pkg : allowed) {
                String label;
                try {
                    label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
                } catch (Exception e) {
                    label = pkg;
                }
                TextView del = Ds.button(this, "حذف", Ds.BTN_TEXT);
                del.setTextColor(Theme.DANGER);
                del.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
                del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Policy.remove(MainActivity.this, pkg);
                        selectTab(TAB_ACCESS);
                    }
                });
                final String appLabel = label;
                String rowSub = Policy.scopeLabel(this, pkg) + "، " + pkg;
                LinearLayout appRow = Ds.listRow(this, "device", appLabel, rowSub, del, null);
                appRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String[] options = {"قراءة بس", "تحكم كامل"};
                        int cur = Policy.scope(MainActivity.this, pkg);
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle(appLabel)
                                .setSingleChoiceItems(options, cur, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int which) {
                                        Policy.setScope(MainActivity.this, pkg, which);
                                        Audit.add(MainActivity.this, pkg, "app_scope", "المستخدم",
                                                "المستوى: " + Policy.scopeLabel(MainActivity.this, pkg));
                                        d.dismiss();
                                        selectTab(TAB_ACCESS);
                                    }
                                })
                                .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                                .show();
                    }
                });
                allowCard.addView(appRow);
                allowCard.addView(Ds.divider(this));
            }
            TextView add = Ds.button(this, "إضافة تطبيق", Ds.BTN_TONAL);
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
            ap.setMargins(Theme.dp(this, 18), Theme.dp(this, Theme.SP3), Theme.dp(this, 18), Theme.dp(this, Theme.SP3));
            add.setLayoutParams(ap);
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickApp();
                }
            });
            allowCard.addView(add);
        }

        page.addView(Ds.section(this, "الدخول المحفوظ", "مشفّر"));
        LinearLayout logins = Ds.cardWithRows(this);
        page.addView(logins);
        List<String> sites = LoginStore.sites(this);
        if (sites.isEmpty()) {
            logins.addView(Ds.empty(this, "key", "مفيش دخول محفوظ",
                    "افتح موقع في المتصفح العائم، اكتب الدخول بنفسك، وبعدها اضغط «حفظ الدخول».", null, null));
        } else {
            for (final String site : sites) {
                TextView del = Ds.button(this, "حذف", Ds.BTN_TEXT);
                del.setTextColor(Theme.DANGER);
                del.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
                del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        LoginStore.delete(MainActivity.this, site);
                        selectTab(TAB_ACCESS);
                    }
                });
                logins.addView(Ds.listRow(this, "link", site, "مشفّر بمفتاح الجهاز", del, null));
                logins.addView(Ds.divider(this));
            }
        }
        LinearLayout cookies = Ds.card(this);
        cookies.addView(Ds.subtitle(this, "جلسات المتصفح"));
        TextView cw = Ds.body(this, "الكوكيز بتاعة المواقع اللي فتحتها. مسحها بيخرجك من كل المواقع.");
        cw.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, Theme.SP3));
        cookies.addView(cw);
        TextView clear = Ds.button(this, "مسح جلسات المتصفح", Ds.BTN_OUTLINED);
        clear.setTextColor(Theme.DANGER);
        clear.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CookieManager.getInstance().removeAllCookies(null);
                CookieManager.getInstance().flush();
                Safe.toast(MainActivity.this, "تم مسح جلسات المتصفح");
            }
        });
        cookies.addView(clear);
        page.addView(cookies);
        return s;
    }

    private void pickApp() {
        SessLog.add(this, "ضغط إضافة تطبيق");
        Safe.open(this, new Intent(this, AppsActivity.class));
    }

    private void pickAppLegacy() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER"), 0);
        final ArrayList<String> labels = new ArrayList<>();
        final ArrayList<String> packages = new ArrayList<>();
        TreeMap<String, String> sorted = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo ri : apps) {
            String pkg = ri.activityInfo.packageName;
            if (Policy.blockedReason(pkg) == null && !Policy.allowed(this).contains(pkg)) {
                sorted.put(ri.loadLabel(pm) + "  (" + pkg + ")", pkg);
            }
        }
        for (Map.Entry<String, String> e : sorted.entrySet()) {
            labels.add(e.getKey());
            packages.add(e.getValue());
        }
        try {
            new AlertDialog.Builder(this)
                    .setTitle("اختر تطبيقًا للسماح")
                    .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int i) {
                            Policy.add(MainActivity.this, packages.get(i));
                            selectTab(TAB_ACCESS);
                        }
                    })
                    .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                    .show();
        } catch (Throwable e) {
            Safe.toast(this, "تعذر فتح قائمة التطبيقات");
        }
    }

    // ===== السجل =====

    private View logScreen() {
        ScrollView s = scroller();
        LinearLayout page = page();
        s.addView(page);
        page.addView(Ds.headline(this, "السجل"));
        TextView sub = Ds.body(this, "كل جلسة متصفح أو تحكم بتتسجل هنا: متى بدأت، وإيه اللي حصل، وليه انتهت. ما بتغادرش الهاتف.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        page.addView(sub);

        String crash = Crash.text(this);
        if (!crash.isEmpty()) {
            LinearLayout c = Ds.card(this);
            c.setBackground(Ds.glassTinted(this, Theme.R_CARD, Theme.DANGER));
            c.addView(Ds.text(this, "آخر خطأ على الجهاز", Theme.SUBTITLE, Theme.INK, true));
            TextView t = Ds.text(this, crash, Theme.META, Theme.INK2, false);
            t.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP3));
            c.addView(t);
            TextView cl = Ds.dangerButton(this, "مسح الخطأ", 0);
            cl.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Crash.clear(MainActivity.this);
                    selectTab(TAB_LOG);
                }
            });
            c.addView(cl);
            page.addView(c);
        }

        TextView diag = Ds.button(this, "تصدير تشخيص", Ds.BTN_TONAL);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        dlp.setMargins(0, 0, 0, Theme.dp(this, Theme.SP3));
        diag.setLayoutParams(dlp);
        diag.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Diag.share(MainActivity.this);
            }
        });
        page.addView(diag);

        page.addView(Ds.section(this, "سجل التدقيق", ""));
        EditText aq = Ds.field(this, "دوّر في السجل: نوع الأمر أو النتيجة");
        aq.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                auditQuery = e.toString();
                renderAudit();
            }
        });
        page.addView(aq);
        auditBox = Ds.cardWithRows(this);
        page.addView(auditBox);
        renderAudit();

        List<String> lines = SessLog.read(this);
        page.addView(Ds.section(this, "سجل الجلسات", lines.isEmpty() ? "" : String.valueOf(lines.size())));
        LinearLayout card = Ds.cardWithRows(this);
        page.addView(card);
        if (lines.isEmpty()) {
            card.addView(Ds.empty(this, "clock", "لسه مفيش حاجة",
                    "أول ما تبدأ جلسة تحكم أو متصفح، هتلاقي تفاصيلها هنا.", null, null));
        } else {
            int from = Math.max(0, lines.size() - 30);
            for (int i = lines.size() - 1; i >= from; i--) {
                TextView t = Ds.text(this, lines.get(i), Theme.META, Theme.INK2, false);
                t.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
                card.addView(t);
                if (i > from) {
                    card.addView(Ds.divider(this));
                }
            }
            TextView clear = Ds.dangerButton(this, "مسح السجل", 18);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    SessLog.clear(MainActivity.this);
                    selectTab(TAB_LOG);
                }
            });
            card.addView(clear);
        }
        return s;
    }

    // ===== الإعدادات =====

    private View settingsScreen() {
        ScrollView s = scroller();
        LinearLayout page = page();
        s.addView(page);
        page.addView(Ds.headline(this, "الإعدادات"));
        TextView sub = Ds.body(this, "الجهاز والباكند والمتصفح العائم.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        page.addView(sub);

        page.addView(Ds.section(this, "الجهاز", ""));
        LinearLayout dev = Ds.card(this);
        dev.addView(Ds.subtitle(this, Pair.linked(this) ? "الجهاز مربوط" : "الجهاز مش مربوط"));
        TextView dline = Ds.body(this, Pair.linked(this)
                ? (Pair.keyMode(this) ? "بمفتاح إنست · بصمة " + Pair.keyFp(this) : "بالكود · بصمة " + Pair.keyFp(this))
                : "اربطه عشان يستقبل المهام");
        dline.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, Theme.SP3));
        dev.addView(dline);
        TextView go = Ds.button(this, Pair.linked(this) ? "أجهزتك" : "ربط الجهاز", Ds.BTN_TONAL);
        go.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Safe.open(MainActivity.this, new Intent(MainActivity.this,
                        Pair.linked(MainActivity.this) ? DevicesActivity.class : PairActivity.class));
            }
        });
        dev.addView(go);
        dev.addView(Ds.divider(this));
        LinearLayout nameRow = Ds.row(this);
        nameRow.setPadding(Theme.dp(this, 18), Theme.dp(this, Theme.SP2), Theme.dp(this, 18), Theme.dp(this, Theme.SP2));
        nameRow.setMinimumHeight(Theme.dp(this, 56));
        nameRow.addView(Ds.text(this, "اسم الجهاز", Theme.BODY, Theme.INK, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView nameValue = Ds.text(this, Dev.name(this), Theme.BODY, Theme.INK2, true);
        nameValue.setSingleLine(true);
        nameValue.setEllipsize(TextUtils.TruncateAt.END);
        nameValue.setTextDirection(View.TEXT_DIRECTION_LTR);
        nameRow.addView(nameValue);
        nameRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final EditText input = Ds.field(MainActivity.this, "اسم الجهاز");
                input.setText(Dev.name(MainActivity.this));
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("اسم الجهاز")
                        .setView(input)
                        .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                Dev.setName(MainActivity.this, input.getText().toString());
                                Audit.add(MainActivity.this, "dev", "device", "المستخدم",
                                        "اسم الجهاز: " + Dev.name(MainActivity.this));
                                selectTab(TAB_SETTINGS);
                            }
                        })
                        .setNegativeButton("إلغاء", (DialogInterface.OnClickListener) null)
                        .show();
            }
        });
        dev.addView(nameRow);
        page.addView(dev);

        page.addView(Ds.section(this, "الباكند", ""));
        LinearLayout back = Ds.card(this);
        back.addView(Ds.subtitle(this, Cfg.custom(this) ? "قاعدة مخصصة" : "الإعدادات الافتراضية"));
        TextView bnote = Ds.body(this, Cfg.custom(this)
                ? "التطبيق متصل بقاعدة Firebase بتاعتك."
                : "من غير بلوك إعدادات، التطبيق مش هيقدر يستقبل أوامر.");
        bnote.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, Theme.SP3));
        back.addView(bnote);
        TextView bgo = Ds.button(this, "إعدادات الباكند", Ds.BTN_TONAL);
        bgo.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
        bgo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Safe.open(MainActivity.this, new Intent(MainActivity.this, BackendActivity.class));
            }
        });
        back.addView(bgo);
        page.addView(back);

        page.addView(Ds.section(this, "المتصفح", ""));
        LinearLayout br = Ds.card(this);
        br.addView(Ds.body(this, "المتصفح العائم بيفتح فوق أي تطبيق، وبيشتغل بجلسة موافق عليها."));
        TextView bshow = Ds.button(this, "إظهار المتصفح العائم", Ds.BTN_TONAL);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        sp.setMargins(0, Theme.dp(this, Theme.SP3), 0, 0);
        bshow.setLayoutParams(sp);
        bshow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    if (FloatBrowser.canShow(MainActivity.this)) {
                        FloatBrowser.ensure(getApplicationContext());
                    } else {
                        FloatBrowser.requestPermission(MainActivity.this);
                    }
                } catch (Throwable e) {
                    SessLog.add(MainActivity.this, "المتصفح العائم فشل: " + e);
                    Safe.toast(MainActivity.this, "تعذر فتح المتصفح العائم: " + e.getMessage());
                }
            }
        });
        br.addView(bshow);
        page.addView(br);

        page.addView(Ds.section(this, "فحص ذاتي", ""));
        LinearLayout chk = Ds.card(this);
        chk.addView(Ds.body(this, "بيفحص كل وظيفة على الجهاز: إمكانية الوصول، الإشعارات، الباكند، السجل، الجدولة، والقواعد — ويقولك إيه الناقص بالضبط."));
        TextView chkGo = Ds.button(this, "افتح الفحص الذاتي", Ds.BTN_TONAL);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        cp.setMargins(0, Theme.dp(this, Theme.SP3), 0, 0);
        chkGo.setLayoutParams(cp);
        chkGo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Safe.open(MainActivity.this, new Intent(MainActivity.this, CheckActivity.class));
            }
        });
        chk.addView(chkGo);
        chk.addView(Ds.divider(this));
        chk.addView(Ds.listRow(this, null, "الأوامر المدعومة",
                "كل نوع بيفهمه التطبيق، مقسّم بنوع الأثر", null, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Safe.open(MainActivity.this, new Intent(MainActivity.this, CommandsActivity.class));
                    }
                }));
        page.addView(chk);

        approvalSection(page);
        signSection(page);
        scheduleSection(page);
        rulesSection(page);

        page.addView(Ds.section(this, "عن التطبيق", ""));
        LinearLayout about = Ds.cardWithRows(this);
        page.addView(about);
        about.addView(Ds.listRow(this, null, "الإصدار", Pair.appVersion(this), null, null));
        about.addView(Ds.divider(this));
        about.addView(Ds.listRow(this, null, "الحزمة", "com.abdullah.mudirinst", null, null));
        about.addView(Ds.divider(this));
        about.addView(Ds.listRow(this, null, "مجاني", "مش للبيع ومش معمول للربح", null, null));
        return s;
    }

    // ===== التحديث =====

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        selectTab(tab);
        tick();
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
    }

    private void tick() {
        if (!visible) {
            return;
        }
        updateRings();
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 1000L);
    }

    private void updateRings() {
        long now = System.currentTimeMillis();
        for (int i = 0; i < rings.size(); i++) {
            long left = ringDeadlines.get(i) - now;
            long total = Math.max(1, ringDeadlines.get(i) - lastSync);
            rings.get(i).setProgress(Math.max(0f, Math.min(1f, left / (float) total)));
            TextView label = ringLabels.get(i);
            if (label != null) {
                label.setText(left <= 0 ? "انتهت" : Math.max(1, left / 1000) + " ث");
                label.setTextColor(left <= 0 ? Theme.DANGER : Theme.INK3);
            }
        }
    }

    private void refresh() {
        if (tab != TAB_HOME) {
            return;
        }
        if (statusText != null) {
            boolean linked = Pair.linked(this);
            boolean enabled = Tasks.enabled(this);
            boolean connected = WatcherService.connected;
            statusText.setTextColor(Theme.INK);
            Ds.setDotTone(statusDot, !linked ? Theme.INK3 : (!enabled ? Theme.WARN : (connected ? Theme.OK : Theme.WARN)));
            if (!linked) {
                statusText.setText("الجهاز مش مربوط");
                statusSub.setText("اربطه بحسابك عشان يستقبل المهام");
                statusSub.setTextColor(Theme.INK3);
            } else if (!enabled) {
                statusText.setText("الاستماع متوقف");
                statusSub.setText("مفيش أوامر بتوصل دلوقتي");
                statusSub.setTextColor(Theme.WARN);
            } else if (connected) {
                statusText.setText("متصل ويستقبل المهام");
                boolean blocked = Notif.blocked(this);
                statusSub.setText(blocked
                        ? "بس الإشعارات مقفولة، فطلبات الموافقة مش هتوصلك"
                        : "كل أمر بيوصلك هنا قبل التنفيذ");
                statusSub.setTextColor(blocked ? Theme.WARN : Theme.OK);
            } else {
                statusText.setText("جاري الاتصال…");
                String why = Health.summary(this);
                statusSub.setText(why.isEmpty() ? "لو فضل كده، اتأكد من النت" : why);
                statusSub.setTextColor(Theme.WARN);
            }
            if (listenToggle != null) {
                listenToggle.setEnabled(linked);
            }
            if (deviceLine != null) {
                deviceLine.setText(linked
                        ? (Pair.keyMode(this) ? "مربوط بمفتاح إنست · " + Pair.keyFp(this)
                        : "مربوط بالكود · " + Pair.keyFp(this))
                        : "مش مربوط بأي حساب");
            }
            if (syncLine != null && lastSync > 0) {
                syncLine.setText("آخر تحديث " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date(lastSync)));
            }
            if (enabled && !connected) {
                try {
                    WatcherService.start(this);
                } catch (Exception ignored) {
                }
            }
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject tasks = Api.tasks();
                    final ArrayList<JSONObject> list = new ArrayList<>();
                    Iterator<String> keys = tasks.keys();
                    while (keys.hasNext()) {
                        String id = keys.next();
                        JSONObject o = tasks.optJSONObject(id);
                        if (o != null) {
                            o.put("id", id);
                            list.add(o);
                        }
                    }
                    Collections.sort(list, new Comparator<JSONObject>() {
                        @Override
                        public int compare(JSONObject a, JSONObject b) {
                            return Long.compare(b.optLong("createdAt"), a.optLong("createdAt"));
                        }
                    });
                    final String sig = tasks.toString();
                    h.post(new Runnable() {
                        @Override
                        public void run() {
                            renderTasks(list, sig);
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void renderTasks(List<JSONObject> list, String sig) {
        lastSync = System.currentTimeMillis();
        String newSig = sig + (lastSync / 5000);
        if (newSig.equals(lastSig) || pendingBox == null || historyBox == null) {
            return;
        }
        lastSig = newSig;
        pendingBox.removeAllViews();
        historyBox.removeAllViews();
        rings.clear();
        ringDeadlines.clear();
        ringLabels.clear();
        SimpleDateFormat fmt = new SimpleDateFormat("d/M HH:mm", Locale.US);
        long now = System.currentTimeMillis();
        int pending = 0;
        int history = 0;
        for (final JSONObject task : list) {
            String status = task.optString("status");
            final String type = task.optString("type");
            final String id = task.optString("id");
            long expires = task.optLong("expiresAt");
            if ((status.isEmpty() || "pending".equals(status)) && now < expires && Collector.allowed(type)) {
                pending++;
                pendingBox.addView(pendingCard(id, type, task.optJSONObject("params"), expires));
            } else if (history < 15) {
                history++;
                historyBox.addView(historyRow(id, type, status, task, fmt));
            }
        }
        if (pending == 0) {
            LinearLayout empty = Ds.card(this);
            empty.addView(Ds.empty(this, "check", "مفيش حاجة مستنية",
                    "أي طلب جديد هيظهر هنا، وبرضه في الإشعارات.", null, null));
            pendingBox.addView(empty);
        }
        if (history == 0) {
            LinearLayout empty = Ds.card(this);
            empty.addView(Ds.empty(this, "clock", "لسه مفيش مهام",
                    "أول أمر يوصلك هيبان هنا بنتيجته.", null, null));
            historyBox.addView(empty);
        }
    }

    private View pendingCard(final String id, String type, JSONObject params, long expires) {
        LinearLayout card = Ds.card(this);
        LinearLayout head = Ds.row(this);
        TextView title = Ds.subtitle(this, Collector.label(type));
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout ringBox = Ds.column(this);
        ringBox.setGravity(Gravity.CENTER);
        Ds.Ring ring = new Ds.Ring(this);
        ringBox.addView(ring, new LinearLayout.LayoutParams(Theme.dp(this, 34), Theme.dp(this, 34)));
        TextView left = Ds.text(this, "", Theme.MICRO, Theme.INK3, true);
        left.setPadding(0, Theme.dp(this, 3), 0, 0);
        ringBox.addView(left);
        head.addView(ringBox, new LinearLayout.LayoutParams(-2, -2));
        rings.add(ring);
        ringDeadlines.add(expires);
        ringLabels.add(left);
        card.addView(head);

        String detail = taskDetail(type, params);
        if (!detail.isEmpty()) {
            TextView body = Ds.text(this, detail, Theme.BODY, Theme.INK2, false);
            body.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP3));
            card.addView(body);
        }

        LinearLayout actions = Ds.row(this);
        TextView no = Ds.button(this, "رفض", Ds.BTN_TONAL);
        no.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        no.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act(id, false);
            }
        });
        TextView yes = Ds.button(this, "موافقة", Ds.BTN_FILLED);
        LinearLayout.LayoutParams yp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        yp.setMarginStart(Theme.dp(this, Theme.SP2));
        yes.setLayoutParams(yp);
        yes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act(id, true);
            }
        });
        actions.addView(no);
        actions.addView(yes);
        card.addView(actions);
        return card;
    }

    private String taskDetail(String type, JSONObject params) {
        if (params == null) {
            return "";
        }
        try {
            if ("ui_plan".equals(type)) {
                return UiPlan.describe(this, params);
            }
            if (Mutation.isMutation(type)) {
                return Mutation.detail(this, type, params);
            }
        } catch (Throwable ignored) {
        }
        StringBuilder sb = new StringBuilder();
        Iterator<String> keys = params.keys();
        int n = 0;
        while (keys.hasNext() && n < 6) {
            String k = keys.next();
            String v = String.valueOf(params.opt(k));
            if (v.length() > 80) {
                v = v.substring(0, 80) + "…";
            }
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(k).append(": ").append(v);
            n++;
        }
        return sb.toString();
    }

    private View historyRow(final String id, final String type, String status, JSONObject task, SimpleDateFormat fmt) {
        String label;
        String tone;
        if ("done".equals(status)) {
            label = "تم";
            tone = "ok";
        } else if ("rejected".equals(status)) {
            label = "مرفوض";
            tone = "danger";
        } else if ("error".equals(status)) {
            label = "خطأ";
            tone = "danger";
        } else if ("expired".equals(status) || "pending".equals(status)) {
            label = "منتهي";
            tone = "warn";
        } else if ("approved".equals(status)) {
            label = "جاري";
            tone = "accent";
        } else {
            label = status;
            tone = "muted";
        }
        TextView chip = Ds.chip(this, label, tone);
        String when = fmt.format(new Date(task.optLong("createdAt")));
        final String pretty = task.optJSONObject("result") != null ? pretty(task.optJSONObject("result")) : task.optString("result", "");
        View.OnClickListener click = pretty.isEmpty() ? null : new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Safe.dialog(MainActivity.this, Collector.label(type), pretty);
            }
        };
        LinearLayout card = Ds.cardWithRows(this);
        card.addView(Ds.listRow(this, null, Collector.label(type), when, chip, click));
        return card;
    }

    private String pretty(JSONObject o) {
        try {
            return o.toString(2);
        } catch (Exception e) {
            return o.toString();
        }
    }

    private void act(final String id, final boolean approve) {
        NotificationManager nm = (NotificationManager) getSystemService("notification");
        if (nm != null) {
            nm.cancel(id.hashCode());
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String result = Tasks.decide(getApplicationContext(), id, approve);
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, result, Toast.LENGTH_SHORT).show();
                        lastSig = "";
                        selectTab(TAB_HOME);
                    }
                });
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == 2 && results.length > 0 && results[0] == 0 && Build.VERSION.SDK_INT >= 29) {
            Toast.makeText(this, "للقراءة من الإشعار اختار الموقع: السماح دائمًا من الإعدادات", Toast.LENGTH_LONG).show();
        }
        selectTab(TAB_PERMS);
    }
}
