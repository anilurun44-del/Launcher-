package com.macdex.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Launcher'ın tüm özel çizilmiş görünümleri:
 * duvar kağıdı, menü çubuğu, masaüstü, dock, uygulamalar ekranı (Launchpad), son uygulamalar.
 */
public class LauncherViews {

    public static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    public static String ellipsize(String s, Paint p, float max) {
        if (s == null) return "";
        if (p.measureText(s) <= max) return s;
        int end = s.length();
        while (end > 1 && p.measureText(s.substring(0, end) + "…") > max) end--;
        return s.substring(0, end) + "…";
    }

    // =====================================================================
    // DUVAR KAĞIDI (8 stil, kod ile çizilir)
    // =====================================================================
    public static class WallpaperView extends View {
        public static final int STYLE_COUNT = 8;

        private Bitmap cache;
        private int style = -1, cw, ch;

        public WallpaperView(Context c) { super(c); }

        public void setStyle(int s) {
            if (style == s) return;
            style = s;
            cache = null;
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { cache = null; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            if (cache == null || cw != w || ch != h) {
                Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                paint(new Canvas(b), w, h);
                cache = b;
                cw = w;
                ch = h;
            }
            c.drawBitmap(cache, 0, 0, null);
        }

        private void paint(Canvas c, int w, int h) {
            int[] sky, hills;
            float sunX = 0.68f, sunY = 0.52f, sunR = 0.36f;
            boolean night = false, stars = false;
            switch (style) {
                case 1: // Sonoma
                    sky = new int[]{0xFF160F3D, 0xFF63348F, 0xFFE8899F};
                    hills = new int[]{0xFF2B1B57, 0xFF4B2680, 0xFFF3A6B8, 0xFF1A1238, 0xFF0E0A22};
                    sunX = 0.30f;
                    sunY = 0.56f;
                    break;
                case 2: // Gece
                    night = true;
                    stars = true;
                    sky = new int[]{0xFF04060E, 0xFF0C1B38, 0xFF1E3A66};
                    hills = new int[]{0xFF0A1428, 0xFF070D1B, 0xFF16294A, 0xFF04070F};
                    sunX = 0.76f;
                    sunY = 0.24f;
                    sunR = 0.24f;
                    break;
                case 3: // Monterey
                    sky = new int[]{0xFF160B3A, 0xFF5B2E91, 0xFFF27DA8};
                    hills = new int[]{0xFF231457, 0xFF3D1E7A, 0xFFE56AA0, 0xFF2B1755, 0xFF120B2B};
                    sunX = 0.44f;
                    sunY = 0.46f;
                    break;
                case 4: // Big Sur
                    sky = new int[]{0xFF0B3A82, 0xFF3E8FE0, 0xFFBDE4FF};
                    hills = new int[]{0xFF123A6B, 0xFF1B5A9E, 0xFF6FB3EA, 0xFF0D2648, 0xFF07152B};
                    sunX = 0.74f;
                    sunY = 0.34f;
                    break;
                case 5: // Sierra
                    sky = new int[]{0xFF062E3C, 0xFF1E7E8C, 0xFFF7B267};
                    hills = new int[]{0xFF0A3B47, 0xFF125E68, 0xFFF4A261, 0xFF07303B, 0xFF041C23};
                    sunX = 0.60f;
                    sunY = 0.60f;
                    break;
                case 6: // Mojave
                    sky = new int[]{0xFF12141A, 0xFF2B3140, 0xFF8C6E5A};
                    hills = new int[]{0xFF1D222C, 0xFF2A3140, 0xFF6B5A4E, 0xFF141922, 0xFF0B0E14};
                    sunX = 0.78f;
                    sunY = 0.50f;
                    sunR = 0.30f;
                    break;
                case 7: // Grafit
                    sky = new int[]{0xFF1B1D22, 0xFF3A3F4A, 0xFF9AA3B2};
                    hills = new int[]{0xFF23262D, 0xFF343A46, 0xFF7C8494, 0xFF1A1D23, 0xFF0F1115};
                    sunX = 0.30f;
                    sunY = 0.40f;
                    break;
                default: // Ventura
                    sky = new int[]{0xFF0A2A6B, 0xFF2064C4, 0xFFF1A65E};
                    hills = new int[]{0xFF0E2B60, 0xFF12254F, 0xFFE9A35D, 0xFF0B1937, 0xFF070F24};
                    break;
            }

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0, 0, 0, h, sky, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);

            // yıldızlar (gece)
            if (stars) {
                Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
                java.util.Random rnd = new java.util.Random(42);
                float base = Math.min(w, h) * 0.0016f;
                for (int i = 0; i < 110; i++) {
                    float sx = rnd.nextFloat() * w;
                    float sy = rnd.nextFloat() * h * 0.52f;
                    float sr = base * (0.7f + rnd.nextFloat() * 1.6f);
                    sp.setColor(0xFFFFFFFF);
                    sp.setAlpha(50 + rnd.nextInt(170));
                    c.drawCircle(sx, sy, sr, sp);
                }
            }

            // güneş / ay parıltısı
            float sr = Math.min(w, h) * sunR;
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.setShader(new RadialGradient(w * sunX, h * sunY, sr,
                    new int[]{night ? 0x55BFD8FF : 0x88FFE2B8, 0x33FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.25f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(w * sunX, h * sunY, sr, g);
            Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
            disc.setColor(night ? 0xFFE9F0FF : 0xFFFFEDD0);
            c.drawCircle(w * sunX, h * sunY, Math.min(w, h) * (night ? 0.05f : 0.075f), disc);

            // tepeler
            for (int i = 0; i < hills.length; i++) {
                Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
                hp.setColor(hills[i]);
                Path path = new Path();
                float yBase = h * (0.60f + i * 0.075f);
                float amp = h * (0.045f + 0.012f * (i % 3));
                float phase = i * 1.7f;
                path.moveTo(0, h);
                for (int k = 0; k <= 64; k++) {
                    float x = w * k / 64f, t = (float) k / 64f;
                    float y = yBase + (float) Math.sin(t * Math.PI * 2f + phase) * amp
                            + (float) Math.sin(t * Math.PI * 5f + phase * 2f) * amp * 0.25f;
                    path.lineTo(x, y);
                }
                path.lineTo(w, h);
                path.close();
                c.drawPath(path, hp);
            }

            // menü çubuğu okunurluğu için üst karartma
            Paint v = new Paint(Paint.ANTI_ALIAS_FLAG);
            v.setShader(new LinearGradient(0, 0, 0, h * 0.14f, 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h * 0.14f, v);
        }
    }

    // =====================================================================
    // MENÜ ÇUBUĞU (üstte, sade macOS tarzı: logo, kayan düğmesi, pil, saat)
    // =====================================================================
    public static class MenuBarView extends View {
        public interface Listener {
            void onFloatingTap();
        }

        private final Rect pillRect = new Rect();
        private Listener listener;
        private boolean down;
        private float h, d;
        private int battery = 100;
        private boolean charging, floating = true;
        private String clock = "", clockShort = "";
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final android.content.BroadcastReceiver rx = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                int lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (lvl >= 0 && sc > 0) battery = Math.round(lvl * 100f / sc);
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
                charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
                invalidate();
            }
        };
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                setClock();
                postDelayed(this, 15000);
            }
        };

