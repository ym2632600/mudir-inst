package com.abdullah.mudirinst;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;

/** شاشة الربط: الكود، الرسالة الجاهزة، والمفتاح الاختياري — بخطوات مرتّبة. */
public class PairActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView messageView;
    private TextView codeView;
    private TextView countdown;
    private TextView hint;
    private TextView copy;
    private TextView fresh;
    private TextView approve;
    private EditText keyInput;
    private boolean masked;
    private LinearLayout body;
    private LinearLayout linkedCard;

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

        root.addView(Ds.headline(this, "ربط الجهاز"));
        TextView sub = Ds.body(this, "الكود بيتفتح ١٠ دقايق وباستخدام واحد. ابعت الرسالة لإنست، وهو يربط الجهاز بحسابك.");
        sub.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP5));
        root.addView(sub);

        linkedCard = Ds.card(this);
        root.addView(linkedCard);

        body = Ds.column(this);
        root.addView(body);

        LinearLayout codeCard = Ds.card(this);
        body.addView(codeCard);

        TextView codeLabel = Ds.micro(this, "الكود");
        codeLabel.setLetterSpacing(0.12f);
        codeCard.addView(codeLabel);

        codeView = Ds.text(this, "------", 44f, Theme.ACCENT, true);
        codeView.setGravity(Gravity.CENTER);
        codeView.setTextDirection(View.TEXT_DIRECTION_LTR);
        codeView.setLetterSpacing(0.10f);
        codeView.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, 2));
        codeCard.addView(codeView);

        countdown = Ds.text(this, "", Theme.META, Theme.INK3, false);
        countdown.setGravity(Gravity.CENTER);
        codeCard.addView(countdown);

        hint = Ds.text(this, "", Theme.META, Theme.INK3, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Theme.dp(this, Theme.SP3), 0, 0);
        codeCard.addView(hint);

        codeCard.addView(Ds.divider(this));
        TextView msgLabel = Ds.micro(this, "الرسالة الجاهزة");
        msgLabel.setLetterSpacing(0.12f);
        msgLabel.setPadding(0, Theme.dp(this, Theme.SP3), 0, Theme.dp(this, 2));
        codeCard.addView(msgLabel);

        LinearLayout msgBox = Ds.column(this);
        msgBox.setBackground(Ds.shape(Theme.S2, Theme.R_ROW, Theme.OUTLINE, this));
        msgBox.setPadding(Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP3),
                Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP3));
        messageView = Ds.text(this, "", Theme.META, Theme.INK2, false);
        messageView.setTextIsSelectable(true);
        msgBox.addView(messageView);
        LinearLayout.LayoutParams mb = new LinearLayout.LayoutParams(-1, -2);
        mb.setMargins(0, 0, 0, Theme.dp(this, Theme.SP3));
        codeCard.addView(msgBox, mb);

        LinearLayout msgRow = Ds.row(this);
        copy = Ds.button(this, "انسخ الرسالة", Ds.BTN_FILLED);
        copy.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyMessage();
            }
        });
        TextView wa = Ds.button(this, "واتساب", Ds.BTN_TONAL);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        wp.setMarginStart(Theme.dp(this, Theme.SP2));
        wa.setLayoutParams(wp);
        wa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openWhatsapp();
            }
        });
        msgRow.addView(copy);
        msgRow.addView(wa);
        codeCard.addView(msgRow);

        LinearLayout keyCard = Ds.card(this);
        body.addView(keyCard);
        keyCard.addView(Ds.subtitle(this, "مفتاح إنست (اختياري)"));
        TextView keyNote = Ds.body(this,
                "لو عندك مفتاح بيبدأ بـ MRKEY- الصقه ووافق. لو مفيش، سيب الخانة فاضية واضغط موافقة، والربط هيكمل بالرمز.");
        keyNote.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, Theme.SP3));
        keyCard.addView(keyNote);

        keyInput = Ds.field(this, "MRKEY-…");
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        keyInput.setMinLines(2);
        keyInput.setGravity(Gravity.TOP | Gravity.LEFT);
        keyInput.setTextDirection(View.TEXT_DIRECTION_LTR);
        keyCard.addView(keyInput, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout maskRow = Ds.row(this);
        maskRow.setGravity(Gravity.END);
        final TextView mask = Ds.button(this, "إخفاء المفتاح", Ds.BTN_TEXT);
        mask.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(this, 48)));
        maskRow.addView(mask);
        LinearLayout.LayoutParams mrp = new LinearLayout.LayoutParams(-1, -2);
        mrp.setMargins(0, Theme.dp(this, Theme.SP2), 0, 0);
        keyCard.addView(maskRow, mrp);
        mask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                masked = !masked;
                if (masked) {
                    keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    keyInput.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
                    mask.setText("إظهار المفتاح");
                } else {
                    keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                    keyInput.setGravity(Gravity.TOP | Gravity.LEFT);
                    mask.setText("إخفاء المفتاح");
                }
            }
        });

        LinearLayout keyRow = Ds.row(this);
        LinearLayout.LayoutParams kr = new LinearLayout.LayoutParams(-1, -2);
        kr.setMargins(0, Theme.dp(this, Theme.SP3), 0, 0);
        keyCard.addView(keyRow, kr);
        TextView paste = Ds.button(this, "الصق", Ds.BTN_TONAL);
        paste.setLayoutParams(new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        paste.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pasteKey();
            }
        });
        approve = Ds.button(this, "موافقة", Ds.BTN_FILLED);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        ap.setMarginStart(Theme.dp(this, Theme.SP2));
        approve.setLayoutParams(ap);
        approve.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkAndApprove();
            }
        });
        keyRow.addView(paste);
        keyRow.addView(approve);

        fresh = Ds.button(this, "كود جديد", Ds.BTN_OUTLINED);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, Theme.dp(this, 48));
        fp.setMargins(0, Theme.dp(this, Theme.SP4), 0, 0);
        fresh.setLayoutParams(fp);
        fresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeCode();
            }
        });
        body.addView(fresh);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Pair.linked(this)) {
            String code = Pair.code(this);
            if (code.isEmpty() || !Pair.codeLive(this)) {
                makeCode();
            } else {
                render();
            }
        } else {
            render();
        }
    }

    private void makeCode() {
        fresh.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    Pair.newCode(PairActivity.this);
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final String message = error;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        fresh.setEnabled(true);
                        render();
                        if (message != null) {
                            Toast.makeText(PairActivity.this, "تعذر إنشاء كود: " + message, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void render() {
        linkedCard.removeAllViews();
        if (Pair.linked(this)) {
            body.setVisibility(View.GONE);
            LinearLayout head = Ds.row(this);
            TextView chip = Ds.chip(this, "مربوط", "ok");
            head.addView(Ds.subtitle(this, "الجهاز مربوط"), new LinearLayout.LayoutParams(0, -2, 1f));
            head.addView(chip);
            linkedCard.addView(head);
            TextView line = Ds.body(this, Pair.keyMode(this)
                    ? "بمفتاح إنست · بصمة " + Pair.keyFp(this)
                    : "بالكود · بصمة " + Pair.keyFp(this));
            line.setPadding(0, Theme.dp(this, Theme.SP2), 0, Theme.dp(this, Theme.SP3));
            linkedCard.addView(line);
            TextView go = Ds.button(this, "فتح أجهزتك", Ds.BTN_TONAL);
            go.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
            go.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Safe.open(PairActivity.this, new Intent(PairActivity.this, DevicesActivity.class));
                    finish();
                }
            });
            linkedCard.addView(go);
            String token = Pair.pairToken(this);
            if (!token.isEmpty()) {
                TextView tokLabel = Ds.micro(this, "رمز الربط");
                tokLabel.setLetterSpacing(0.12f);
                tokLabel.setPadding(0, Theme.dp(this, Theme.SP4), 0, 0);
                linkedCard.addView(tokLabel);
                TextView tok = Ds.text(this, "MRCODE-" + token, Theme.META, Theme.INK2, false);
                tok.setTextIsSelectable(true);
                tok.setTextDirection(View.TEXT_DIRECTION_LTR);
                linkedCard.addView(tok);
                TextView copyAll = Ds.button(this, "نسخ رسالة الربط", Ds.BTN_TEXT);
                copyAll.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 48)));
                copyAll.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        copyFullMessage();
                    }
                });
                linkedCard.addView(copyAll);
                TextView note = Ds.text(this, "الرسالة فيها الرمز اللي بيخلّي إنست يبعت أوامر للجهاز. ابعتها مرة واحدة وخلاص.", Theme.META, Theme.INK3, false);
                note.setPadding(0, Theme.dp(this, Theme.SP2), 0, 0);
                linkedCard.addView(note);
            }
            return;
        }
        linkedCard.setVisibility(View.GONE);
        body.setVisibility(View.VISIBLE);
        messageView.setText(Pair.msg(this));
        String code = Pair.code(this);
        if (code.isEmpty()) {
            codeView.setText("------");
            hint.setText("اضغط «كود جديد» لعمل كود ربط.");
            countdown.setText("");
            return;
        }
        codeView.setText(code);
        long left = Pair.codeAt(this) + Pair.TTL - System.currentTimeMillis();
        if (left <= 0) {
            countdown.setText("الكود خلص — اعمل كود جديد");
            countdown.setTextColor(Theme.DANGER);
        } else {
            countdown.setText("باقي " + (left / 60000) + ":" + String.format("%02d", (left / 1000) % 60));
            countdown.setTextColor(left < 60000 ? Theme.WARN : Theme.INK3);
        }
        hint.setText("لو الرسالة مش ظاهرة، ابعت: اربط " + code);
    }

    /** نسخ الرسالة وهي مربوط: الرمز هو اللي بيخلّي الأوامر توصل، فمينفعش يختفي بعد الربط. */
    private void copyFullMessage() {
        final String text = Pair.msg(this);
        final String error = writeClipboard(text);
        if (error == null) {
            Toast.makeText(this, "اتنسخت الرسالة كاملة (" + text.length() + " حرف)", Toast.LENGTH_SHORT).show();
            SessLog.add(this, "نسخ رسالة الربط بعد الربط: تم");
            return;
        }
        SessLog.add(this, "نسخ رسالة الربط فشل: " + error);
        showTextDialog("النسخ التلقائي مش شغال على الجهاز", text, error);
    }

    private void copyMessage() {
        if (Pair.code(this).isEmpty()) {
            makeCode();
            Safe.toast(this, "بنعمل كود ربط، اضغط نسخ تاني بعد لحظة");
            return;
        }
        final String text = Pair.msg(this);
        final String error = writeClipboard(text);
        if (error == null) {
            Toast.makeText(this, "اتنسخت الرسالة كاملة (" + text.length() + " حرف)", Toast.LENGTH_SHORT).show();
            SessLog.add(this, "نسخ الرسالة: تم " + text.length() + " حرف");
            return;
        }
        SessLog.add(this, "نسخ الرسالة فشل: " + error);
        showTextDialog("النسخ التلقائي مش شغال على الجهاز", text, error);
    }

    private String writeClipboard(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                return "clipboard_service_null";
            }
            cm.setPrimaryClip(ClipData.newPlainText("mudir", text));
            try {
                ClipData back = cm.getPrimaryClip();
                if (back != null && back.getItemCount() > 0) {
                    CharSequence got = back.getItemAt(0).coerceToText(this);
                    if (got != null && !text.equals(got.toString())) {
                        return "clipboard_mismatch " + got.toString().length() + "/" + text.length();
                    }
                }
            } catch (Throwable ignored) {
            }
            return null;
        } catch (Throwable e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    private void showTextDialog(String title, final String text, String detail) {
        TextView body = Ds.text(this, text, Theme.META, Theme.INK, false);
        body.setTextIsSelectable(true);
        body.setPadding(Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP2),
                Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP2));
        ScrollView box = new ScrollView(this);
        box.addView(body);
        String msg = "الرسالة كاملة تحت، حددها بإيدك أو ابعتها بالمشاركة.";
        if (detail != null && !detail.isEmpty()) {
            msg = msg + "\n\n(" + detail + ")";
        }
        TextView note = Ds.text(this, msg, Theme.MICRO, Theme.INK3, false);
        note.setTextIsSelectable(true);
        LinearLayout wrap = Ds.column(this);
        wrap.setPadding(Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP3), Theme.dp(this, Theme.SP3), 0);
        wrap.addView(note);
        wrap.addView(box, new LinearLayout.LayoutParams(-1, Theme.dp(this, 220)));
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("مشاركة", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int i) {
                        shareText(text);
                    }
                })
                .setNegativeButton("تمام", null)
                .show();
    }

    private void shareText(String text) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, "ابعت الرسالة"));
        } catch (Throwable e) {
            SessLog.add(this, "مشاركة فشلت: " + e);
            Safe.toast(this, "تعذر فتح المشاركة");
        }
    }

    private void openWhatsapp() {
        final String text = Pair.msg(this);
        try {
            Intent direct = new Intent(Intent.ACTION_SEND);
            direct.setType("text/plain");
            direct.putExtra(Intent.EXTRA_TEXT, text);
            direct.setPackage("com.whatsapp");
            startActivity(direct);
            return;
        } catch (Throwable e) {
            SessLog.add(this, "واتساب مباشر فشل: " + e);
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/?text=" + URLEncoder.encode(text, "UTF-8"))));
            return;
        } catch (Throwable e) {
            SessLog.add(this, "واتساب لينك فشل: " + e);
        }
        Safe.toast(this, "مفيش واتساب، اختار تطبيق من المشاركة");
        shareText(text);
    }

    private void pasteKey() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                Safe.toast(this, "الكليبورد فاضي");
                return;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            keyInput.setText(text == null ? "" : text.toString());
        } catch (Exception e) {
            Safe.toast(this, "تعذر القراءة من الكليبورد");
        }
    }

    private void checkAndApprove() {
        final String raw = keyInput.getText() == null ? "" : keyInput.getText().toString().trim();
        if (raw.isEmpty()) {
            if (Pair.pairToken(this).length() < 64) {
                Toast.makeText(this, "اضغط «كود جديد» الأول عشان يتولّد رمز الربط", Toast.LENGTH_LONG).show();
                return;
            }
            confirmByCode();
            return;
        }
        approve.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String fingerprint = null;
                String error = null;
                try {
                    fingerprint = Pair.checkKey(Pair.normalize(raw));
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final String fp = fingerprint;
                final String message = error;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        if (message != null) {
                            approve.setEnabled(true);
                            Toast.makeText(PairActivity.this, "مفتاح غير صالح: " + message, Toast.LENGTH_LONG).show();
                            return;
                        }
                        confirm(fp, raw);
                    }
                });
            }
        }).start();
    }

    private void confirmByCode() {
        try {
            new AlertDialog.Builder(this)
                    .setTitle("ربط من غير مفتاح")
                    .setMessage("هيتربط الجهاز بالرمز اللي في الرسالة. صاحب الرمز هو اللي يقدر يبعت أوامر، والنتايج بتترجع له مشفّرة. مفيش حد تاني يقدر يتحكم في الجهاز.")
                    .setPositiveButton("موافقة", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int i) {
                            doAccept("");
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .setCancelable(false)
                    .show();
        } catch (Throwable e) {
            SessLog.add(this, "نافذة الربط بالكود فشلت: " + e);
            Safe.toast(this, "تعذر فتح نافذة التأكيد");
        }
    }

    private void confirm(final String fingerprint, final String raw) {
        try {
            new AlertDialog.Builder(this)
                    .setTitle("تأكيد الربط")
                    .setMessage("بصمة المفتاح: " + fingerprint
                            + "\n\nقارنها بالبصمة اللي إنست قالها. لو مختلفة، ارفض. لو مطابقة، وافق وده معناه إن الجهاز هيستقبل أوامر من صاحب المفتاح ده بس.")
                    .setPositiveButton("موافقة", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int i) {
                            doAccept(raw);
                        }
                    })
                    .setNegativeButton("رفض", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int i) {
                            approve.setEnabled(true);
                            Safe.toast(PairActivity.this, "مفيش حاجة اتغيرت");
                        }
                    })
                    .setCancelable(false)
                    .show();
        } catch (Throwable e) {
            approve.setEnabled(true);
            SessLog.add(this, "نافذة تأكيد الربط فشلت: " + e);
            Safe.toast(this, "تعذر فتح نافذة التأكيد");
        }
    }

    private void doAccept(final String raw) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    Pair.acceptKey(PairActivity.this, raw);
                    Tasks.setEnabled(PairActivity.this, true);
                    WatcherService.start(PairActivity.this);
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final String message = error;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        approve.setEnabled(true);
                        Toast.makeText(PairActivity.this,
                                message == null ? "تم الربط" : "تعذر الربط: " + message, Toast.LENGTH_LONG).show();
                        render();
                    }
                });
            }
        }).start();
    }
}
