package com.macdex.launcher;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.DisplayMetrics;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Uygulama listesi, simgeler, dock sabitleri, son uygulamalar ve pencere açma işleri.
 * Tüm ağır işler arka plan thread'inde yapılır, sonuç ana thread'e post edilir.
 */
public class AppRepository {

    public static class AppInfo {
        public final String pkg, label, activity;
        public final Drawable drawable;
        public volatile Bitmap icon;

        AppInfo(String pkg, String label, String activity, Drawable d) {
            this.pkg = pkg;
            this.label = label;
            this.activity = activity;
            this.drawable = d;
        }
    }

    private static AppRepository inst;
    private final Context ctx;
    public final SharedPreferences sp;
    private final List<AppInfo> apps = new ArrayList<>();
    private final Map<String, AppInfo> index = new HashMap<>();
    private final List<String> pins = new ArrayList<>();
    private volatile boolean loaded;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final int ICON = 160;
    private static final Locale TR = new Locale("tr", "TR");

    public static synchronized AppRepository get(Context c) {
        if (inst == null) inst = new AppRepository(c.getApplicationContext());
        return inst;
    }

    private AppRepository(Context c) {
        ctx = c;
        sp = c.getSharedPreferences("macdex", Context.MODE_PRIVATE);
    }

    // ---------------- Ayarlar (SharedPreferences) ----------------

    public boolean floating() { return sp.getBoolean("floating", true); }
    public void setFloating(boolean v) { sp.edit().putBoolean("floating", v).apply(); }

    public boolean macIcons() { return sp.getBoolean("mac_icons", true); }
    public void setMacIcons(boolean v) { sp.edit().putBoolean("mac_icons", v).apply(); }

    public boolean desktopOn() { return sp.getBoolean("desktop_on", true); }
    public void setDesktopOn(boolean v) { sp.edit().putBoolean("desktop_on", v).apply(); }

    public int wallpaper() { return sp.getInt("wallpaper", 0) % LauncherViews.WallpaperView.STYLE_COUNT; }
    public void setWallpaper(int v) { sp.edit().putInt("wallpaper", v).apply(); }

    public boolean widgetOn() { return sp.getBoolean("widget_on", true); }
    public void setWidgetOn(boolean v) { sp.edit().putBoolean("widget_on", v).apply(); }

    // ---------------- Uygulamalar ----------------

    public boolean loaded() { return loaded; }
    public List<AppInfo> apps() { return apps; }
    public AppInfo byPkg(String pkg) { return index.get(pkg); }

    public List<AppInfo> pins() {
        List<AppInfo> out = new ArrayList<>();
        for (String p : pins) {
            AppInfo a = index.get(p);
            if (a != null) out.add(a);
        }
        return out;
    }

    public void load(final Runnable done) {
        if (loaded) {
            if (done != null) main.post(done);
            return;
        }
        new Thread(() -> {
            doLoad();
            main.post(() -> { if (done != null) done.run(); });
        }, "macdex-load").start();
    }

    public void reload(final Runnable done) {
        loaded = false;
        new Thread(() -> {
            doLoad();
            main.post(() -> { if (done != null) done.run(); });
        }, "macdex-reload").start();
    }

    /** Simgeleri yeni ayarla (Mac simge paketi aç/kapa) yeniden çizer. */
    public void rerenderIcons(final Runnable done) {
        final List<AppInfo> copy = new ArrayList<>(apps);
        new Thread(() -> {
            boolean mac = macIcons();
            for (AppInfo a : copy) a.icon = IconRenderer.appIcon(a.drawable, a.pkg, ICON, mac);
            main.post(() -> { if (done != null) done.run(); });
        }, "macdex-icons").start();
    }

