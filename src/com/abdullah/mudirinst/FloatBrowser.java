package com.abdullah.mudirinst;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import com.abdullah.mudirinst.BookmarkStore;
import com.abdullah.mudirinst.Sess;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.json.JSONTokener;

/* loaded from: classes.dex */
public class FloatBrowser implements Sess.Host {
    static final float H = 0.52125f;
    static final long IDLE_MS = 120000;
    static final float W = 0.75f;
    static final float X = 0.043055557f;
    static final float Y = 0.045625f;
    static FloatBrowser inst;
    boolean attached;
    LinearLayout body;
    final Typeface bold;
    boolean collapsed;
    LinearLayout content;
    final Context ctx;
    final float density;
    int expH;
    boolean focusActive;
    ImageView grip;
    final Handler h;
    volatile long lastAct;
    volatile CountDownLatch loadLatch;
    TextView logView;
    final WindowManager.LayoutParams lp;
    boolean maximized;
    ProgressBar progress;
    final Typeface regular;
    FrameLayout root;
    final int screenH;
    final int screenW;
    int sh;
    int sw;
    int sx;
    int sy;
    final Runnable tick;
    TextView timerView;
    TextView title;
    TextView urlView;
    WebView web;
    final WindowManager wm;

    void touch() {
        this.lastAct = System.currentTimeMillis();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean canShow(Context context) {
        return Settings.canDrawOverlays(context);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void ensure(final Context context) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            make(context);
            return;
        }
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.lambda$ensure$0(context, countDownLatch);
            }
        });
        try {
            countDownLatch.await(5L, TimeUnit.SECONDS);
        } catch (InterruptedException unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$ensure$0(Context context, CountDownLatch countDownLatch) {
        make(context);
        countDownLatch.countDown();
    }

    static synchronized void make(Context context) {
        synchronized (FloatBrowser.class) {
            FloatBrowser floatBrowser = inst;
            if (floatBrowser == null || !floatBrowser.attached) {
                inst = new FloatBrowser(context);
            }
            Sess.act = inst;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void requestPermission(Context context) {
        try {
            Intent intent = new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(268435456);
            context.startActivity(intent);
        } catch (Throwable e) {
            SessLog.add(context, "فتح إعدادات العرض فوق التطبيقات فشل: " + e);
            Safe.settings(context, "android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + context.getPackageName()), "تعذر فتح إعدادات العرض فوق التطبيقات");
        }
    }

    int dp(int i) {
        return Math.round(i * this.density);
    }

    FloatBrowser(Context context) {
        Handler handler = new Handler(Looper.getMainLooper());
        this.h = handler;
        this.lastAct = System.currentTimeMillis();
        Runnable runnable = new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser.3
            @Override // java.lang.Runnable
            public void run() {
                if (FloatBrowser.this.attached) {
                    long currentTimeMillis = Sess.until - System.currentTimeMillis();
                    if (Sess.until == 0) {
                        FloatBrowser.this.timerView.setText("لا توجد جلسة");
                    } else {
                        if (currentTimeMillis <= 0) {
                            Sess.end("انتهت العشر دقائق");
                            return;
                        }
                        if (System.currentTimeMillis() - FloatBrowser.this.lastAct > FloatBrowser.IDLE_MS) {
                            Sess.end("خمول دقيقتين بلا مهام");
                            return;
                        }
                        FloatBrowser.this.timerView.setText("الجلسة تنتهي بعد " + (currentTimeMillis / 60000) + ":" + String.format("%02d", Long.valueOf((currentTimeMillis / 1000) % 60)));
                    }
                    FloatBrowser.this.h.postDelayed(this, 1000L);
                }
            }
        };
        this.tick = runnable;
        Context applicationContext = context.getApplicationContext();
        this.ctx = applicationContext;
        WindowManager windowManager = (WindowManager) applicationContext.getSystemService("window");
        this.wm = windowManager;
        DisplayMetrics displayMetrics = applicationContext.getResources().getDisplayMetrics();
        this.density = displayMetrics.density;
        int i = displayMetrics.widthPixels;
        this.screenW = i;
        int i2 = displayMetrics.heightPixels;
        this.screenH = i2;
        this.regular = Typeface.createFromAsset(applicationContext.getAssets(), "Tajawal-Medium.ttf");
        Typeface createFromAsset = Typeface.createFromAsset(applicationContext.getAssets(), "Tajawal-Bold.ttf");
        this.bold = createFromAsset;
        FrameLayout frameLayout = new FrameLayout(applicationContext);
        this.root = frameLayout;
        frameLayout.setLayoutDirection(1);
        LinearLayout linearLayout = new LinearLayout(applicationContext);
        this.body = linearLayout;
        linearLayout.setOrientation(1);
        this.body.setBackgroundResource(R.drawable.bg_window);
        this.body.setElevation(dp(10));
        this.root.addView(this.body, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayout2 = new LinearLayout(applicationContext);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(dp(10), 0, dp(6), 0);
        linearLayout2.setBackgroundResource(R.drawable.bg_titlebar);
        TextView textView = new TextView(applicationContext);
        this.title = textView;
        textView.setText("مدير inst");
        this.title.setTextColor(Theme.INK);
        this.title.setTextSize(13.0f);
        this.title.setTypeface(createFromAsset);
        this.title.setSingleLine(true);
        this.title.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(this.title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(ibtn(R.drawable.ic_min, new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatBrowser.this.m22lambda$new$1$comabdullahmudirinstFloatBrowser(view);
            }
        }), new LinearLayout.LayoutParams(dp(44), dp(44)));
        linearLayout2.addView(ibtn(R.drawable.ic_max, new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatBrowser.this.m23lambda$new$2$comabdullahmudirinstFloatBrowser(view);
            }
        }), new LinearLayout.LayoutParams(dp(44), dp(44)));
        linearLayout2.addView(ibtn(R.drawable.ic_close, new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Sess.end("أغلق النافذة بنفسه");
            }
        }), new LinearLayout.LayoutParams(dp(44), dp(44)));
        this.body.addView(linearLayout2, new LinearLayout.LayoutParams(-1, dp(56)));
        linearLayout2.setOnTouchListener(new Drag());
        LinearLayout linearLayout3 = new LinearLayout(applicationContext);
        this.content = linearLayout3;
        linearLayout3.setOrientation(1);
        this.body.addView(this.content, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout4 = new LinearLayout(applicationContext);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(16);
        linearLayout4.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout linearLayout5 = new LinearLayout(applicationContext);
        linearLayout5.setOrientation(1);
        TextView txt = txt("", (int) Theme.MICRO, Theme.INK3, false);
        this.urlView = txt;
        txt.setSingleLine(true);
        this.urlView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        this.urlView.setLayoutDirection(0);
        this.timerView = txt("لا توجد جلسة", (int) Theme.MICRO, Theme.ACCENT, false);
        TextView txt2 = txt("بانتظار الأوامر...", (int) Theme.MICRO, Theme.INK, false);
        this.logView = txt2;
        txt2.setSingleLine(true);
        linearLayout5.addView(this.logView);
        linearLayout5.addView(this.urlView);
        linearLayout5.addView(this.timerView);
        linearLayout4.addView(linearLayout5, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(applicationContext);
        button.setText("إيقاف");
        button.setTextColor(-1);
        button.setTextSize(13.0f);
        button.setTypeface(createFromAsset);
        button.setAllCaps(false);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(-41862);
        gradientDrawable.setCornerRadius(dp(10));
        button.setBackground(gradientDrawable);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Sess.end("أوقفها بنفسه");
            }
        });
        Button button2 = new Button(applicationContext);
        button2.setText("حفظ الدخول");
        button2.setTextColor(Theme.ON_ACCENT);
        button2.setTextSize(12.0f);
        button2.setTypeface(createFromAsset);
        button2.setAllCaps(false);
        GradientDrawable gradientDrawable2 = new GradientDrawable();
        gradientDrawable2.setColor(Theme.ACCENT);
        gradientDrawable2.setCornerRadius(dp(10));
        button2.setBackground(gradientDrawable2);
        button2.setPadding(dp(6), 0, dp(6), 0);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatBrowser.this.m24lambda$new$5$comabdullahmudirinstFloatBrowser(view);
            }
        });
        Button button3 = new Button(applicationContext);
        button3.setText("☆");
        button3.setTextColor(Theme.INK);
        button3.setTextSize(14.0f);
        button3.setTypeface(createFromAsset);
        button3.setAllCaps(false);
        button3.setBackground(gradientDrawable);
        button3.setPadding(0, 0, 0, 0);
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatBrowser.this.m25lambda$new$6$comabdullahmudirinstFloatBrowser(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        layoutParams.setMarginEnd(dp(6));
        linearLayout4.addView(button3, layoutParams);
        Button button4 = new Button(applicationContext);
        button4.setText("العلامات");
        button4.setTextColor(Theme.INK);
        button4.setTextSize(12.0f);
        button4.setTypeface(createFromAsset);
        button4.setAllCaps(false);
        button4.setBackground(gradientDrawable);
        button4.setPadding(dp(6), 0, dp(6), 0);
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatBrowser.this.m26lambda$new$7$comabdullahmudirinstFloatBrowser(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(76), dp(48));
        layoutParams2.setMarginEnd(dp(6));
        linearLayout4.addView(button4, layoutParams2);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(dp(96), dp(48));
        layoutParams3.setMarginEnd(dp(6));
        linearLayout4.addView(button2, layoutParams3);
        linearLayout4.addView(button, new LinearLayout.LayoutParams(dp(76), dp(48)));
        this.content.addView(linearLayout4, new LinearLayout.LayoutParams(-1, -2));
        ProgressBar progressBar = new ProgressBar(applicationContext, null, android.R.attr.progressBarStyleHorizontal);
        this.progress = progressBar;
        progressBar.setMax(100);
        this.progress.setProgressTintList(ColorStateList.valueOf(Theme.ACCENT));
        this.content.addView(this.progress, new LinearLayout.LayoutParams(-1, dp(3)));
        this.web = new WebView(applicationContext);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(this.web, false);
        this.web.setLayerType(1, null);
        WebSettings settings = this.web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(2);
        settings.setSupportMultipleWindows(false);
        this.web.setWebViewClient(new WebViewClient() { // from class: com.abdullah.mudirinst.FloatBrowser.1
            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
                return !Browser.urlAllowed(webResourceRequest.getUrl().toString());
            }

            @Override // android.webkit.WebViewClient
            public WebResourceResponse shouldInterceptRequest(WebView webView, WebResourceRequest webResourceRequest) {
                String scheme = webResourceRequest.getUrl().getScheme();
                if (Browser.urlAllowed(webResourceRequest.getUrl().toString()) || "data".equalsIgnoreCase(scheme) || "about".equalsIgnoreCase(scheme) || "blob".equalsIgnoreCase(scheme)) {
                    return null;
                }
                return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
            }

            @Override // android.webkit.WebViewClient
            public void onPageFinished(WebView webView, String str) {
                FloatBrowser.this.urlView.setText(str);
                CountDownLatch countDownLatch = FloatBrowser.this.loadLatch;
                if (countDownLatch != null) {
                    countDownLatch.countDown();
                }
            }
        });
        this.web.setWebChromeClient(new WebChromeClient() { // from class: com.abdullah.mudirinst.FloatBrowser.2
            @Override // android.webkit.WebChromeClient
            public void onProgressChanged(WebView webView, int i3) {
                FloatBrowser.this.progress.setProgress(i3);
                FloatBrowser.this.progress.setAlpha(i3 >= 100 ? 0.0f : 1.0f);
            }

            @Override // android.webkit.WebChromeClient
            public void onReceivedTitle(WebView webView, String str) {
                if (str == null || str.length() <= 0) {
                    return;
                }
                FloatBrowser.this.title.setText(str);
            }
        });
        this.web.setOnTouchListener(new View.OnTouchListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda12
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FloatBrowser.this.m27lambda$new$8$comabdullahmudirinstFloatBrowser(view, motionEvent);
            }
        });
        this.content.addView(this.web, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        ImageView imageView = new ImageView(applicationContext);
        this.grip = imageView;
        imageView.setImageResource(R.drawable.ic_grip);
        this.grip.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable gradientDrawable3 = new GradientDrawable();
        gradientDrawable3.setColor(0xCC222834);
        gradientDrawable3.setCornerRadii(new float[]{dp(8), dp(8), 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f});
        this.grip.setBackground(gradientDrawable3);
        this.grip.setAlpha(0.55f);
        this.grip.setElevation(dp(12));
        this.root.addView(this.grip, new FrameLayout.LayoutParams(dp(44), dp(44), 85));
        this.grip.setOnTouchListener(new Resize());
        this.root.setOnTouchListener(new View.OnTouchListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda13
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FloatBrowser.this.m28lambda$new$9$comabdullahmudirinstFloatBrowser(view, motionEvent);
            }
        });
        WindowManager.LayoutParams layoutParams4 = new WindowManager.LayoutParams(Math.round(i * W), Math.round(i2 * H), Build.VERSION.SDK_INT >= 26 ? 2038 : 2002, 0x010400a8, -3);
        this.lp = layoutParams4;
        layoutParams4.gravity = 8388659;
        layoutParams4.softInputMode = 16;
        layoutParams4.x = Math.round(i * X);
        layoutParams4.y = Math.round(i2 * Y);
        this.expH = layoutParams4.height;
        windowManager.addView(this.root, layoutParams4);
        this.attached = true;
        handler.post(runnable);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$1$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m22lambda$new$1$comabdullahmudirinstFloatBrowser(View view) {
        toggleCollapsed();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$2$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m23lambda$new$2$comabdullahmudirinstFloatBrowser(View view) {
        toggleMax();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$5$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m24lambda$new$5$comabdullahmudirinstFloatBrowser(View view) {
        touch();
        saveLogin();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$6$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m25lambda$new$6$comabdullahmudirinstFloatBrowser(View view) {
        touch();
        toggleBookmark();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$7$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m26lambda$new$7$comabdullahmudirinstFloatBrowser(View view) {
        touch();
        showBookmarks();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$8$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ boolean m27lambda$new$8$comabdullahmudirinstFloatBrowser(View view, MotionEvent motionEvent) {
        touch();
        if (motionEvent.getActionMasked() != 0) {
            return false;
        }
        activate();
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$new$9$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ boolean m28lambda$new$9$comabdullahmudirinstFloatBrowser(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 4) {
            return false;
        }
        release();
        return false;
    }

    TextView txt(String str, int i, int i2, boolean z) {
        TextView textView = new TextView(this.ctx);
        textView.setText(str);
        textView.setTextSize(i);
        textView.setTextColor(i2);
        textView.setTypeface(z ? this.bold : this.regular);
        return textView;
    }

    ImageButton ibtn(int i, View.OnClickListener onClickListener) {
        ImageButton imageButton = new ImageButton(this.ctx);
        imageButton.setImageResource(i);
        imageButton.setBackground(null);
        imageButton.setOnClickListener(onClickListener);
        return imageButton;
    }

    void toggleCollapsed() {
        touch();
        boolean z = !this.collapsed;
        this.collapsed = z;
        if (z) {
            this.expH = this.lp.height;
            this.content.setVisibility(8);
            this.grip.setVisibility(8);
            this.lp.height = -2;
        } else {
            this.content.setVisibility(0);
            this.grip.setVisibility(0);
            this.lp.height = this.expH;
        }
        upd();
    }

    void toggleMax() {
        touch();
        if (this.collapsed) {
            toggleCollapsed();
        }
        if (this.maximized) {
            this.lp.x = this.sx;
            this.lp.y = this.sy;
            this.lp.width = this.sw;
            this.lp.height = this.sh;
            this.maximized = false;
            this.grip.setVisibility(0);
        } else {
            this.sx = this.lp.x;
            this.sy = this.lp.y;
            this.sw = this.lp.width;
            this.sh = this.lp.height;
            this.lp.x = 0;
            this.lp.y = 0;
            this.lp.width = this.screenW;
            this.lp.height = this.screenH;
            this.maximized = true;
            this.grip.setVisibility(8);
        }
        upd();
    }

    void upd() {
        try {
            if (this.attached) {
                this.wm.updateViewLayout(this.root, this.lp);
            }
        } catch (Exception unused) {
        }
    }

    void activate() {
        if (this.focusActive || !this.attached) {
            return;
        }
        this.focusActive = true;
        this.lp.flags &= -9;
        upd();
        this.root.postDelayed(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m15lambda$activate$10$comabdullahmudirinstFloatBrowser();
            }
        }, 120L);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$activate$10$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m15lambda$activate$10$comabdullahmudirinstFloatBrowser() {
        if (this.focusActive) {
            InputMethodManager inputMethodManager = (InputMethodManager) this.ctx.getSystemService("input_method");
            View findFocus = this.root.findFocus();
            if (inputMethodManager == null || findFocus == null || !findFocus.onCheckIsTextEditor()) {
                return;
            }
            inputMethodManager.restartInput(findFocus);
        }
    }

    void release() {
        if (this.focusActive) {
            this.focusActive = false;
            try {
                InputMethodManager inputMethodManager = (InputMethodManager) this.ctx.getSystemService("input_method");
                if (inputMethodManager != null) {
                    inputMethodManager.hideSoftInputFromWindow(this.root.getWindowToken(), 0);
                }
            } catch (Exception unused) {
            }
            try {
                this.web.clearFocus();
            } catch (Exception unused2) {
            }
            this.lp.flags |= 8;
            upd();
        }
    }

    /* loaded from: classes.dex */
    class Drag implements View.OnTouchListener {
        int startX;
        int startY;
        float tx;
        float ty;

        Drag() {
        }

        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View view, MotionEvent motionEvent) {
            int action = motionEvent.getAction();
            if (action == 0) {
                FloatBrowser.this.touch();
                this.startX = FloatBrowser.this.lp.x;
                this.startY = FloatBrowser.this.lp.y;
                this.tx = motionEvent.getRawX();
                this.ty = motionEvent.getRawY();
                FloatBrowser.this.upd();
                return true;
            }
            if (action != 2) {
                return false;
            }
            if (FloatBrowser.this.maximized) {
                return true;
            }
            FloatBrowser.this.lp.x = this.startX + ((int) (motionEvent.getRawX() - this.tx));
            FloatBrowser.this.lp.y = Math.max(0, this.startY + ((int) (motionEvent.getRawY() - this.ty)));
            FloatBrowser.this.upd();
            return true;
        }
    }

    /* loaded from: classes.dex */
    class Resize implements View.OnTouchListener {
        int startH;
        int startW;
        float tx;
        float ty;

        Resize() {
        }

        @Override // android.view.View.OnTouchListener
        public boolean onTouch(View view, MotionEvent motionEvent) {
            int action = motionEvent.getAction();
            if (action == 0) {
                FloatBrowser.this.touch();
                this.startW = FloatBrowser.this.lp.width;
                this.startH = FloatBrowser.this.lp.height;
                this.tx = motionEvent.getRawX();
                this.ty = motionEvent.getRawY();
                return true;
            }
            if (action != 2) {
                return false;
            }
            FloatBrowser.this.lp.width = Math.max(FloatBrowser.this.dp(320), Math.min(this.startW + ((int) (motionEvent.getRawX() - this.tx)), FloatBrowser.this.screenW));
            FloatBrowser.this.lp.height = Math.max(FloatBrowser.this.dp(320), Math.min(this.startH + ((int) (motionEvent.getRawY() - this.ty)), (int) (FloatBrowser.this.screenH * 0.95f)));
            FloatBrowser.this.upd();
            return true;
        }
    }

    void toggleBookmark() {
        String url = this.web.getUrl();
        if (url == null || url.isEmpty() || "about:blank".equals(url)) {
            Toast.makeText(this.ctx, "لا توجد صفحة مفتوحة", 0).show();
        } else if (BookmarkStore.has(this.ctx, url)) {
            BookmarkStore.remove(this.ctx, url);
            Toast.makeText(this.ctx, "اتشالت من العلامات", 0).show();
        } else {
            BookmarkStore.add(this.ctx, this.web.getTitle(), url);
            Toast.makeText(this.ctx, "اتحفظت في العلامات", 0).show();
        }
    }

    void showBookmarks() {
        List<BookmarkStore.Bm> list = BookmarkStore.list(this.ctx);
        LinearLayout linearLayout = new LinearLayout(this.ctx);
        linearLayout.setOrientation(1);
        int dp = dp(8);
        linearLayout.setPadding(dp, dp, dp, dp);
        if (list.isEmpty()) {
            linearLayout.addView(txt("لا توجد علامات بعد. اضغط ☆ لحفظ الصفحة الحالية.", 13, Theme.INK3, false));
        }
        final AlertDialog create = new AlertDialog.Builder(this.ctx).setTitle("العلامات المرجعية").setView(linearLayout).setNegativeButton("إغلاق", (DialogInterface.OnClickListener) null).create();
        for (final BookmarkStore.Bm bm : list) {
            LinearLayout linearLayout2 = new LinearLayout(this.ctx);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.setPadding(0, dp(6), 0, dp(6));
            TextView txt = txt(bm.title + "\n" + bm.url, 12, Theme.INK, false);
            txt.setMaxLines(2);
            txt.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout2.addView(txt, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button button = new Button(this.ctx);
            button.setText("فتح");
            button.setTextSize(12.0f);
            button.setAllCaps(false);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda14
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FloatBrowser.this.m33lambda$showBookmarks$11$comabdullahmudirinstFloatBrowser(create, bm, view);
                }
            });
            linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(56), dp(34)));
            Button button2 = new Button(this.ctx);
            button2.setText("حذف");
            button2.setTextSize(12.0f);
            button2.setAllCaps(false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda15
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FloatBrowser.this.m34lambda$showBookmarks$12$comabdullahmudirinstFloatBrowser(bm, create, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(56), dp(34));
            layoutParams.setMarginStart(dp(6));
            linearLayout2.addView(button2, layoutParams);
            linearLayout.addView(linearLayout2);
        }
        create.show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$showBookmarks$11$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m33lambda$showBookmarks$11$comabdullahmudirinstFloatBrowser(AlertDialog alertDialog, BookmarkStore.Bm bm, View view) {
        alertDialog.dismiss();
        if (!Browser.urlAllowed(bm.url)) {
            Toast.makeText(this.ctx, "عنوان غير مسموح", 0).show();
        } else {
            touch();
            this.web.loadUrl(bm.url);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$showBookmarks$12$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m34lambda$showBookmarks$12$comabdullahmudirinstFloatBrowser(BookmarkStore.Bm bm, AlertDialog alertDialog, View view) {
        BookmarkStore.remove(this.ctx, bm.url);
        alertDialog.dismiss();
        showBookmarks();
    }

    @Override // com.abdullah.mudirinst.Sess.Host
    public void finishSession() {
        this.h.post(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m21lambda$finishSession$13$comabdullahmudirinstFloatBrowser();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$finishSession$13$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m21lambda$finishSession$13$comabdullahmudirinstFloatBrowser() {
        String str;
        if (this.attached) {
            Context context = this.ctx;
            StringBuilder sb = new StringBuilder("انتهت جلسة المتصفح");
            if (Sess.why.isEmpty()) {
                str = "";
            } else {
                str = " (" + Sess.why + ")";
            }
            sb.append(str);
            SessLog.add(context, sb.toString());
        }
        try {
            this.web.loadUrl("about:blank");
            this.web.clearHistory();
            CookieManager.getInstance().flush();
        } catch (Exception unused) {
        }
        this.attached = false;
        if (Sess.act == this) {
            Sess.act = null;
        }
        Sess.until = 0L;
        this.h.removeCallbacksAndMessages(null);
        try {
            this.wm.removeView(this.root);
        } catch (Exception unused2) {
        }
        try {
            this.web.destroy();
        } catch (Exception unused3) {
        }
        if (inst == this) {
            inst = null;
        }
    }

    void ui(Runnable runnable) {
        this.h.post(runnable);
    }

    String evalJs(String str, JSONObject jSONObject) throws Exception {
        final String replace = Api.read(this.ctx.getAssets().open("js/" + str)).replace("PARAMS", jSONObject == null ? "{}" : jSONObject.toString());
        final String[] strArr = new String[1];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m17lambda$evalJs$15$comabdullahmudirinstFloatBrowser(replace, strArr, countDownLatch);
            }
        });
        if (!countDownLatch.await(20L, TimeUnit.SECONDS)) {
            throw new IOException("js timeout");
        }
        String str2 = strArr[0];
        if (str2 == null) {
            str2 = "null";
        }
        Object nextValue = new JSONTokener(str2).nextValue();
        if (!(nextValue instanceof String)) {
            throw new IOException("bad js result");
        }
        return (String) nextValue;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$evalJs$14(String[] strArr, CountDownLatch countDownLatch, String str) {
        strArr[0] = str;
        countDownLatch.countDown();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$evalJs$15$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m17lambda$evalJs$15$comabdullahmudirinstFloatBrowser(String str, final String[] strArr, final CountDownLatch countDownLatch) {
        this.web.evaluateJavascript(str, new ValueCallback() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda21
            @Override // android.webkit.ValueCallback
            public final void onReceiveValue(Object obj) {
                FloatBrowser.lambda$evalJs$14(strArr, countDownLatch, (String) obj);
            }
        });
    }

    JSONObject open(final String str) throws Exception {
        if (!Browser.urlAllowed(str)) {
            throw new IllegalArgumentException("https only (http allowed only for private LAN addresses)");
        }
        CountDownLatch countDownLatch = new CountDownLatch(1);
        this.loadLatch = countDownLatch;
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m29lambda$open$16$comabdullahmudirinstFloatBrowser(str);
            }
        });
        boolean await = countDownLatch.await(25L, TimeUnit.SECONDS);
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("loaded", await);
        final String[] strArr = new String[2];
        final CountDownLatch countDownLatch2 = new CountDownLatch(1);
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m30lambda$open$17$comabdullahmudirinstFloatBrowser(strArr, countDownLatch2);
            }
        });
        countDownLatch2.await(5L, TimeUnit.SECONDS);
        jSONObject.put("url", strArr[0]);
        jSONObject.put("title", strArr[1]);
        return jSONObject;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$open$16$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m29lambda$open$16$comabdullahmudirinstFloatBrowser(String str) {
        this.logView.setText("فتح: " + str);
        this.web.loadUrl(str);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$open$17$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m30lambda$open$17$comabdullahmudirinstFloatBrowser(String[] strArr, CountDownLatch countDownLatch) {
        strArr[0] = this.web.getUrl();
        strArr[1] = this.web.getTitle();
        countDownLatch.countDown();
    }

    void settle() {
        try {
            Thread.sleep(1500L);
        } catch (InterruptedException unused) {
        }
    }

    JSONObject screenshot() throws Exception {
        if (new JSONObject(evalRaw("(function(){function w(d,o){o.push(d);[].slice.call(d.querySelectorAll('iframe,frame')).forEach(function(f){try{if(f.contentDocument)w(f.contentDocument,o);}catch(e){}});return o;}var bad=false;w(document,[]).forEach(function(d){[].slice.call(d.querySelectorAll('[data-pa-secret]')).forEach(function(e){if((e.type||'')!=='password'&&e.value&&(e.name||e.id||'').toString().match(/pass|pwd|pw/i))bad=true;});});return JSON.stringify({bad:bad});})()")).optBoolean("bad")) {
            throw new IOException("screenshot refused: a saved password is visible on the page");
        }
        final String[] strArr = new String[1];
        final int[] iArr = new int[2];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m32lambda$screenshot$18$comabdullahmudirinstFloatBrowser(strArr, iArr, countDownLatch);
            }
        });
        countDownLatch.await(10L, TimeUnit.SECONDS);
        if (strArr[0] == null) {
            throw new IOException("screenshot failed");
        }
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("format", "jpeg_base64");
        jSONObject.put("width", iArr[0]);
        jSONObject.put("height", iArr[1]);
        jSONObject.put("image", strArr[0]);
        return jSONObject;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$screenshot$18$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m32lambda$screenshot$18$comabdullahmudirinstFloatBrowser(String[] strArr, int[] iArr, CountDownLatch countDownLatch) {
        ByteArrayOutputStream byteArrayOutputStream;
        try {
            int width = this.web.getWidth();
            int height = this.web.getHeight();
            Bitmap createBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            this.web.draw(new Canvas(createBitmap));
            int min = Math.min(540, width);
            int i = (height * min) / width;
            Bitmap createScaledBitmap = Bitmap.createScaledBitmap(createBitmap, min, i, true);
            int i2 = 60;
            do {
                byteArrayOutputStream = new ByteArrayOutputStream();
                createScaledBitmap.compress(Bitmap.CompressFormat.JPEG, i2, byteArrayOutputStream);
                i2 -= 15;
                if (byteArrayOutputStream.size() <= 150000) {
                    break;
                }
            } while (i2 > 10);
            strArr[0] = Base64.encodeToString(byteArrayOutputStream.toByteArray(), 2);
            iArr[0] = min;
            iArr[1] = i;
        } catch (Throwable unused) {
            strArr[0] = null;
        }
        countDownLatch.countDown();
    }

    String curUrl() throws Exception {
        final String[] strArr = new String[1];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m16lambda$curUrl$19$comabdullahmudirinstFloatBrowser(strArr, countDownLatch);
            }
        });
        countDownLatch.await(5L, TimeUnit.SECONDS);
        return strArr[0];
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$curUrl$19$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m16lambda$curUrl$19$comabdullahmudirinstFloatBrowser(String[] strArr, CountDownLatch countDownLatch) {
        strArr[0] = this.web.getUrl();
        countDownLatch.countDown();
    }

    String evalRaw(final String str) throws Exception {
        final String[] strArr = new String[1];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m18lambda$evalRaw$21$comabdullahmudirinstFloatBrowser(str, strArr, countDownLatch);
            }
        });
        if (!countDownLatch.await(20L, TimeUnit.SECONDS)) {
            throw new IOException("js timeout");
        }
        String str2 = strArr[0];
        if (str2 == null) {
            str2 = "null";
        }
        Object nextValue = new JSONTokener(str2).nextValue();
        if (!(nextValue instanceof String)) {
            throw new IOException("bad js result");
        }
        return (String) nextValue;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$evalRaw$20(String[] strArr, CountDownLatch countDownLatch, String str) {
        strArr[0] = str;
        countDownLatch.countDown();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$evalRaw$21$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m18lambda$evalRaw$21$comabdullahmudirinstFloatBrowser(String str, final String[] strArr, final CountDownLatch countDownLatch) {
        this.web.evaluateJavascript(str, new ValueCallback() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda3
            @Override // android.webkit.ValueCallback
            public final void onReceiveValue(Object obj) {
                FloatBrowser.lambda$evalRaw$20(strArr, countDownLatch, (String) obj);
            }
        });
    }

    JSONObject fillLogin(JSONObject jSONObject) throws Exception {
        String origin = LoginStore.origin(jSONObject.optString("site"));
        if (origin == null) {
            throw new IllegalArgumentException("site must be https or a private http address");
        }
        try {
            JSONObject open = LoginStore.open(this.ctx, origin);
            if (open == null) {
                throw new IOException("no_saved_login_for_this_site");
            }
            if (!origin.equals(LoginStore.origin(curUrl() == null ? "" : curUrl()))) {
                open(origin);
                settle();
            }
            String origin2 = LoginStore.origin(curUrl() != null ? curUrl() : "");
            JSONObject jSONObject2 = new JSONObject();
            if (!origin.equals(origin2)) {
                jSONObject2.put("filled", false);
                jSONObject2.put("reason", "page_is_on_a_different_site");
                return jSONObject2;
            }
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("origin", origin);
            jSONObject3.put("u", open.optString("u"));
            jSONObject3.put("p", open.optString("p"));
            jSONObject3.put("submit", jSONObject.optBoolean("submit", true));
            JSONObject jSONObject4 = new JSONObject(evalRaw(Api.read(this.ctx.getAssets().open("js/fill.js")).replace("PARAMS", jSONObject3.toString().replace("\u2028", "\\u2028"))));
            if (jSONObject4.optBoolean("submitted")) {
                settle();
            }
            jSONObject4.put("site", origin);
            return jSONObject4;
        } catch (Exception unused) {
            throw new IOException("saved login could not be opened");
        }
    }

    void saveLogin() {
        new Thread(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m31lambda$saveLogin$22$comabdullahmudirinstFloatBrowser();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$saveLogin$22$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m31lambda$saveLogin$22$comabdullahmudirinstFloatBrowser() {
        String message;
        try {
            String origin = LoginStore.origin(curUrl() == null ? "" : curUrl());
            if (origin == null) {
                toast("لا يمكن الحفظ لهذه الصفحة");
                return;
            }
            JSONObject params = new JSONObject();
            params.put("origin", origin);
            JSONObject grabbed = new JSONObject(evalRaw(Api.read(this.ctx.getAssets().open("js/grab.js")).replace("PARAMS", params.toString())));
            if (grabbed.has("error")) {
                message = "اكتب اسم المستخدم وكلمة السر في الصفحة أولًا ثم اضغط حفظ";
            } else {
                LoginStore.save(this.ctx, origin, grabbed.optString("u"), grabbed.optString("p"));
                message = "تم حفظ الدخول (مشفّر على الهاتف) لـ " + origin;
            }
        } catch (Exception e) {
            message = "تعذر الحفظ";
        }
        toast(message);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$toast$23$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m35lambda$toast$23$comabdullahmudirinstFloatBrowser(String str) {
        Toast.makeText(this.ctx, str, 1).show();
        this.logView.setText(str);
    }

    void toast(final String str) {
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m35lambda$toast$23$comabdullahmudirinstFloatBrowser(str);
            }
        });
    }

    @Override // com.abdullah.mudirinst.Sess.Host
    public JSONObject exec(final String str, JSONObject jSONObject) throws Exception {
        touch();
        ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                FloatBrowser.this.m19lambda$exec$24$comabdullahmudirinstFloatBrowser(str);
            }
        });
        str.hashCode();
        char c = 65535;
        switch (str.hashCode()) {
            case -1519495759:
                if (str.equals("browser_click")) {
                    c = 0;
                    break;
                }
                break;
            case -466245923:
                if (str.equals("browser_screenshot")) {
                    c = 1;
                    break;
                }
                break;
            case -289473756:
                if (str.equals("browser_fill_login")) {
                    c = 2;
                    break;
                }
                break;
            case 590306244:
                if (str.equals("browser_scroll")) {
                    c = 3;
                    break;
                }
                break;
            case 1752058782:
                if (str.equals("browser_back")) {
                    c = 4;
                    break;
                }
                break;
            case 1752460545:
                if (str.equals("browser_open")) {
                    c = 5;
                    break;
                }
                break;
            case 1752539213:
                if (str.equals("browser_read")) {
                    c = 6;
                    break;
                }
                break;
            case 1752618481:
                if (str.equals("browser_type")) {
                    c = 7;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                JSONObject jSONObject2 = new JSONObject(evalJs("click.js", jSONObject));
                settle();
                return jSONObject2;
            case 1:
                return screenshot();
            case 2:
                return fillLogin(jSONObject);
            case 3:
                return new JSONObject(evalJs("scroll.js", jSONObject));
            case 4:
                ui(new Runnable() { // from class: com.abdullah.mudirinst.FloatBrowser$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        FloatBrowser.this.m20lambda$exec$25$comabdullahmudirinstFloatBrowser();
                    }
                });
                settle();
                JSONObject jSONObject3 = new JSONObject();
                jSONObject3.put("ok", true);
                return jSONObject3;
            case 5:
                return open(jSONObject.optString("url"));
            case 6:
                return new JSONObject(evalJs("read.js", jSONObject));
            case 7:
                JSONObject jSONObject4 = new JSONObject(evalJs("type.js", jSONObject));
                if (jSONObject.optBoolean("submit")) {
                    settle();
                }
                return jSONObject4;
            default:
                throw new IllegalArgumentException("unsupported");
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$exec$24$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m19lambda$exec$24$comabdullahmudirinstFloatBrowser(String str) {
        this.logView.setText("تنفيذ: " + Collector.label(str));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$exec$25$com-abdullah-mudirinst-FloatBrowser, reason: not valid java name */
    public /* synthetic */ void m20lambda$exec$25$comabdullahmudirinstFloatBrowser() {
        if (this.web.canGoBack()) {
            this.web.goBack();
        }
    }
}
