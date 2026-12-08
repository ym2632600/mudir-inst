package com.abdullah.mudirinst;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class AppBubble {
    static AppBubble inst;
    boolean attached;
    final Context ctx;
    final Handler h;
    TextView info;
    final WindowManager.LayoutParams lp;
    long outSince;
    LinearLayout root;
    final Runnable tick;
    final WindowManager wm;

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$show$0(Context context) {
        AppBubble appBubble = inst;
        if (appBubble == null || !appBubble.attached) {
            inst = new AppBubble(context);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void show(final Context context) {
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.abdullah.mudirinst.AppBubble$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                AppBubble.lambda$show$0(context);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void hide() {
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.abdullah.mudirinst.AppBubble$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                AppBubble.lambda$hide$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$hide$1() {
        AppBubble appBubble = inst;
        if (appBubble != null) {
            appBubble.remove();
            inst = null;
        }
    }

    int dp(int i) {
        return Math.round(i * this.ctx.getResources().getDisplayMetrics().density);
    }

    AppBubble(Context context) {
        Handler handler = new Handler(Looper.getMainLooper());
        this.h = handler;
        Runnable runnable = new Runnable() { // from class: com.abdullah.mudirinst.AppBubble.2
            @Override // java.lang.Runnable
            public void run() {
                if (AppBubble.this.attached) {
                    long currentTimeMillis = System.currentTimeMillis();
                    long j = UiSess.until - currentTimeMillis;
                    if (UiSess.pkg == null) {
                        UiSess.end();
                        return;
                    }
                    if (j <= 0) {
                        UiSess.end("انتهت العشر دقائق");
                        return;
                    }
                    if (currentTimeMillis - UiSess.lastAct > 300000) {
                        UiSess.end("خمول 5 دقائق بلا مهام");
                        return;
                    }
                    String foregroundPkg = UiService.foregroundPkg();
                    if (foregroundPkg == null || UiSess.allowed(foregroundPkg) || foregroundPkg.equals(AppBubble.this.ctx.getPackageName())) {
                        AppBubble.this.outSince = 0L;
                    } else if (AppBubble.this.outSince == 0) {
                        AppBubble.this.outSince = currentTimeMillis;
                    } else if (currentTimeMillis - AppBubble.this.outSince > 3000) {
                        UiSess.end("خرج من التطبيق المسموح");
                        return;
                    }
                    AppBubble.this.info.setText("إنست يتحكم في " + UiSess.label + "  " + (j / 60000) + ":" + String.format("%02d", Long.valueOf((j / 1000) % 60)));
                    AppBubble.this.h.postDelayed(this, 1000L);
                }
            }
        };
        this.tick = runnable;
        Context applicationContext = context.getApplicationContext();
        this.ctx = applicationContext;
        WindowManager windowManager = (WindowManager) applicationContext.getSystemService("window");
        this.wm = windowManager;
        Typeface createFromAsset = Typeface.createFromAsset(applicationContext.getAssets(), "Tajawal-Bold.ttf");
        LinearLayout linearLayout = new LinearLayout(applicationContext);
        this.root = linearLayout;
        linearLayout.setOrientation(0);
        this.root.setGravity(16);
        this.root.setLayoutDirection(1);
        this.root.setPadding(dp(12), dp(6), dp(6), dp(6));
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(0xF0222834);
        gradientDrawable.setCornerRadius(dp(22));
        gradientDrawable.setStroke(dp(1), 989855743);
        this.root.setBackground(gradientDrawable);
        this.root.setElevation(dp(10));
        TextView textView = new TextView(applicationContext);
        this.info = textView;
        textView.setTextColor(Theme.INK);
        this.info.setTextSize(12.0f);
        this.info.setTypeface(createFromAsset);
        this.root.addView(this.info, new LinearLayout.LayoutParams(-2, -2));
        Button button = new Button(applicationContext);
        button.setText("إيقاف");
        button.setTextColor(-1);
        button.setTextSize(12.0f);
        button.setTypeface(createFromAsset);
        button.setAllCaps(false);
        GradientDrawable gradientDrawable2 = new GradientDrawable();
        gradientDrawable2.setColor(-41862);
        gradientDrawable2.setCornerRadius(dp(16));
        button.setBackground(gradientDrawable2);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.AppBubble$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                UiSess.end("أوقفها بنفسه");
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(84), dp(48));
        layoutParams.setMarginStart(dp(10));
        this.root.addView(button, layoutParams);
        WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(-2, -2, Build.VERSION.SDK_INT >= 26 ? 2038 : 2002, 168, -3);
        this.lp = layoutParams2;
        layoutParams2.gravity = 8388659;
        layoutParams2.x = dp(12);
        layoutParams2.y = dp(60);
        this.root.setOnTouchListener(new View.OnTouchListener() { // from class: com.abdullah.mudirinst.AppBubble.1
            int sx;
            int sy;
            float tx;
            float ty;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                int action = motionEvent.getAction();
                if (action == 0) {
                    this.sx = AppBubble.this.lp.x;
                    this.sy = AppBubble.this.lp.y;
                    this.tx = motionEvent.getRawX();
                    this.ty = motionEvent.getRawY();
                    UiSess.touch();
                    return true;
                }
                if (action != 2) {
                    return false;
                }
                AppBubble.this.lp.x = this.sx + ((int) (motionEvent.getRawX() - this.tx));
                AppBubble.this.lp.y = Math.max(0, this.sy + ((int) (motionEvent.getRawY() - this.ty)));
                try {
                    AppBubble.this.wm.updateViewLayout(AppBubble.this.root, AppBubble.this.lp);
                } catch (Exception unused) {
                }
                return true;
            }
        });
        try {
            windowManager.addView(this.root, layoutParams2);
            this.attached = true;
            handler.post(runnable);
        } catch (Exception unused) {
            this.attached = false;
        }
    }

    void remove() {
        this.attached = false;
        this.h.removeCallbacksAndMessages(null);
        try {
            this.wm.removeView(this.root);
        } catch (Exception unused) {
        }
    }
}
