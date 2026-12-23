package com.macdex.launcher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/**
 * Mac tarzı "squircle" (yumuşak kare) simge çizimi ve launcher'ın kendi simgeleri.
 * Buradaki kod sadece android.graphics kullanır; arka planda güvenle çalışır.
 */
public class IconRenderer {

    public static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    // Mac simge paketi: simgelerin arkasına konan renkli kare zeminler.
    private static final int[][] TILES = {
            {0xFF74C0FC, 0xFF2F6BFF}, {0xFFFFB86B, 0xFFFF6B3D}, {0xFF63E6BE, 0xFF0CA678},
            {0xFFE599F7, 0xFF9C36B5}, {0xFFFFA8C5, 0xFFE64980}, {0xFFFFE066, 0xFFF08C00},
            {0xFF8CE99A, 0xFF2F9E44}, {0xFF99E9F2, 0xFF1098AD}, {0xFFB197FC, 0xFF5F3DC4}
    };

    /** Apple tarzı süper-elips (squircle) yolu. */
    public static Path squircle(float l, float t, float r, float b) {
        Path p = new Path();
        float cx = (l + r) / 2f, cy = (t + b) / 2f, a = (r - l) / 2f, bb = (b - t) / 2f, n = 4.2f;
        int steps = 96;
        for (int i = 0; i <= steps; i++) {
            double th = Math.PI * 2.0 * i / steps, c = Math.cos(th), s = Math.sin(th);
            float x = (float) (cx + a * Math.signum(c) * Math.pow(Math.abs(c), 2.0 / n));
            float y = (float) (cy + bb * Math.signum(s) * Math.pow(Math.abs(s), 2.0 / n));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    /**
     * Telefondaki bir uygulama simgesini Mac tarzı yuvarlak kareye çevirir.
     * macPack kapalıyken uygulamanın kendi simgesi olduğu gibi (kırpılmadan) çizilir.
     * macPack açıkken tüm simgeler (adaptive olsun olmasın) renkli yumuşak kare zemin içine oturur.
     */
    public static Bitmap appIcon(Drawable d, String pkg, int size, boolean macPack) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        if (d == null) return bmp;

        if (!macPack) {
            float pad = size * 0.05f;
            d.setBounds((int) pad, (int) pad, (int) (size - pad), (int) (size - pad));
            d.draw(c);
            return bmp;
        }

        float in = size * 0.035f;
        Path shape = squircle(in, in, size - in, size - in);
        c.save();
        c.clipPath(shape);

        boolean adaptive = d instanceof AdaptiveIconDrawable;
        int[] cols = TILES[Math.abs((pkg == null ? "" : pkg).hashCode()) % TILES.length];
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(0xFF000000);
        bg.setShader(new LinearGradient(0, 0, 0, size, cols[0], cols[1], Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, bg);

        float pad = size * (adaptive ? 0.10f : 0.18f);
        d.setBounds((int) pad, (int) pad, (int) (size - pad), (int) (size - pad));
        d.draw(c);

        // Cam parlaklığı (üstten hafif beyaz)
        Paint gl = new Paint(Paint.ANTI_ALIAS_FLAG);
        gl.setShader(new LinearGradient(0, 0, 0, size * 0.5f, 0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, gl);
        c.restore();

        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(Math.max(1f, size * 0.012f));
        st.setColor(0x38FFFFFF);
        c.drawPath(shape, st);
        return bmp;
    }

    /** Launcher'ın kendi özel simgeleri: launchpad, recents, settings. */
    public static Bitmap specialIcon(String kind, int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float in = size * 0.035f;
        Path shape = squircle(in, in, size - in, size - in);
        c.save();
        c.clipPath(shape);

        int top, bot;
        if (kind.equals("launchpad")) { top = 0xFF62C8FF; bot = 0xFF3451F0; }
        else if (kind.equals("recents")) { top = 0xFF7C8494; bot = 0xFF262A33; }
        else { top = 0xFFA7AEBB; bot = 0xFF4E5563; }

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, size, top, bot, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, bg);

        float cx = size / 2f, cy = size / 2f, s = size;
        Paint w = new Paint(Paint.ANTI_ALIAS_FLAG);
        w.setColor(Color.WHITE);

        if (kind.equals("launchpad")) {
            float cell = s * 0.135f, gap = s * 0.075f, tot = 3 * cell + 2 * gap, x0 = cx - tot / 2f, y0 = cy - tot / 2f;
            for (int r = 0; r < 3; r++) for (int col = 0; col < 3; col++) {
                float l = x0 + col * (cell + gap), t = y0 + r * (cell + gap);
                c.drawRoundRect(l, t, l + cell, t + cell, cell * 0.34f, cell * 0.34f, w);
            }
        } else if (kind.equals("recents")) {
            float ww = s * 0.46f, hh = s * 0.34f;
            w.setColor(0x59FFFFFF);
            c.drawRoundRect(cx - ww / 2 + s * 0.14f, cy - hh / 2 - s * 0.14f, cx + ww / 2 + s * 0.14f, cy + hh / 2 - s * 0.14f, s * 0.07f, s * 0.07f, w);
            w.setColor(0x99FFFFFF);
            c.drawRoundRect(cx - ww / 2 + s * 0.07f, cy - hh / 2 - s * 0.07f, cx + ww / 2 + s * 0.07f, cy + hh / 2 - s * 0.07f, s * 0.07f, s * 0.07f, w);
            w.setColor(Color.WHITE);
            c.drawRoundRect(cx - ww / 2, cy - hh / 2, cx + ww / 2, cy + hh / 2, s * 0.07f, s * 0.07f, w);
        } else {
            // Ayarlar: 3 kaydırıcı (macOS ayar simgesi gibi)
            w.setStrokeWidth(s * 0.055f);
            w.setStrokeCap(Paint.Cap.ROUND);
            float x1 = cx - s * 0.25f, x2 = cx + s * 0.25f;
            float[] ys = {cy - s * 0.18f, cy, cy + s * 0.18f};
            float[] kx = {cx - s * 0.07f, cx + s * 0.11f, cx - s * 0.02f};
            for (int i = 0; i < 3; i++) c.drawLine(x1, ys[i], x2, ys[i], w);
            Paint k = new Paint(Paint.ANTI_ALIAS_FLAG);
            k.setColor(0xFF5A6170);
            for (int i = 0; i < 3; i++) c.drawCircle(kx[i], ys[i], s * 0.088f, k);
        }

        Paint gl = new Paint(Paint.ANTI_ALIAS_FLAG);
        gl.setShader(new LinearGradient(0, 0, 0, size * 0.5f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, gl);
        c.restore();

        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(Math.max(1f, size * 0.012f));
        st.setColor(0x40FFFFFF);
        c.drawPath(shape, st);
        return bmp;
    }
}
