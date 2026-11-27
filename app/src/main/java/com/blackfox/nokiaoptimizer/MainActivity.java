package com.blackfox.nokiaoptimizer;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(13, 17, 23);
    private final int panel = Color.rgb(25, 32, 42);
    private final int accent = Color.rgb(70, 190, 160);
    private LinearLayout root;
    private TextView stats;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
        refreshStats();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        root.setBackgroundColor(bg);
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("NOKIA OPTIMIZER", 13, accent, true);
        brand.setLetterSpacing(.16f);
        root.addView(brand);
        TextView heading = text("Управление\\nпроизводительностью", 27, Color.WHITE, true);
        LinearLayout.LayoutParams hp = params(-1, -2); hp.topMargin = dp(10);
        root.addView(heading, hp);
        TextView sub = text("Nokia G22 • Android " + Build.VERSION.RELEASE + " • без Root", 13, 0xff9aa7b5, false);
        LinearLayout.LayoutParams sp = params(-1, -2); sp.topMargin = dp(8); sp.bottomMargin = dp(22);
        root.addView(sub, sp);

        stats = text("Загрузка показателей…", 15, Color.WHITE, false);
        stats.setPadding(dp(16), dp(16), dp(16), dp(16));
        stats.setBackground(round(panel));
        root.addView(stats, params(-1, -2));

        addSection("БЫСТРЫЕ ДЕЙСТВИЯ");
        addAction("Режим энергосбережения", "Открыть системные настройки батареи", Settings.ACTION_BATTERY_SAVER_SETTINGS);
        addAction("Управление приложениями", "Остановить или удалить ненужные приложения", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
        addAction("Сетевые настройки", "Wi-Fi, мобильная сеть и Bluetooth", Settings.ACTION_WIRELESS_SETTINGS);
        addAction("Экран и частота обновления", "Яркость, тайм-аут и плавность", Settings.ACTION_DISPLAY_SETTINGS);
        addAction("Хранилище", "Проверить занятое место и очистить файлы", Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
        addAction("Настройки разработчика", "Анимации и дополнительные параметры", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);

        addSection("ЧТО МОЖНО ОПТИМИЗИРОВАТЬ");
        TextView note = text("Приложение не использует Root и не вмешивается в системные процессы. Android запрещает сторонним приложениям принудительно очищать RAM, удалять кэш других приложений или менять скрытые параметры системы. Кнопки открывают соответствующие системные разделы — изменения остаются под вашим контролем.", 14, 0xffb7c2ce, false);
        note.setPadding(dp(16), dp(15), dp(16), dp(15));
        note.setBackground(round(panel));
        root.addView(note, params(-1, -2));

        TextView refresh = button("↻   Обновить показатели");
        LinearLayout.LayoutParams rp = params(-1, dp(52)); rp.topMargin = dp(20);
        root.addView(refresh, rp);
        refresh.setOnClickListener(v -> refreshStats());
        TextView footer = text("Nokia Optimizer 1.0 • безопасный режим без Root", 11, 0xff657383, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = params(-1, -2); fp.topMargin = dp(22);
        root.addView(footer, fp);
    }

    private void refreshStats() {
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        int level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes(), free = fs.getAvailableBytes();
        long used = total - free;
        String value = String.format(Locale.getDefault(),
            "БАТАРЕЯ       %s%d%%\nОЗУ                 %s свободно\nПАМЯТЬ         %s из %s занято",
            level < 0 ? "— " : "", Math.max(level, 0),
            formatBytes(mi.availMem), formatBytes(used), formatBytes(total));
        stats.setText(value);
    }

    private String formatBytes(long bytes) {
        return String.format(Locale.getDefault(), "%.1f ГБ", bytes / (1024d * 1024d * 1024d));
    }

    private void addSection(String title) {
        TextView t = text(title, 11, accent, true);
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(25); p.bottomMargin = dp(10);
        root.addView(t, p);
    }

    private void addAction(String title, String description, String action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(round(panel));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.bottomMargin = dp(9);
        root.addView(card, cp);
        TextView t = text(title + "   ›", 16, Color.WHITE, true);
        card.addView(t);
        TextView d = text(description, 12, 0xff9aa7b5, false);
        LinearLayout.LayoutParams dp = params(-1, -2); dp.topMargin = dp(5);
        card.addView(d, dp);
        card.setOnClickListener(v -> {
            try { startActivity(new Intent(action)); }
            catch (Exception e) { Toast.makeText(this, "Раздел недоступен на этой версии Android", Toast.LENGTH_SHORT).show(); }
        });
    }

    private TextView button(String s) {
        TextView t = text(s, 15, Color.rgb(8, 20, 25), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(accent));
        return t;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private android.graphics.drawable.GradientDrawable round(int color) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(16)); return d;
    }

    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
}