    private void doLoad() {
        PackageManager pm = ctx.getPackageManager();
        Intent it = new Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(it, 0);
        List<AppInfo> list = new ArrayList<>();
        Map<String, AppInfo> seen = new HashMap<>();
        for (ResolveInfo ri : ris) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ctx.getPackageName())) continue; // kendimizi gösterme
            if (seen.containsKey(pkg)) continue;          // paket başına tek simge
            String label = String.valueOf(ri.loadLabel(pm)).trim();
            if (label.isEmpty()) label = pkg;
            Drawable d;
            try {
                d = ri.loadIcon(pm);
            } catch (Throwable t) {
                continue;
            }
            AppInfo a = new AppInfo(pkg, label, ri.activityInfo.name, d);
            seen.put(pkg, a);
            list.add(a);
        }
        final Collator col = Collator.getInstance(TR);
        Collections.sort(list, (a, b) -> col.compare(a.label, b.label));

        final boolean mac = macIcons();
        final List<String> newPins = new ArrayList<>();
        // 1) sistemin varsayılan uygulamaları (telefon, mesaj, tarayıcı, kamera)
        addPin(newPins, seen, riPkg(pm, new Intent(Intent.ACTION_DIAL)));
        addPin(newPins, seen, riPkg(pm, new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))));
        addPin(newPins, seen, riPkg(pm, new Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com"))));
        addPin(newPins, seen, riPkg(pm, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
        // 2) yoksa isimden tahmin et
        String[] keys = {"dialer", "telefon", "phone", "contact", "rehber", "messaging", "sms", "mesaj", "mms", "browser", "taray", "chrome", "camera", "kamera"};
        for (String k : keys) {
            if (newPins.size() >= 4) break;
            for (AppInfo a : list) {
                if (newPins.size() >= 4) break;
                if (newPins.contains(a.pkg)) continue;
                if (a.pkg.toLowerCase(Locale.ROOT).contains(k) || a.label.toLowerCase(TR).contains(k)) {
                    addPin(newPins, seen, a.pkg);
                }
            }
        }

        for (AppInfo a : list) a.icon = IconRenderer.appIcon(a.drawable, a.pkg, ICON, mac);

        final List<AppInfo> unique = list;
        final Map<String, AppInfo> newIndex = seen;
        main.post(() -> {
            index.clear();
            index.putAll(newIndex);
            pins.clear();
            pins.addAll(newPins);
            apps.clear();
            apps.addAll(unique);
            loaded = true;
        });
    }

    private static void addPin(List<String> out, Map<String, AppInfo> seen, String pkg) {
        if (pkg != null && seen.containsKey(pkg) && !out.contains(pkg) && out.size() < 4) out.add(pkg);
    }

    private static String riPkg(PackageManager pm, Intent i) {
        try {
            ResolveInfo ri = pm.resolveActivity(i, 0);
            return ri != null && ri.activityInfo != null ? ri.activityInfo.packageName : null;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------- Masaüstü simgeleri ----------------

    public List<AppInfo> desktopApps() {
        List<AppInfo> out = new ArrayList<>();
        String csv = sp.getString("desktop", null);
        if (csv != null) {
            for (String p : csv.split(",")) {
                AppInfo a = index.get(p);
                if (a != null && !out.contains(a)) out.add(a);
            }
            return out;
        }
        // Varsayılan: dock'ta olmayan ilk 10 uygulama
        for (AppInfo a : apps) {
            if (out.size() >= 10) break;
            if (pins.contains(a.pkg)) continue;
            out.add(a);
        }
        return out;
    }

    public boolean onDesktop(String pkg) {
        for (AppInfo a : desktopApps()) if (a.pkg.equals(pkg)) return true;
        return false;
    }

    public void setDesktop(List<AppInfo> list) {
        StringBuilder sb = new StringBuilder();
        for (AppInfo a : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(a.pkg);
        }
        sp.edit().putString("desktop", sb.toString()).apply();
    }

    public void addDesktop(AppInfo a) {
        List<AppInfo> l = desktopApps();
        if (!l.contains(a)) l.add(a);
        setDesktop(l);
    }

    public void removeDesktop(AppInfo a) {
        List<AppInfo> l = desktopApps();
        l.remove(a);
        setDesktop(l);
    }

    public void resetDesktop() {
        sp.edit().remove("desktop").apply();
    }

    // ---------------- Son uygulamalar ----------------

    public List<AppInfo> recentsApps() {
        List<AppInfo> out = new ArrayList<>();
        String csv = sp.getString("recents", "");
        if (csv.isEmpty()) return out;
        for (String p : csv.split(",")) {
            AppInfo a = index.get(p);
            if (a != null) out.add(a);
        }
        return out;
    }

    private void pushRecent(String pkg) {
        List<String> l = new ArrayList<>();
        l.add(pkg);
        for (String p : sp.getString("recents", "").split(",")) {
            if (!p.isEmpty() && !p.equals(pkg) && l.size() < 8) l.add(p);
        }
        StringBuilder sb = new StringBuilder();
        for (String p : l) {
            if (sb.length() > 0) sb.append(',');
            sb.append(p);
        }
        sp.edit().putString("recents", sb.toString()).apply();
    }

    public void clearRecents() {
        sp.edit().remove("recents").apply();
    }

    // ---------------- Uygulama açma ----------------

    public void launch(AppInfo a, boolean floating) {
        if (a == null) return;
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(a.pkg, a.activity);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        pushRecent(a.pkg);
        if (floating && launchFloating(i)) return;
        try {
            ctx.startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Kayan pencere açma. Üç yol sırayla denenir:
     * 1) Genel API: sadece pencere sınırları (launch bounds). Cihaz serbest pencereyi destekliyorsa
     *    Android bu uygulamayı yüzer pencerede açar.
     * 2) Pencere modu 5 (serbest pencere) ek olarak gizli yöntemle ayarlanır.
     * 3) Hiçbiri olmazsa normal tam ekran açılır.
     */
    private boolean launchFloating(Intent base) {
        Rect bounds = floatingBounds();

        // 1) Genel API: yalnızca sınırlar
        try {
            Intent i = new Intent(base);
            i.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityOptions o = ActivityOptions.makeBasic();
            o.setLaunchBounds(bounds);
            ctx.startActivity(i, o.toBundle());
            return true;
        } catch (Throwable ignored) {
        }

        // 2) Sınırlar + serbest pencere modu (gizli yöntem)
        try {
            Intent i = new Intent(base);
            i.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ActivityOptions o = ActivityOptions.makeBasic();
            o.setLaunchBounds(bounds);
            try {
                java.lang.reflect.Method m = ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class);
                m.invoke(o, 5);
            } catch (Throwable ignoredMode) {
                // Gizli yöntem engelliyse sadece sınırlarla dene
            }
            ctx.startActivity(i, o.toBundle());
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Kayan pencere için ekranın ortasında, yönüne göre uygun boyut. */
    public Rect floatingBounds() {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int sw = dm.widthPixels, sh = dm.heightPixels;
        boolean land = sw > sh;
        int w = (int) (sw * (land ? 0.54f : 0.88f));
        int h = (int) (sh * (land ? 0.72f : 0.56f));
        w = Math.min(sw, Math.max(w, (int) (320 * dm.density)));
        h = Math.min(sh, Math.max(h, (int) (360 * dm.density)));
        int x = (sw - w) / 2;
        int y = (int) (sh * (land ? 0.09f : 0.14f));
        return new Rect(x, y, x + w, y + h);
    }
}
