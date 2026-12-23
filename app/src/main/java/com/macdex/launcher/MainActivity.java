package com.macdex.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * MacDex Launcher: Samsung DeX benzeri masaüstü + macOS görünümü.
 * Tek aktivite; tüm ekranlar bu aktivitenin içinde katman olarak açılır.
 */
public class MainActivity extends Activity implements
        LauncherViews.MenuBarView.Listener,
        LauncherViews.DesktopView.Listener,
        LauncherViews.DockView.Listener,
        LauncherViews.LaunchpadView.Listener,
        LauncherViews.RecentsView.Listener {

    private AppRepository repo;
    private FrameLayout root, overlay;
    private LauncherViews.WallpaperView wallpaper;
    private LauncherViews.MenuBarView menuBar;
    private LauncherViews.DesktopView desktop;
    private LauncherViews.DockView dock;
    private LauncherViews.LaunchpadView launchpad;
    private LauncherViews.RecentsView recents;
    private float d;
    private int insetBottom, barH;

    private static final String[] WALLPAPER_NAMES = {
            "Ventura", "Sonoma", "Gece", "Monterey", "Big Sur", "Sierra", "Mojave", "Grafit"
    };

    private static final String HELP_TEXT =
            "MASAÜSTÜ\n" +
            "• Simgeye dokun: uygulama açılır (Kayan mod açıksa küçük pencerede).\n" +
            "• Simgeye basılı tut: menü açılır. Oradan tam ekran aç, kayan pencerede aç, uygulama bilgilerine git veya masaüstünden kaldır.\n" +
            "• Boş bir yere basılı tut: duvar kağıdını değiştir, saat widget'ını aç/kapa, masaüstünü sıfırla.\n" +
            "• Simgeler sağ üstten başlar, Mac gibi. Sol üstte saat ve tarih widget'ı vardır.\n\n" +
            "DOCK (alt çubuk)\n" +
            "• Sol baştaki simge: Uygulamalar ekranı (Launchpad). Ara, uygulamayı aç. Basılı tutup masaüstüne ekleyebilirsin.\n" +
            "• Ortadaki simgeler: telefon, mesaj, tarayıcı, kamera gibi sabit uygulamalar.\n" +
            "• Sağdaki iki simge: Son uygulamalar ve Ayarlar.\n" +
            "• Parmağını dock üzerinde kaydırırsan simgeler büyür (Mac dock efekti).\n\n" +
            "MENÜ ÇUBUĞU (üstte)\n" +
            "• Solda MacDex logosu, sağda kayan pencere düğmesi, pil ve saat vardır.\n" +
            "• Sağdaki yeşil \"Kayan Açık\" düğmesi: dokununca tüm uygulamalar kayan pencerede ya da tam ekran açılır.\n" +
            "• Ayarlar, duvar kağıdı, simge paketi ve diğer her şey dock'taki Ayarlar simgesinden yapılır.\n\n" +
            "KAYAN PENCERE\n" +
            "Kayan pencere, Android'in \"serbest pencere\" (freeform) özelliğini kullanır. HyperOS'ta birçok uygulama bu modda küçük pencerede açılır. Açılmazsa:\n" +
            "1) Telefonu yeniden başlatmayı dene.\n" +
            "2) Ayarlar > Ek ayarlar > Geliştirici seçenekleri bölümünü aç. \"Serbest biçimli pencereleri etkinleştir\" (Enable freeform windows) seçeneği varsa aç.\n" +
            "Not: Xiaomi'nin kendi \"Küçük pencere\"si sistem uygulamasına aittir. Normal bir launcher onu doğrudan çağıramaz; bu yüzden burada Android'in standart yöntemi kullanılır. Açılan pencereyi parmağınla taşıyıp boyutlandırabilirsin.\n\n" +
            "YATAY / DİKEY\n" +
            "Launcher iki yönde de çalışır. Yatayda daha çok simge sığar, pencere daha geniş açılır. Dikeyde menü çubuğu sadeleşir, saat widget'ı üstte kalır.\n\n" +
            "VARSAYILAN BAŞLATICI\n" +
            "Ayarlar > Uygulamalar > Varsayılan uygulamalar > Ana ekran uygulaması > MacDex Launcher. Artık ana ekran tuşu bu launcher'ı açar.\n\n" +
            "İPUCU: Dock'taki \"Son uygulamalar\" simgesi bu launcher'dan açtığın uygulamaları gösterir.";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        repo = AppRepository.get(this);
        d = getResources().getDisplayMetrics().density;

        Window win = getWindow();
        win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        win.setStatusBarColor(Color.TRANSPARENT);
        win.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 28) {
            win.getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        if (Build.VERSION.SDK_INT >= 30) win.setDecorFitsSystemWindows(false);

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF070912);
        setContentView(root);

        wallpaper = new LauncherViews.WallpaperView(this);
        root.addView(wallpaper, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        desktop = new LauncherViews.DesktopView(this);
        desktop.setListener(this);
        root.addView(desktop, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        dock = new LauncherViews.DockView(this);
        dock.setListener(this);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dlp.bottomMargin = (int) (d * 8);
        root.addView(dock, dlp);

        launchpad = new LauncherViews.LaunchpadView(this);
        launchpad.setListener(this);
        launchpad.setVisibility(View.GONE);
        root.addView(launchpad, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        recents = new LauncherViews.RecentsView(this);
        recents.setListener(this);
        recents.setVisibility(View.GONE);
        root.addView(recents, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        menuBar = new LauncherViews.MenuBarView(this);
        menuBar.setListener(this);
        barH = (int) (d * 34);
        root.addView(menuBar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        overlay = new FrameLayout(this);
        root.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0, left = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top;
                bottom = i.bottom;
                left = i.left;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            applyInsets(top, left, bottom);
            return insets;
        });

        wallpaper.setStyle(repo.wallpaper());
        menuBar.setFloating(repo.floating());
        desktop.setWidgetOn(repo.widgetOn());
        desktop.setVisibility(repo.desktopOn() ? View.VISIBLE : View.GONE);

        repo.load(this::refreshAll);
    }

    // ---------------- Sistem çubukları ve kenar boşlukları ----------------

    private void hideSystemBars() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            }
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideSystemBars();
    }

    @Override protected void onResume() {
        super.onResume();
        hideSystemBars();
        if (repo.loaded()) refreshAll();
    }

    private void applyInsets(int top, int left, int bottom) {
        insetBottom = bottom;
        menuBar.setInsets(top, left);
        int barBottom = top + barH;
        desktop.setTopPad(barBottom);
        launchpad.setPadding(0, barBottom, 0, 0);
        recents.setPadding(0, barBottom, 0, 0);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dock.getLayoutParams();
        int bm = bottom + (int) (d * 8);
        if (lp.bottomMargin != bm) {
            lp.bottomMargin = bm;
            dock.setLayoutParams(lp);
        }
    }

    // ---------------- Veri yenileme ----------------

    private void refreshAll() {
        desktop.setApps(repo.desktopApps());
        launchpad.setApps(new ArrayList<>(repo.apps()));
        refreshDock();
        if (recents.getVisibility() == View.VISIBLE) recents.setApps(repo.recentsApps());
    }

    private void refreshDock() {
        List<LauncherViews.DockView.Item> items = new ArrayList<>();
        items.add(new LauncherViews.DockView.Item(null, "launchpad", IconRenderer.specialIcon("launchpad", 160), "Uygulamalar"));
        for (AppRepository.AppInfo a : repo.pins()) {
            items.add(new LauncherViews.DockView.Item(a, null, a.icon, a.label));
        }
        items.add(new LauncherViews.DockView.Item(null, "recents", IconRenderer.specialIcon("recents", 160), "Son uygulamalar"));
        items.add(new LauncherViews.DockView.Item(null, "settings", IconRenderer.specialIcon("settings", 160), "Ayarlar"));
        dock.setItems(items);
    }

    // ---------------- Ekran açma / kapama ----------------

    private void openLaunchpad() {
        clearOverlay();
        recents.close();
        launchpad.open();
    }

    private void openRecents() {
        clearOverlay();
        launchpad.close();
        recents.open(repo.recentsApps());
    }

    private void closeOverlays() {
        clearOverlay();
        launchpad.close();
        recents.close();
    }

    private void clearOverlay() {
        overlay.removeAllViews();
    }

    @Override public void onBackPressed() {
        if (overlay.getChildCount() > 0) { clearOverlay(); return; }
        if (launchpad.getVisibility() == View.VISIBLE) { launchpad.close(); return; }
        if (recents.getVisibility() == View.VISIBLE) { recents.close(); return; }
        hideSystemBars();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        closeOverlays();
        if (repo.loaded()) refreshAll();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        closeOverlays();
        root.requestApplyInsets();
        hideSystemBars();
    }

    // ---------------- Listener'lar ----------------

    // Menü çubuğu (sadece kayan pencere düğmesi)
    @Override public void onFloatingTap() {
        toggleFloating();
        toast(repo.floating() ? "Kayan pencereler açık" : "Tam ekran modu");
    }

    private void toggleFloating() {
        repo.setFloating(!repo.floating());
        menuBar.setFloating(repo.floating());
    }

    private void toggleDesktop() {
        boolean v = !repo.desktopOn();
        repo.setDesktopOn(v);
        desktop.setVisibility(v ? View.VISIBLE : View.GONE);
    }

    private void toggleMacIcons() {
        repo.setMacIcons(!repo.macIcons());
        toast("Simgeler yeniden çiziliyor…");
        repo.rerenderIcons(this::refreshAll);
    }

    private void setWallpaperStyle(int s) {
        int n = LauncherViews.WallpaperView.STYLE_COUNT;
        s = ((s % n) + n) % n;
        repo.setWallpaper(s);
        wallpaper.setStyle(s);
    }

    private void cycleWallpaper() {
        int s = (repo.wallpaper() + 1) % LauncherViews.WallpaperView.STYLE_COUNT;
        setWallpaperStyle(s);
        toast("Duvar kağıdı: " + WALLPAPER_NAMES[s]);
    }

    private void toggleWidget() {
        boolean v = !repo.widgetOn();
        repo.setWidgetOn(v);
        desktop.setWidgetOn(v);
    }

    // Masaüstü + Launchpad (aynı imza)
    @Override public void onAppTap(AppRepository.AppInfo a) {
        closeOverlays();
        repo.launch(a, repo.floating());
    }

    @Override public void onAppLongPress(AppRepository.AppInfo a, float x, float y) {
        View src = launchpad.getVisibility() == View.VISIBLE ? launchpad : desktop;
        float[] p = toRoot(src, x, y);
        showAppMenu(a, p[0], p[1] + d * 14, false);
    }

    // Masaüstünde boş alana basılı tutma
    @Override public void onDesktopLongPress(float x, float y) {
        float[] p = toRoot(desktop, x, y);
        List<String> labels = new ArrayList<>();
        List<Runnable> runs = new ArrayList<>();
        labels.add("Duvar kağıdını değiştir");
        runs.add(this::cycleWallpaper);
        labels.add((repo.widgetOn() ? "✓ " : "    ") + "Saat widget'ı");
        runs.add(this::toggleWidget);
        labels.add("Masaüstünü sıfırla");
        runs.add(() -> { repo.resetDesktop(); desktop.setApps(repo.desktopApps()); toast("Masaüstü sıfırlandı"); });
        labels.add("Ayarlar");
        runs.add(this::openSettings);
        labels.add("Nasıl kullanılır?");
        runs.add(this::openHelp);
        showDropdown(p[0], p[1], false, labels.toArray(new String[0]), i -> runs.get(i).run(), null);
    }

    // Launchpad + Recents kapatma (aynı imza)
    @Override public void onClose() {
        launchpad.close();
        recents.close();
    }

    // Dock
    @Override public void onItemTap(LauncherViews.DockView.Item it) {
        clearOverlay();
        if (it.special != null) {
            if (it.special.equals("launchpad")) openLaunchpad();
            else if (it.special.equals("recents")) openRecents();
            else openSettings();
            return;
        }
        launchpad.close();
        recents.close();
        repo.launch(it.app, repo.floating());
    }

    @Override public void onItemLongPress(LauncherViews.DockView.Item it, float x, float y) {
        if (it.app == null) return;
        float[] p = toRoot(dock, x, y);
        showAppMenu(it.app, p[0], p[1] - d * 6, true);
    }

    // Recents
    @Override public void onTap(AppRepository.AppInfo a) {
        closeOverlays();
        repo.launch(a, repo.floating());
    }

    @Override public void onClear() {
        repo.clearRecents();
        recents.setApps(repo.recentsApps());
        toast("Son uygulamalar temizlendi");
    }

    // ---------------- Uygulama menüsü ----------------

    private float[] toRoot(View src, float x, float y) {
        int[] a = new int[2], b = new int[2];
        src.getLocationInWindow(a);
        root.getLocationInWindow(b);
        return new float[]{a[0] + x - b[0], a[1] + y - b[1]};
    }

    private void showAppMenu(final AppRepository.AppInfo a, float x, float y, boolean above) {
        List<String> labels = new ArrayList<>();
        List<Runnable> runs = new ArrayList<>();
        labels.add("Aç (tam ekran)");
        runs.add(() -> { closeOverlays(); repo.launch(a, false); });
        labels.add("Kayan pencerede aç");
        runs.add(() -> { closeOverlays(); repo.launch(a, true); });
        if (repo.onDesktop(a.pkg)) {
            labels.add("Masaüstünden kaldır");
            runs.add(() -> { repo.removeDesktop(a); desktop.setApps(repo.desktopApps()); });
        } else {
            labels.add("Masaüstüne ekle");
            runs.add(() -> { repo.addDesktop(a); desktop.setApps(repo.desktopApps()); toast("Masaüstüne eklendi"); });
        }
        labels.add("Uygulama bilgileri");
        runs.add(() -> {
            closeOverlays();
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg)));
            } catch (Throwable t) {
                toast("Uygulama bilgisi açılamadı");
            }
        });
        showDropdown(x, y, above, labels.toArray(new String[0]), i -> runs.get(i).run(), null);
    }

    // ---------------- Açılır liste (dropdown) ----------------

    private TextView textView(String s, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? IconRenderer.BOLD : IconRenderer.REGULAR);
        return tv;
    }

    private void showDropdown(float ax, float ay, boolean above, final String[] items, final IntConsumer pick, final Runnable onDismiss) {
        clearOverlay();
        View scrim = new View(this);
        scrim.setOnClickListener(v -> {
            clearOverlay();
            if (onDismiss != null) onDismiss.run();
        });
        overlay.addView(scrim, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2161924);
        bg.setCornerRadius(d * 12);
        bg.setStroke(Math.max(1, (int) (d * 0.8f)), 0x40FFFFFF);
        card.setBackground(bg);
        card.setPadding((int) (d * 6), (int) (d * 6), (int) (d * 6), (int) (d * 6));
        card.setClickable(true);
        card.setElevation(d * 10);

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            TextView tv = textView(items[i], 14f, 0xFFFFFFFF, false);
            tv.setPadding((int) (d * 12), (int) (d * 9), (int) (d * 16), (int) (d * 9));
            tv.setMinWidth((int) (d * 190));
            tv.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, null));
            tv.setOnClickListener(v -> {
                clearOverlay();
                if (onDismiss != null) onDismiss.run();
                pick.accept(idx);
            });
            card.addView(tv);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        overlay.addView(card, lp);

        card.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0, root.getWidth()), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int cw = card.getMeasuredWidth(), ch = card.getMeasuredHeight();
        int rw = root.getWidth(), rh = root.getHeight();
        int x = (int) Math.max(d * 8, Math.min(ax, rw - cw - d * 8));
        int y = above ? (int) (ay - ch) : (int) (ay);
        y = Math.max((int) (d * 4), Math.min(y, rh - ch - (int) (d * 16)));
        lp.leftMargin = x;
        lp.topMargin = y;
        card.setLayoutParams(lp);
    }

    // ---------------- Kart paneli (Ayarlar, Yardım) ----------------

    private LinearLayout cardBox() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColors(new int[]{0xF51E2230, 0xF5141722});
        bg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        bg.setCornerRadius(d * 18);
        bg.setStroke(Math.max(1, (int) (d * 0.8f)), 0x38FFFFFF);
        card.setBackground(bg);
        card.setPadding((int) (d * 20), (int) (d * 18), (int) (d * 20), (int) (d * 16));
        card.setClickable(true);
        card.setElevation(d * 14);
        return card;
    }

    private void showCard(View card, int widthPx) {
        clearOverlay();
        View scrim = new View(this);
        scrim.setOnClickListener(v -> clearOverlay());
        overlay.addView(scrim, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlay.addView(card, new FrameLayout.LayoutParams(
                widthPx, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    /** İçeriği ekrana sığmayan kartı kaydırılabilir yapar. */
    private void showScrollCard(View card, int widthPx) {
        clearOverlay();
        View scrim = new View(this);
        scrim.setOnClickListener(v -> clearOverlay());
        overlay.addView(scrim, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        sv.addView(card, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        int maxH = (int) (root.getHeight() * 0.84f);
        card.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.min(card.getMeasuredHeight(), maxH);
        overlay.addView(sv, new FrameLayout.LayoutParams(widthPx, h, Gravity.CENTER));
    }

    private void openSettings() {
        LinearLayout card = cardBox();
        int w = Math.min((int) (root.getWidth() - d * 28), (int) (d * 430));
        card.addView(textView("Ayarlar", 20f, 0xFFFFFFFF, true));
        TextView sub = textView("MacDex Launcher 1.1", 12f, 0x99FFFFFF, false);
        sub.setPadding(0, 0, 0, (int) (d * 8));
        card.addView(sub);

        addSwitch(card, "Kayan pencereler", "Dokununca uygulama küçük pencerede açılır", repo.floating(),
                v -> { repo.setFloating(v); menuBar.setFloating(v); });
        addSwitch(card, "Mac simge paketi", "Tüm simgeler renkli yumuşak kare içine oturur", repo.macIcons(),
                v -> { repo.setMacIcons(v); toast("Simgeler yeniden çiziliyor…"); repo.rerenderIcons(this::refreshAll); });
        addSwitch(card, "Masaüstü simgeleri", "Masaüstü kısayollarını göster", repo.desktopOn(),
                v -> { repo.setDesktopOn(v); desktop.setVisibility(v ? View.VISIBLE : View.GONE); });
        addSwitch(card, "Saat widget'ı", "Masaüstünün sol üstünde saat ve tarih", repo.widgetOn(),
                v -> { repo.setWidgetOn(v); desktop.setWidgetOn(v); });

        TextView wt = textView("Duvar kağıdı", 14.5f, 0xFFFFFFFF, true);
        wt.setPadding(0, (int) (d * 10), 0, (int) (d * 6));
        card.addView(wt);
        LinearLayout row = null;
        for (int i = 0; i < WALLPAPER_NAMES.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = (int) (d * 3);
                card.addView(row, rlp);
            }
            final int wi = i;
            boolean sel = repo.wallpaper() == i;
            TextView b = textView(WALLPAPER_NAMES[i], 12.5f, 0xFFFFFFFF, sel);
            b.setGravity(Gravity.CENTER);
            b.setSingleLine(true);
            b.setPadding((int) (d * 2), (int) (d * 9), (int) (d * 2), (int) (d * 9));
            GradientDrawable sb = new GradientDrawable();
            sb.setColor(sel ? 0xFF2F6BFF : 0x26FFFFFF);
            sb.setCornerRadius(d * 10);
            sb.setStroke(Math.max(1, (int) (d * 0.8f)), sel ? 0x803D8BFF : 0x33FFFFFF);
            b.setBackground(sb);
            b.setOnClickListener(v -> {
                setWallpaperStyle(wi);
                openSettings();
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            blp.leftMargin = (int) (d * 2);
            blp.rightMargin = (int) (d * 2);
            row.addView(b, blp);
        }

        addLink(card, "Masaüstünü sıfırla", () -> {
            repo.resetDesktop();
            desktop.setApps(repo.desktopApps());
            toast("Masaüstü sıfırlandı");
        });
        addLink(card, "Son uygulamaları temizle", () -> {
            repo.clearRecents();
            if (recents.getVisibility() == View.VISIBLE) recents.setApps(repo.recentsApps());
            toast("Son uygulamalar temizlendi");
        });
        addLink(card, "Nasıl kullanılır?", this::openHelp);
        addLink(card, "Kapat", this::clearOverlay);
        showScrollCard(card, w);
    }

    private void addSwitch(LinearLayout parent, String title, String desc, boolean checked, BoolFn onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (d * 7), 0, (int) (d * 7));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(textView(title, 14.5f, 0xFFFFFFFF, true));
        col.addView(textView(desc, 11.5f, 0x99FFFFFF, false));
        row.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setPadding(0, 0, 0, 0);
        sw.setOnCheckedChangeListener((b, isChecked) -> onChange.accept(isChecked));
        row.addView(sw, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        parent.addView(row);
    }

    private void addLink(LinearLayout parent, String label, Runnable r) {
        TextView tv = textView(label, 14f, 0xFF6FB6FF, true);
        tv.setPadding((int) (d * 4), (int) (d * 12), (int) (d * 4), (int) (d * 8));
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, null));
        tv.setOnClickListener(v -> r.run());
        parent.addView(tv);
    }

    private void openHelp() {
        LinearLayout card = cardBox();
        int w = Math.min((int) (root.getWidth() - d * 28), (int) (d * 460));
        card.addView(textView("Nasıl kullanılır?", 20f, 0xFFFFFFFF, true));
        ScrollView sv = new ScrollView(this);
        TextView body = textView(HELP_TEXT, 13.5f, 0xE6FFFFFF, false);
        body.setLineSpacing(0, 1.15f);
        body.setPadding(0, (int) (d * 10), 0, (int) (d * 6));
        sv.addView(body);
        int maxH = (int) (root.getHeight() * 0.62f);
        card.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, maxH));
        addLink(card, "Kapat", this::clearOverlay);
        showCard(card, w);
    }

    private interface BoolFn { void accept(boolean v); }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
