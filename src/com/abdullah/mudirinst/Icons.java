package com.abdullah.mudirinst;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * أيقونات خطّية مرسومة بالكود على شبكة 24×24 بخط 1.8dp وأطراف مدوّرة.
 * مش مكتبة أيقونات: الشكل مقصود ومتسق مع باقي النظام (خطوط رقيقة، بدون تعبئة).
 */
final class Icons {
    private Icons() {
    }

    static Drawable of(Context c, String name, int color, int sizeDp) {
        return new IconDrawable(name, color, Theme.dp(c, sizeDp));
    }

    private static final class IconDrawable extends Drawable {
        private final String name;
        private final int color;
        private final int size;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        IconDrawable(String name, int color, int size) {
            this.name = name;
            this.color = color;
            this.size = size;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(color);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float scale = Math.min(b.width(), b.height()) / 24f;
            float dx = b.left + (b.width() - 24f * scale) / 2f;
            float dy = b.top + (b.height() - 24f * scale) / 2f;
            canvas.save();
            canvas.translate(dx, dy);
            canvas.scale(scale, scale);
            stroke.setStrokeWidth(1.8f);
            build();
            canvas.drawPath(path, stroke);
            dots(canvas);
            canvas.restore();
        }

        private void build() {
            path.reset();
            if ("shield".equals(name)) {
                path.moveTo(12f, 3.2f);
                path.lineTo(19.6f, 6.1f);
                path.lineTo(19.6f, 11.4f);
                path.cubicTo(19.6f, 16.2f, 16.4f, 19.6f, 12f, 20.8f);
                path.cubicTo(7.6f, 19.6f, 4.4f, 16.2f, 4.4f, 11.4f);
                path.lineTo(4.4f, 6.1f);
                path.close();
            } else if ("checklist".equals(name)) {
                path.moveTo(4.6f, 7f);
                path.lineTo(6.6f, 9f);
                path.lineTo(9.8f, 5.6f);
                path.moveTo(4.6f, 15f);
                path.lineTo(6.6f, 17f);
                path.lineTo(9.8f, 13.6f);
                path.moveTo(12.6f, 7.4f);
                path.lineTo(20f, 7.4f);
                path.moveTo(12.6f, 15.4f);
                path.lineTo(20f, 15.4f);
            } else if ("key".equals(name)) {
                path.addCircle(8.2f, 12f, 3.6f, Path.Direction.CW);
                path.moveTo(11.8f, 12f);
                path.lineTo(20.2f, 12f);
                path.moveTo(17.2f, 12f);
                path.lineTo(17.2f, 15.2f);
                path.moveTo(20.2f, 12f);
                path.lineTo(20.2f, 14.4f);
            } else if ("clock".equals(name)) {
                path.addCircle(12f, 12f, 8.2f, Path.Direction.CW);
                path.moveTo(12f, 7.4f);
                path.lineTo(12f, 12.2f);
                path.lineTo(15.4f, 14.2f);
            } else if ("sliders".equals(name)) {
                path.moveTo(4f, 7f);
                path.lineTo(20f, 7f);
                path.moveTo(4f, 17f);
                path.lineTo(20f, 17f);
                path.moveTo(4f, 12f);
                path.lineTo(20f, 12f);
            } else if ("check".equals(name)) {
                path.moveTo(5f, 12.6f);
                path.lineTo(9.8f, 17.4f);
                path.lineTo(19f, 6.8f);
            } else if ("close".equals(name)) {
                path.moveTo(6.4f, 6.4f);
                path.lineTo(17.6f, 17.6f);
                path.moveTo(17.6f, 6.4f);
                path.lineTo(6.4f, 17.6f);
            } else if ("chevron".equals(name)) {
                path.moveTo(9.4f, 6f);
                path.lineTo(15.2f, 12f);
                path.lineTo(9.4f, 18f);
            } else if ("plus".equals(name)) {
                path.moveTo(12f, 5.4f);
                path.lineTo(12f, 18.6f);
                path.moveTo(5.4f, 12f);
                path.lineTo(18.6f, 12f);
            } else if ("trash".equals(name)) {
                path.moveTo(5f, 7.4f);
                path.lineTo(19f, 7.4f);
                path.moveTo(9.4f, 7.4f);
                path.lineTo(9.4f, 4.8f);
                path.lineTo(14.6f, 4.8f);
                path.lineTo(14.6f, 7.4f);
                path.moveTo(6.6f, 7.4f);
                path.lineTo(7.6f, 19.4f);
                path.lineTo(16.4f, 19.4f);
                path.lineTo(17.4f, 7.4f);
            } else if ("copy".equals(name)) {
                path.addRoundRect(8.6f, 8.6f, 19.4f, 19.4f, 3f, 3f, Path.Direction.CW);
                path.moveTo(15.4f, 8.6f);
                path.lineTo(15.4f, 6.4f);
                path.cubicTo(15.4f, 5.4f, 14.6f, 4.6f, 13.6f, 4.6f);
                path.lineTo(6.4f, 4.6f);
                path.cubicTo(5.4f, 4.6f, 4.6f, 5.4f, 4.6f, 6.4f);
                path.lineTo(4.6f, 13.6f);
                path.cubicTo(4.6f, 14.6f, 5.4f, 15.4f, 6.4f, 15.4f);
                path.lineTo(8.6f, 15.4f);
            } else if ("refresh".equals(name)) {
                path.addArc(4.4f, 4.4f, 19.6f, 19.6f, 40f, 280f);
                path.moveTo(17.4f, 3.2f);
                path.lineTo(19.2f, 7.6f);
                path.lineTo(14.8f, 8.6f);
            } else if ("alert".equals(name)) {
                path.moveTo(12f, 4.6f);
                path.lineTo(20.6f, 19.4f);
                path.lineTo(3.4f, 19.4f);
                path.close();
                path.moveTo(12f, 10f);
                path.lineTo(12f, 14f);
            } else if ("link".equals(name)) {
                path.addRoundRect(3.4f, 8.6f, 12.4f, 15.4f, 3.4f, 3.4f, Path.Direction.CW);
                path.moveTo(13.4f, 11.2f);
                path.lineTo(15.6f, 9f);
                path.cubicTo(17f, 7.6f, 19.2f, 7.6f, 20.4f, 8.8f);
                path.cubicTo(21.6f, 10f, 21.6f, 12.2f, 20.2f, 13.6f);
                path.lineTo(18f, 15.8f);
            } else if ("device".equals(name)) {
                path.addRoundRect(6.4f, 3.2f, 17.6f, 20.8f, 3f, 3f, Path.Direction.CW);
                path.moveTo(10.4f, 17.6f);
                path.lineTo(13.6f, 17.6f);
            } else if ("browser".equals(name)) {
                path.addRoundRect(3.4f, 5.4f, 20.6f, 18.6f, 3f, 3f, Path.Direction.CW);
                path.moveTo(3.4f, 9.4f);
                path.lineTo(20.6f, 9.4f);
                path.moveTo(6.6f, 7.4f);
                path.lineTo(6.7f, 7.4f);
            }
        }

        private void dots(Canvas canvas) {
            if ("shield".equals(name)) {
                canvas.drawCircle(12f, 11.6f, 1.7f, fill);
            } else if ("sliders".equals(name)) {
                canvas.drawCircle(9.2f, 7f, 2.1f, fill);
                canvas.drawCircle(15.2f, 12f, 2.1f, fill);
                canvas.drawCircle(8f, 17f, 2.1f, fill);
            } else if ("alert".equals(name)) {
                canvas.drawCircle(12f, 16.6f, 1.1f, fill);
            } else if ("browser".equals(name)) {
                canvas.drawCircle(6.7f, 7.4f, 0.9f, fill);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            stroke.setAlpha(alpha);
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            stroke.setColorFilter(cf);
            fill.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return size;
        }

        @Override
        public int getIntrinsicHeight() {
            return size;
        }
    }
}