        public MenuBarView(Context c) {
            super(c);
            d = dp(c, 1);
            h = d * 34;
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        public void setListener(Listener l) { listener = l; }
        public void setFloating(boolean f) { floating = f; invalidate(); }

        public void setInsets(int top, int left) {
            if (getPaddingTop() == top && getPaddingLeft() == left) return;
            setPadding(left, top, 0, 0);
            requestLayout();
        }

        private void setClock() {
            Date now = new Date();
            String s = new SimpleDateFormat("d MMM HH:mm", new Locale("tr", "TR")).format(now);
            String s2 = new SimpleDateFormat("HH:mm", new Locale("tr", "TR")).format(now);
            if (!s.equals(clock) || !s2.equals(clockShort)) {
                clock = s;
                clockShort = s2;
                invalidate();
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            setClock();
            Context ctx = getContext();
            if (ctx.registerReceiver(rx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)) == null) {
                // batarya bilgisi yoksa sorun değil
            }
            postDelayed(tick, 15000);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            try { getContext().unregisterReceiver(rx); } catch (Throwable ignored) { }
            removeCallbacks(tick);
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) (getPaddingTop() + h));
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), hh = getHeight();
            float top = getPaddingTop();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, 0, hh, 0xD9101422, 0x9E0C1020, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hh, p);
            p.setShader(null);
            p.setColor(0x33FFFFFF);
            c.drawRect(0, hh - Math.max(1, d * 0.5f), w, hh, p);

            float cy = top + h / 2f;

            // sol: logo + isim
            float x = getPaddingLeft() + d * 14;
            drawSparkle(c, x + d * 6, cy, d * 6.5f);
            x += d * 16;
            p.setTypeface(IconRenderer.BOLD);
            p.setTextSize(d * 14.5f);
            p.setColor(0xFFFFFFFF);
            p.setTextAlign(Paint.Align.LEFT);
            c.drawText("MacDex", x, cy + d * 5, p);
            float leftEnd = x + p.measureText("MacDex");

            float rx = w - d * 14;
            float avail = rx - (leftEnd + d * 8);
            boolean compact = avail < d * 250;

            // saat
            p.setTypeface(IconRenderer.MEDIUM);
            p.setTextSize(d * 13f);
            p.setTextAlign(Paint.Align.RIGHT);
            String ck = compact ? clockShort : clock;
            c.drawText(ck, rx, cy + d * 4.5f, p);
            rx -= p.measureText(ck) + d * 12;

            // pil simgesi
            float bw = d * 24, bh = d * 12, bl = rx - bw, bt = cy - bh / 2;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d * 1.4f);
            p.setColor(0xE6FFFFFF);
            c.drawRoundRect(bl, bt, bl + bw, bt + bh, d * 3, d * 3, p);
            c.drawLine(bl + bw + d * 1.5f, cy - d * 3.5f, bl + bw + d * 1.5f, cy + d * 3.5f, p);
            p.setStyle(Paint.Style.FILL);
            float fillW = Math.max(d * 2, (bw - d * 4) * Math.max(0, Math.min(100, battery)) / 100f);
            p.setColor(charging ? 0xFF34D058 : (battery <= 15 ? 0xFFFF453A : 0xFFFFFFFF));
            c.drawRoundRect(bl + d * 2, bt + d * 2, bl + d * 2 + fillW, bt + bh - d * 2, d * 1.5f, d * 1.5f, p);
            rx -= bw + d * 10;

            // pil yüzdesi (dar ekranda gizlenir)
            if (!compact && avail > d * 300) {
                p.setTypeface(IconRenderer.REGULAR);
                p.setTextSize(d * 12.5f);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(0xFFFFFFFF);
                String pct = battery + "%";
                c.drawText(pct, rx, cy + d * 4.3f, p);
                rx -= p.measureText(pct) + d * 12;
            }

            // kayan pencere düğmesi
            String label = floating ? (compact ? "Kayan" : "Kayan Açık") : (compact ? "Tam" : "Tam Ekran");
            p.setTypeface(IconRenderer.MEDIUM);
            p.setTextSize(d * 12f);
            p.setTextAlign(Paint.Align.LEFT);
            float tw = p.measureText(label);
            float padL = compact ? d * 8 : d * 10;
            float dotW = compact ? d * 8 : d * 11;
            float gap = d * 5;
            float padR = compact ? d * 10 : d * 14;
            float pw = padL + dotW + gap + tw + padR;
            float ph = d * 22, pl = rx - pw, pt = cy - ph / 2;
            if (pl < leftEnd + d * 6) { pl = leftEnd + d * 6; pw = Math.max(d * 40, rx - pl); }
            pillRect.set((int) pl, (int) pt, (int) (pl + pw), (int) (pt + ph));
            p.setColor(floating ? 0x332FD158 : 0x26FFFFFF);
            c.drawRoundRect(pl, pt, pl + pw, pt + ph, ph / 2, ph / 2, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(floating ? 0x992FD158 : 0x40FFFFFF);
            c.drawRoundRect(pl, pt, pl + pw, pt + ph, ph / 2, ph / 2, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(floating ? 0xFF4ADE80 : 0xE6FFFFFF);
            float dl = pl + padL;
            c.drawRoundRect(dl, pt + d * 7, dl + dotW, pt + ph - d * 7, d * 2, d * 2, p);
            p.setColor(0xFFFFFFFF);
            c.drawText(label, dl + dotW + gap, cy + d * 4.3f, p);
        }

        private void drawSparkle(Canvas c, float cx, float cy, float r) {
            Path pth = new Path();
            pth.moveTo(cx, cy - r);
            pth.quadTo(cx + r * 0.18f, cy - r * 0.18f, cx + r, cy);
            pth.quadTo(cx + r * 0.18f, cy + r * 0.18f, cx, cy + r);
            pth.quadTo(cx - r * 0.18f, cy + r * 0.18f, cx - r, cy);
            pth.quadTo(cx - r * 0.18f, cy - r * 0.18f, cx, cy - r);
            pth.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            c.drawPath(pth, p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                if (pillRect.contains((int) x, (int) y)) { down = true; return true; }
                return false;
            }
            if (act == MotionEvent.ACTION_UP) {
                boolean was = down;
                down = false;
                if (was && pillRect.contains((int) x, (int) y) && listener != null) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    listener.onFloatingTap();
                }
                return was;
            }
            if (act == MotionEvent.ACTION_CANCEL) { down = false; return false; }
            return down;
        }
    }

    // =====================================================================
    // MASAÜSTÜ (sağdan sola dizilen Mac tarzı simgeler + saat widget'ı)
    // =====================================================================
    public static class DesktopView extends View {
        public interface Listener {
            void onAppTap(AppRepository.AppInfo a);
            void onAppLongPress(AppRepository.AppInfo a, float x, float y);
            void onDesktopLongPress(float x, float y);
        }

        private AppRepository.AppInfo[] items = new AppRepository.AppInfo[0];
        private final List<RectF> hits = new ArrayList<>();
        private final RectF tmp = new RectF(), widgetRect = new RectF();
        private Listener listener;
        private int pressed = -1, topPad;
        private boolean longFired, widgetOn = true;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Runnable longRun;
        private String time = "00:00", date = "";
        private float downX, downY, d, cellW, cellH, slop;
        private int iconPx;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final SimpleDateFormat tf = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"));
        private final SimpleDateFormat df = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr", "TR"));
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                updateClock();
                postDelayed(this, 20000);
            }
        };

        public DesktopView(Context c) {
            super(c);
            d = dp(c, 1);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            updateClock();
        }

        private void updateClock() {
            Date now = new Date();
            String t = tf.format(now), dt = df.format(now);
            if (!t.equals(time) || !dt.equals(date)) {
                time = t;
                date = dt;
                invalidate();
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            updateClock();
            postDelayed(tick, 20000);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(tick);
        }

        public void setListener(Listener l) { listener = l; }

        public void setWidgetOn(boolean v) {
            if (widgetOn != v) { widgetOn = v; invalidate(); }
        }

        public void setTopPad(int px) {
            if (topPad != px) { topPad = px; invalidate(); }
        }

        public void setApps(List<AppRepository.AppInfo> list) {
            items = list.toArray(new AppRepository.AppInfo[0]);
            invalidate();
        }

        private boolean isLandscape() {
            return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        }

        /** Saat widget'ı dikeyde üstte olduğu için ızgara onun altından başlar. */
        private float gridTop() {
            return topPad + d * 12 + (widgetOn && !isLandscape() ? d * 76 + d * 22 : 0);
        }

        private void layoutGrid() {
            int w = getWidth();
            if (w == 0) return;
            boolean land = isLandscape();
            iconPx = (int) (d * (land ? 54 : 56));
            cellW = iconPx + d * 28;
            cellH = iconPx + d * 36;
            hits.clear();
            int cols = Math.max(1, Math.min(7, (int) ((w - d * 12) / cellW)));
            float gridW = cols * cellW;
            float startX = w - gridW - (gridW < w - d * 8 ? d * 8 : 0);
            if (gridW >= w) startX = 0;
            float top = gridTop();
            for (int i = 0; i < items.length; i++) {
                int col = i % cols, row = i / cols;
                float l = startX + col * cellW, t = top + row * cellH;
                hits.add(new RectF(l, t, l + cellW, t + cellH));
            }
        }

        private void drawWidget(Canvas c) {
            if (!widgetOn) { widgetRect.setEmpty(); return; }
            float w = d * 172, hgt = d * 76;
            float l = d * 16, t = topPad + d * 16;
            widgetRect.set(l, t, l + w, t + hgt);
            float rad = d * 18;
            shadow.setColor(0xFF000000);
            shadow.setShadowLayer(d * 12, 0, d * 5, 0x66000000);
            c.drawRoundRect(widgetRect, rad, rad, shadow);
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.setShader(new LinearGradient(l, t, l + w, t + hgt, 0xCC2A3142, 0xA6121826, Shader.TileMode.CLAMP));
            c.drawRoundRect(widgetRect, rad, rad, g);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x38FFFFFF);
            c.drawRoundRect(widgetRect, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.LEFT);
            p.setColor(0xFFFFFFFF);
            p.setTypeface(IconRenderer.BOLD);
            p.setTextSize(d * 30);
            c.drawText(time, l + d * 16, t + d * 40, p);
            p.setTypeface(IconRenderer.REGULAR);
            p.setTextSize(d * 10.5f);
            p.setColor(0xCCFFFFFF);
            c.drawText(ellipsize(date, p, w - d * 30), l + d * 16, t + d * 61, p);
        }

        @Override protected void onDraw(Canvas c) {
            drawWidget(c);
            if (items.length == 0) {
                if (topPad + d * 140 < getHeight()) {
                    p.setStyle(Paint.Style.FILL);
                    p.setTypeface(IconRenderer.REGULAR);
                    p.setTextSize(d * 13f);
                    p.setColor(0x99FFFFFF);
                    p.setTextAlign(Paint.Align.CENTER);
                    c.drawText("Masaüstü boş. Uygulamalar ekranından bir uygulamaya basılı tutup \"Masaüstüne ekle\" seç.",
                            getWidth() / 2f, topPad + d * 140, p);
                }
                return;
            }
            layoutGrid();
            for (int i = 0; i < items.length && i < hits.size(); i++) {
                AppRepository.AppInfo a = items[i];
                Bitmap bm = a.icon;
                if (bm == null) continue;
                RectF r = hits.get(i);
                if (r.bottom < topPad || r.top > getHeight()) continue;

                if (i == pressed) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x2EFFFFFF);
                    c.drawRoundRect(r.left + d * 2, r.top + d * 2, r.right - d * 2, r.bottom - d * 2, d * 12, d * 12, p);
                }
                float cx = r.centerX(), ty = r.top + d * 4;
                shadow.setColor(0xFF000000);
                shadow.setShadowLayer(d * 5, 0, d * 2.5f, 0x73000000);
                tmp.set(cx - iconPx / 2f, ty, cx + iconPx / 2f, ty + iconPx);
                c.drawBitmap(bm, null, tmp, shadow);

                p.setStyle(Paint.Style.FILL);
                p.setTypeface(IconRenderer.MEDIUM);
                p.setTextSize(d * 11.5f);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(0xFFFFFFFF);
                p.setShadowLayer(d * 3, 0, d * 1f, 0xB0000000);
                c.drawText(ellipsize(a.label, p, cellW - d * 8), cx, ty + iconPx + d * 17, p);
                p.clearShadowLayer();
            }
        }

        private int indexAt(float x, float y) {
            layoutGrid();
            for (int i = 0; i < hits.size(); i++) if (hits.get(i).contains(x, y)) return i;
            return -1;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    pressed = indexAt(x, y);
                    longFired = false;
                    downX = x;
                    downY = y;
                    if (pressed >= 0) {
                        final int idx = pressed;
                        longRun = () -> {
                            longFired = true;
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (listener != null && idx < items.length) listener.onAppLongPress(items[idx], downX, downY);
                        };
                        handler.postDelayed(longRun, 420);
                        invalidate();
                    } else {
                        longRun = () -> {
                            longFired = true;
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (listener != null) listener.onDesktopLongPress(downX, downY);
                        };
                        handler.postDelayed(longRun, 480);
                    }
                    return true;
                }
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop) {
                        handler.removeCallbacks(longRun);
                        if (pressed >= 0) {
                            pressed = -1;
                            invalidate();
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP: {
                    handler.removeCallbacks(longRun);
                    int idx = pressed;
                    pressed = -1;
                    invalidate();
                    if (idx >= 0 && !longFired && listener != null && idx < items.length) listener.onAppTap(items[idx]);
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(longRun);
                    pressed = -1;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }

    // =====================================================================
    // DOCK (alt ortada cam çubuk, büyüyen simgeler)
    // =====================================================================
    public static class DockView extends View {
        public static class Item {
            public final AppRepository.AppInfo app;
            public final String special;
            public final Bitmap icon;
            public final String label;

            public Item(AppRepository.AppInfo app, String special, Bitmap icon, String label) {
                this.app = app;
                this.special = special;
                this.icon = icon;
                this.label = label;
            }
        }

        public interface Listener {
            void onItemTap(Item it);
            void onItemLongPress(Item it, float x, float y);
        }

        private final List<Item> items = new ArrayList<>();
        private final List<RectF> hits = new ArrayList<>();
        private final RectF panel = new RectF(), tmp = new RectF();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Listener listener;
        private Runnable longRun;
        private int pressed = -1, hover = -1, sepBeforeLast = 2;
        private boolean longFired;
        private float d, iconPx, gap, pad, padTop, sepGap, hoverX, downX, downY, slop;

        public DockView(Context c) {
            super(c);
            d = dp(c, 1);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        public void setListener(Listener l) { listener = l; }

        public void setItems(List<Item> list) {
            items.clear();
            items.addAll(list);
            requestLayout();
            invalidate();
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int availW = MeasureSpec.getSize(wSpec);
            if (MeasureSpec.getMode(wSpec) == MeasureSpec.UNSPECIFIED) {
                availW = getResources().getDisplayMetrics().widthPixels;
            }
            int n = Math.max(1, items.size());
            gap = d * 8;
            pad = d * 12;
            padTop = d * 30;
            sepGap = d * 10;
            iconPx = d * 52;
            float inner = availW - d * 16;
            if (n * iconPx + (n - 1) * gap + sepGap + 2 * pad > inner) {
                iconPx = (inner - 2 * pad - sepGap - (n - 1) * gap) / n;
            }
            iconPx = Math.max(d * 32, iconPx);
            float w = 2 * pad + n * iconPx + (n - 1) * gap + sepGap;
            setMeasuredDimension((int) Math.min(w, availW), (int) (padTop + iconPx + d * 14));
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { layoutHits(); }

        private void layoutHits() {
            int n = items.size();
            hits.clear();
            if (n == 0 || iconPx <= 0) return;
            float total = n * iconPx + (n - 1) * gap + sepGap;
            float x = (getWidth() - total) / 2f;
            float top = padTop;
            for (int i = 0; i < n; i++) {
                if (i == n - sepBeforeLast) x += sepGap;
                hits.add(new RectF(x, top, x + iconPx, top + iconPx));
                x += iconPx + gap;
            }
            panel.set(hits.get(0).left - pad, d * 16, hits.get(n - 1).right + pad, getHeight());
        }

        @Override protected void onDraw(Canvas c) {
            if (items.isEmpty()) return;
            layoutHits();
            float rad = iconPx * 0.42f;

            // gölge + cam panel
            shadow.setColor(0xFF000000);
            shadow.setShadowLayer(d * 15, 0, d * 7, 0x80000000);
            c.drawRoundRect(panel, rad, rad, shadow);
            Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
            glass.setShader(new LinearGradient(0, panel.top, 0, panel.bottom, 0xA6242A3A, 0x99121726, Shader.TileMode.CLAMP));
            c.drawRoundRect(panel, rad, rad, glass);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(panel.left + d * 0.5f, panel.top + d * 0.5f, panel.right - d * 0.5f, panel.bottom - d * 0.5f, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
            glass.setShader(new LinearGradient(0, panel.top, 0, panel.top + iconPx * 0.55f, 0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(panel, rad, rad, glass);

            // uzaktaki simge önce, parmağın altındaki en son çizilir
            int n = items.size();
            final float hx = hoverX;
            Integer[] order = new Integer[n];
            for (int i = 0; i < n; i++) order[i] = i;
            if (hover >= 0) {
                Arrays.sort(order, (a, b) -> Float.compare(
                        Math.abs(hits.get(b).centerX() - hx), Math.abs(hits.get(a).centerX() - hx)));
            }
            for (int k = 0; k < n; k++) {
                int i = order[k];
                RectF r = hits.get(i);
                Item it = items.get(i);
                if (it.icon == null) continue;
                float dx = hover >= 0 ? Math.abs(r.centerX() - hx) : 99999f;
                float t = Math.max(0f, 1f - dx / (iconPx * 1.7f));
                float f = t * t * (3f - 2f * t);
                float sc = 1f + 0.22f * f;
                float lift = d * 9f * f;
                float size = iconPx * sc;
                float cx = r.centerX(), bottom = r.bottom - lift;
                tmp.set(cx - size / 2f, bottom - size, cx + size / 2f, bottom);
                shadow.setColor(0xFF000000);
                shadow.setShadowLayer(d * 5 * sc, 0, d * 2.5f * sc, 0x80000000);
                c.drawBitmap(it.icon, null, tmp, shadow);
            }
        }

        private int nearestIndex(float x) {
            int best = -1;
            float bd = Float.MAX_VALUE;
            for (int i = 0; i < hits.size(); i++) {
                float dx = Math.abs(x - hits.get(i).centerX());
                if (dx < iconPx * 0.9f && dx < bd) { bd = dx; best = i; }
            }
            return best;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (items.isEmpty()) return false;
            layoutHits();
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (x < panel.left - d * 8 || x > panel.right + d * 8 || y < panel.top - d * 6 || y > getHeight()) return false;
                    downX = x;
                    downY = y;
                    longFired = false;
                    hover = nearestIndex(x);
                    hoverX = x;
                    pressed = hover;
                    if (pressed >= 0) {
                        final int idx = pressed;
                        longRun = () -> {
                            longFired = true;
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (listener != null && idx < items.size()) listener.onItemLongPress(items.get(idx), downX, downY);
                        };
                        handler.postDelayed(longRun, 420);
                    }
                    invalidate();
                    return pressed >= 0;
                case MotionEvent.ACTION_MOVE:
                    hoverX = x;
                    int ni = nearestIndex(x);
                    if (ni != hover) {
                        hover = ni;
                        pressed = ni;
                        invalidate();
                    }
                    if (!longFired && (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop)) {
                        handler.removeCallbacks(longRun);
                    }
                    return true;
                case MotionEvent.ACTION_UP: {
                    handler.removeCallbacks(longRun);
                    int idx = pressed;
                    pressed = -1;
                    hover = -1;
                    invalidate();
                    if (idx >= 0 && !longFired && nearestIndex(x) == idx && listener != null && idx < items.size()) {
                        listener.onItemTap(items.get(idx));
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(longRun);
                    pressed = -1;
                    hover = -1;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }

    // =====================================================================
    // LAUNCHPAD (tüm uygulamalar + arama)
    // =====================================================================
    public static class LaunchpadView extends FrameLayout {
        public interface Listener {
            void onAppTap(AppRepository.AppInfo a);
            void onAppLongPress(AppRepository.AppInfo a, float x, float y);
            void onClose();
        }

        private final List<AppRepository.AppInfo> all = new ArrayList<>(), filtered = new ArrayList<>();
        private final List<RectF> hits = new ArrayList<>();
        private final RectF searchRect = new RectF(), tmp = new RectF();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG), bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final EditText search;
        private Listener listener;
        private Runnable longRun;
        private float d, scroll, maxScroll, gridTop, cellW, cellH, startX, iconPx, downX, downY, lastY, slop;
        private int cols, pressed = -1;
        private boolean dragging, longFired;

        public LaunchpadView(Context c) {
            super(c);
            d = dp(c, 1);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            setWillNotDraw(false);
            setClickable(true);
            setLayerType(LAYER_TYPE_SOFTWARE, null);

            search = new EditText(c);
            search.setSingleLine(true);
            search.setInputType(InputType.TYPE_CLASS_TEXT);
            search.setBackground(null);
            search.setHint("Uygulama ara");
            search.setHintTextColor(0x8CFFFFFF);
            search.setTextColor(0xFFFFFFFF);
            search.setTextSize(17);
            search.setTypeface(IconRenderer.REGULAR);
            search.setPadding((int) (d * 40), 0, (int) (d * 12), 0);
            search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int cc) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int cc) { applyFilter(s.toString()); }
                @Override public void afterTextChanged(Editable s) { }
            });
            addView(search);
        }

        public void setListener(Listener l) { listener = l; }

        public void setApps(List<AppRepository.AppInfo> list) {
            all.clear();
            all.addAll(list);
            applyFilter(search.getText().toString());
        }

        public void open() {
            setVisibility(VISIBLE);
            search.setText("");
            applyFilter("");
            scroll = 0;
            invalidate();
        }

        public void close() {
            setVisibility(GONE);
            search.clearFocus();
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(getWindowToken(), 0);
        }

        private void applyFilter(String q) {
            filtered.clear();
            String query = q == null ? "" : q.trim().toLowerCase(new Locale("tr", "TR"));
            for (AppRepository.AppInfo a : all) {
                if (query.isEmpty() || a.label.toLowerCase(new Locale("tr", "TR")).contains(query)
                        || a.pkg.toLowerCase(Locale.ROOT).contains(query)) {
                    filtered.add(a);
                }
            }
            scroll = 0;
            invalidate();
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
            float sw = Math.min(w - d * 40, d * 560);
            search.measure(MeasureSpec.makeMeasureSpec((int) Math.max(d * 80, sw - d * 4), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec((int) (d * 42), MeasureSpec.EXACTLY));
            setMeasuredDimension(w, h);
        }

        private void compute() {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            float sw = Math.min(w - d * 40, d * 560);
            float top = getPaddingTop() + d * 16;
            searchRect.set((w - sw) / 2f, top, (w + sw) / 2f, top + d * 42);
            iconPx = d * 60;
            cellW = iconPx + d * 22;
            cellH = iconPx + d * 38;
            cols = Math.max(3, Math.min(8, (int) ((w - d * 28) / cellW)));
            startX = (w - cols * cellW) / 2f;
            gridTop = searchRect.bottom + d * 22;
            int rows = (filtered.size() + cols - 1) / cols;
            float viewH = h - gridTop - d * 18;
            maxScroll = Math.max(0, rows * cellH - viewH);
            scroll = Math.max(0, Math.min(scroll, maxScroll));
        }

        private void buildHits() {
            hits.clear();
            for (int i = 0; i < filtered.size(); i++) {
                int col = i % cols, row = i / cols;
                float cx = startX + col * cellW + cellW / 2f;
                float top = gridTop + row * cellH - scroll;
                hits.add(new RectF(cx - cellW / 2f, top, cx + cellW / 2f, top + cellH));
            }
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            compute();
            search.layout((int) searchRect.left + (int) (d * 2), (int) searchRect.top,
                    (int) searchRect.right - (int) (d * 2), (int) searchRect.bottom);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            compute();
            buildHits();

            bg.setShader(new LinearGradient(0, 0, 0, h, 0xC40B0E1A, 0xEB0B0E1A, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, bg);

            // arama kutusu
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x30FFFFFF);
            c.drawRoundRect(searchRect, d * 12, d * 12, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(searchRect, d * 12, d * 12, p);
            // büyüteç
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d * 2f);
            p.setColor(0xCCFFFFFF);
            p.setStrokeCap(Paint.Cap.ROUND);
            float mx = searchRect.left + d * 20, my = searchRect.centerY() - d;
            c.drawCircle(mx, my, d * 6, p);
            c.drawLine(mx + d * 4.6f, my + d * 4.6f, mx + d * 9, my + d * 9, p);
            p.setStrokeCap(Paint.Cap.BUTT);

            if (filtered.isEmpty()) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x99FFFFFF);
                p.setTypeface(IconRenderer.REGULAR);
                p.setTextSize(d * 15);
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText("Uygulama bulunamadı", w / 2f, gridTop + d * 80, p);
                return;
            }

            c.save();
            c.clipRect(0, gridTop - d * 6, w, h);
            for (int i = 0; i < filtered.size() && i < hits.size(); i++) {
                AppRepository.AppInfo a = filtered.get(i);
                Bitmap bm = a.icon;
                if (bm == null) continue;
                RectF r = hits.get(i);
                if (r.bottom < gridTop - d * 6 || r.top > h) continue;
                if (i == pressed) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x26FFFFFF);
                    c.drawRoundRect(r.left + d * 2, r.top + d * 2, r.right - d * 2, r.bottom - d * 2, d * 14, d * 14, p);
                }
                float cx = r.centerX(), ty = r.top + d * 6;
                shadow.setColor(0xFF000000);
                shadow.setShadowLayer(d * 6, 0, d * 3, 0x80000000);
                tmp.set(cx - iconPx / 2f, ty, cx + iconPx / 2f, ty + iconPx);
                c.drawBitmap(bm, null, tmp, shadow);

                p.setStyle(Paint.Style.FILL);
                p.setTypeface(IconRenderer.MEDIUM);
                p.setTextSize(d * 12);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(0xFFFFFFFF);
                p.setShadowLayer(d * 3, 0, d, 0xAA000000);
                c.drawText(ellipsize(a.label, p, cellW - d * 8), cx, ty + iconPx + d * 18, p);
                p.clearShadowLayer();
            }
            c.restore();

            // kaydırma çubuğu
            if (maxScroll > 0) {
                float viewH = h - gridTop - d * 18;
                float barH = Math.max(d * 30, viewH * viewH / (viewH + maxScroll));
                float barY = gridTop + (viewH - barH) * (scroll / maxScroll);
                p.setColor(0x59FFFFFF);
                c.drawRoundRect(w - d * 7, barY, w - d * 3, barY + barH, d * 2, d * 2, p);
            }
        }

        private int indexAt(float x, float y) {
            for (int i = 0; i < hits.size(); i++) if (hits.get(i).contains(x, y)) return i;
            return -1;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            compute();
            return !searchRect.contains(e.getX(), e.getY());
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    compute();
                    buildHits();
                    downX = x;
                    downY = y;
                    lastY = y;
                    dragging = false;
                    longFired = false;
                    pressed = indexAt(x, y);
                    if (pressed >= 0) {
                        final int idx = pressed, fx = (int) x, fy = (int) y;
                        longRun = () -> {
                            longFired = true;
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (listener != null && idx < filtered.size()) listener.onAppLongPress(filtered.get(idx), fx, fy);
                        };
                        handler.postDelayed(longRun, 420);
                    }
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging && Math.abs(y - downY) > slop) {
                        dragging = true;
                        handler.removeCallbacks(longRun);
                        if (pressed >= 0) { pressed = -1; invalidate(); }
                    }
                    if (dragging) {
                        scroll = Math.max(0, Math.min(maxScroll, scroll - (y - lastY)));
                        invalidate();
                    }
                    lastY = y;
                    return true;
                case MotionEvent.ACTION_UP: {
                    handler.removeCallbacks(longRun);
                    int idx = pressed;
                    pressed = -1;
                    invalidate();
                    if (!dragging && !longFired) {
                        if (idx >= 0) {
                            if (listener != null && idx < filtered.size()) listener.onAppTap(filtered.get(idx));
                        } else if (listener != null) {
                            listener.onClose();
                        }
                    }
                    dragging = false;
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(longRun);
                    pressed = -1;
                    dragging = false;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }

    // =====================================================================
    // SON UYGULAMALAR (Exposé tarzı kartlar)
    // =====================================================================
    public static class RecentsView extends View {
        public interface Listener {
            void onTap(AppRepository.AppInfo a);
            void onClear();
            void onClose();
        }

        private final List<AppRepository.AppInfo> items = new ArrayList<>();
        private final List<RectF> hits = new ArrayList<>();
        private final RectF tmp = new RectF(), clearBtn = new RectF();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG), bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Listener listener;
        private float d, iconPx, cardW, cardH, gridLeft, gridTop;
        private int cols, pressed = -1;

        public RecentsView(Context c) {
            super(c);
            d = dp(c, 1);
            setWillNotDraw(false);
            setClickable(true);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        public void setListener(Listener l) { listener = l; }

        public void setApps(List<AppRepository.AppInfo> list) {
            items.clear();
            items.addAll(list);
            invalidate();
        }

        public void open(List<AppRepository.AppInfo> list) {
            items.clear();
            items.addAll(list);
            setVisibility(VISIBLE);
            invalidate();
        }

        public void close() { setVisibility(GONE); }

        private void compute() {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            float top = getPaddingTop() + d * 10;
            iconPx = d * 60;
            cols = Math.max(2, Math.min(6, (int) ((w - d * 40) / (d * 180))));
            float gw = Math.min(w - d * 40, cols * d * 180f - d * 12);
            cardW = gw / cols - d * 12;
            cardH = d * 132;
            gridLeft = (w - gw) / 2f;
            gridTop = top + d * 58;
            hits.clear();
            for (int i = 0; i < items.size(); i++) {
                int col = i % cols, row = i / cols;
                float l = gridLeft + col * (cardW + d * 12), t = gridTop + row * (cardH + d * 12);
                hits.add(new RectF(l, t, l + cardW, t + cardH));
            }
            clearBtn.set(w - d * 22 - d * 132, top + d * 12, w - d * 22, top + d * 44);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            compute();
            bg.setShader(new LinearGradient(0, 0, 0, h, 0xC40B0E1A, 0xEB0B0E1A, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, bg);

            float top = getPaddingTop() + d * 10;
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(IconRenderer.BOLD);
            p.setTextSize(d * 20);
            p.setTextAlign(Paint.Align.LEFT);
            p.setColor(0xFFFFFFFF);
            c.drawText("Son uygulamalar", d * 24, top + d * 32, p);

            p.setColor(0x26FFFFFF);
            c.drawRoundRect(clearBtn, d * 16, d * 16, p);
            p.setTypeface(IconRenderer.MEDIUM);
            p.setTextSize(d * 12.5f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFFFFFFF);
            c.drawText("Tümünü temizle", clearBtn.centerX(), clearBtn.centerY() + d * 4.5f, p);

            if (items.isEmpty()) {
                p.setTypeface(IconRenderer.REGULAR);
                p.setTextSize(d * 14);
                p.setColor(0x99FFFFFF);
                c.drawText("Henüz uygulama açmadın.", w / 2f, gridTop + d * 60, p);
                return;
            }
            for (int i = 0; i < items.size() && i < hits.size(); i++) {
                AppRepository.AppInfo a = items.get(i);
                RectF r = hits.get(i);
                p.setStyle(Paint.Style.FILL);
                p.setColor(i == pressed ? 0xCC2B3245 : 0xB3202533);
                c.drawRoundRect(r, d * 16, d * 16, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d);
                p.setColor(i == pressed ? 0x803D8BFF : 0x30FFFFFF);
                c.drawRoundRect(r, d * 16, d * 16, p);
                if (a.icon == null) continue;
                float cx = r.centerX(), ty = r.top + d * 18;
                shadow.setColor(0xFF000000);
                shadow.setShadowLayer(d * 5, 0, d * 3, 0x80000000);
                tmp.set(cx - iconPx / 2f, ty, cx + iconPx / 2f, ty + iconPx);
                c.drawBitmap(a.icon, null, tmp, shadow);
                p.setStyle(Paint.Style.FILL);
                p.setTypeface(IconRenderer.MEDIUM);
                p.setTextSize(d * 12);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(0xFFFFFFFF);
                p.setShadowLayer(d * 2, 0, d, 0xAA000000);
                c.drawText(ellipsize(a.label, p, cardW - d * 16), cx, r.bottom - d * 14, p);
                p.clearShadowLayer();
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            compute();
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (clearBtn.contains(x, y)) return true;
                    pressed = -1;
                    for (int i = 0; i < hits.size(); i++) {
                        if (hits.get(i).contains(x, y)) { pressed = i; break; }
                    }
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP: {
                    if (clearBtn.contains(x, y)) {
                        if (listener != null) listener.onClear();
                        return true;
                    }
                    int idx = pressed;
                    pressed = -1;
                    invalidate();
                    if (idx >= 0 && idx < items.size()) {
                        if (listener != null) listener.onTap(items.get(idx));
                    } else if (listener != null) {
                        listener.onClose();
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    pressed = -1;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }
}
