package com.blackfox.nokiaoptimizer;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Process;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(13, 17, 23);
    private final int panel = Color.rgb(25, 32, 42);
    private final int accent = Color.rgb(70, 190, 160);
    private final int muted = 0xff9aa7b5;
    private LinearLayout root;
    private LinearLayout findings;
    private TextView summary;
    private TextView score;
    private TextView batteryValue, ramValue, storageValue, networkValue;
    private LinearLayout appUsage;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        buildUi();
        runAnalysis();
    }

    @Override protected void onResume() {
        super.onResume();
        if (root != null) { runAnalysis(); renderAppUsage(); }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(30));
        root.setBackgroundColor(bg);
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("NOKIA OPTIMIZER  /  G22", 12, accent, true);
        brand.setLetterSpacing(.12f);
        root.addView(brand);
        TextView heading = text("Анализ и оптимизация", 26, Color.WHITE, true);
        LinearLayout.LayoutParams hp = params(-1, -2); hp.topMargin = dp(10);
        root.addView(heading, hp);
        TextView sub = text("Android " + Build.VERSION.RELEASE + " • безопасный режим без Root", 13, muted, false);
        LinearLayout.LayoutParams sp = params(-1, -2); sp.topMargin = dp(7); sp.bottomMargin = dp(20);
        root.addView(sub, sp);

        LinearLayout overview = card();
        overview.setPadding(dp(17), dp(16), dp(17), dp(16));
        root.addView(overview, params(-1, -2));
        TextView overviewTitle = text("СОСТОЯНИЕ УСТРОЙСТВА", 11, accent, true);
        overview.addView(overviewTitle);
        score = text("—", 34, Color.WHITE, true);
        LinearLayout.LayoutParams scoreP = params(-1, -2); scoreP.topMargin = dp(8);
        overview.addView(score, scoreP);
        summary = text("Выполняется проверка…", 13, muted, false);
        LinearLayout.LayoutParams sumP = params(-1, -2); sumP.topMargin = dp(4);
        overview.addView(summary, sumP);

        addSection("ТЕКУЩИЕ ПОКАЗАТЕЛИ");
        LinearLayout metrics = card();
        metrics.setPadding(dp(16), dp(14), dp(16), dp(14));
        root.addView(metrics, params(-1, -2));
        batteryValue = metric(metrics, "Батарея");
        ramValue = metric(metrics, "Оперативная память");
        storageValue = metric(metrics, "Внутренняя память");
        networkValue = metric(metrics, "Сеть");

        addSection("ЧТО ОБНАРУЖЕНО И ЧТО ДЕЛАТЬ");
        findings = new LinearLayout(this);
        findings.setOrientation(LinearLayout.VERTICAL);
        root.addView(findings, params(-1, -2));

        addSection("АКТИВНОСТЬ ПРИЛОЖЕНИЙ / 24 ЧАСА");
        appUsage = new LinearLayout(this);
        appUsage.setOrientation(LinearLayout.VERTICAL);
        root.addView(appUsage, params(-1, -2));

        TextView refresh = button("↻   Запустить анализ заново");
        LinearLayout.LayoutParams rp = params(-1, dp(52)); rp.topMargin = dp(18);
        root.addView(refresh, rp);
        refresh.setOnClickListener(v -> { runAnalysis(); renderAppUsage(); });
        renderAppUsage();

        addSection("ИНСТРУМЕНТЫ");
        addAction("Экономия батареи", "Включить системный режим энергосбережения", Settings.ACTION_BATTERY_SAVER_SETTINGS);
        addAction("Приложения", "Посмотреть расход батареи и удалить ненужные приложения", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
        addAction("Хранилище", "Найти и удалить ненужные файлы", Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
        addAction("Экран", "Уменьшить яркость и время отключения экрана", Settings.ACTION_DISPLAY_SETTINGS);
        addAction("Сеть", "Настройки Wi-Fi и мобильного подключения", Settings.ACTION_WIRELESS_SETTINGS);

        TextView disclaimer = text("Важно: Android без Root не разрешает стороннему приложению принудительно очищать память, удалять кэш других приложений или отключать системные процессы. Поэтому Optimizer анализирует доступные показатели и предлагает безопасные действия, а не имитирует «ускорение» телефона.", 12, 0xff7f8b99, false);
        LinearLayout.LayoutParams dp = params(-1, -2); dp.topMargin = dp(18);
        root.addView(disclaimer, dp);
        TextView footer = text("Nokia Optimizer 1.2 • локальный анализ, данные не отправляются", 10, 0xff657383, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = params(-1, -2); fp.topMargin = dp(18);
        root.addView(footer, fp);
    }

    private TextView metric(LinearLayout parent, String label) {
        TextView t = text(label + "\n—", 14, Color.WHITE, false);
        LinearLayout.LayoutParams p = params(-1, -2); p.bottomMargin = dp(12);
        parent.addView(t, p);
        return t;
    }

    private void runAnalysis() {
        if (findings == null) return;
        findings.removeAllViews();
        List<String> issues = new ArrayList<>();
        List<String> advice = new ArrayList<>();
        int points = 100;

        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        int battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        Intent batteryIntent = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int tempTenths = batteryIntent == null ? -1 : batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        int status = batteryIntent == null ? -1 : batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        String tempText = tempTenths > 0 ? String.format(Locale.getDefault(), "%.1f °C", tempTenths / 10f) : "нет данных";
        batteryValue.setText("Батарея\n" + (battery >= 0 ? battery + "%" : "нет данных") + "  •  " + (charging ? "заряжается" : "не заряжается") + "  •  " + tempText);

        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        int ramFree = mi.totalMem > 0 ? (int)(mi.availMem * 100 / mi.totalMem) : 0;
        ramValue.setText("ОЗУ\n" + formatBytes(mi.availMem) + " свободно из " + formatBytes(mi.totalMem) + "  •  " + ramFree + "% свободно");

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes(), free = fs.getAvailableBytes(), used = total - free;
        int storageUsed = total > 0 ? (int)(used * 100 / total) : 0;
        storageValue.setText("Память\n" + formatBytes(free) + " свободно из " + formatBytes(total) + "  •  занято " + storageUsed + "%");

        boolean online = hasNetwork();
        networkValue.setText("Подключение\n" + (online ? "Есть доступ к сети" : "Нет подтверждённого подключения"));

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean saver = pm != null && pm.isPowerSaveMode();

        if (battery >= 0 && battery <= 20 && !charging) {
            points -= 15;
            issues.add("Низкий заряд батареи (" + battery + "%).");
            advice.add("Включи энергосбережение, снизь яркость и проверь, какие приложения расходуют заряд в фоне.");
        } else if (battery > 0 && battery < 40 && !charging) {
            points -= 5;
            advice.add("Заряд ниже 40%. Если нужно продлить автономность, включи энергосбережение.");
        }
        if (tempTenths >= 450) {
            points -= 20;
            issues.add("Батарея нагрета до " + tempText + ".");
            advice.add("Сними телефон с зарядки, убери его от солнца и тяжёлых игр до остывания.");
        } else if (tempTenths >= 400) {
            points -= 8;
            advice.add("Телефон заметно нагрет (" + tempText + "). Дай ему остыть, если нагрев сохраняется.");
        }
        if (ramFree < 10) {
            points -= 15;
            issues.add("Свободно менее 10% оперативной памяти.");
            advice.add("Закрой тяжёлые приложения, которыми сейчас не пользуешься. Не устанавливай «RAM Cleaner»: Android сам управляет памятью.");
        } else if (ramFree < 20) {
            points -= 5;
            advice.add("Свободной ОЗУ меньше 20%. Проверь тяжёлые приложения, если телефон стал медленнее.");
        }
        if (storageUsed >= 95) {
            points -= 20;
            issues.add("Внутренняя память почти заполнена (" + storageUsed + "%).");
            advice.add("Освободи место: удали ненужные видео и загрузки, перенеси фото. Старайся оставить хотя бы 10–15% свободного места.");
        } else if (storageUsed >= 85) {
            points -= 10;
            issues.add("Мало свободного места: занято " + storageUsed + "%.");
            advice.add("Проверь папки Загрузки и Видео, удали ненужные файлы и большие офлайн-загрузки.");
        }
        if (!saver && battery >= 0 && battery <= 25 && !charging) {
            advice.add("Режим энергосбережения сейчас выключен — его можно включить ниже.");
        }
        if (!online) advice.add("Проверь Wi-Fi или мобильную передачу данных, если ожидаешь доступ к интернету.");

        points = Math.max(0, points);
        String state = points >= 85 ? "Хорошее состояние по доступным показателям" : points >= 65 ? "Есть моменты, на которые стоит обратить внимание" : "Нужны действия для улучшения состояния";
        score.setText(points + "/100");
        summary.setText(state + ". Это оценка свободной памяти, заряда и температуры, а не диагностика износа аккумулятора.");

        if (issues.isEmpty()) {
            addFinding("Проблем не обнаружено", "По проверенным параметрам критичных отклонений нет. Это не исключает износ батареи или проблемы отдельных приложений.", accent);
        } else {
            for (String issue : issues) addFinding("ВНИМАНИЕ", issue, 0xffffb45c);
        }
        if (advice.isEmpty()) {
            addFinding("Подсказка", "Продолжай следить за свободным местом и температурой. Повторный анализ можно запустить после изменения настроек.", muted);
        } else {
            for (String tip : advice) addFinding("РЕКОМЕНДАЦИЯ", tip, accent);
        }
        if (saver) addFinding("Энергосбережение", "Системный режим энергосбережения включён.", accent);
        else addFinding("Энергосбережение", "Системный режим энергосбережения выключен.", muted);
    }


    private boolean hasUsageAccess() {
        try {
            AppOpsManager ops = (AppOpsManager)getSystemService(APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) { return false; }
    }

    private void renderAppUsage() {
        if (appUsage == null) return;
        appUsage.removeAllViews();
        if (!hasUsageAccess()) {
            addFindingTo(appUsage, "Нужно разрешение Android",
                "Чтобы показать, какими приложениями чаще пользовались за последние 24 часа, разреши доступ к статистике использования. Данные обрабатываются только на телефоне.",
                0xffffb45c);
            TextView grant = button("Открыть доступ к статистике");
            LinearLayout.LayoutParams gp = params(-1, dp(50)); gp.bottomMargin = dp(8);
            appUsage.addView(grant, gp);
            grant.setOnClickListener(v -> {
                try { startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
                catch (Exception e) { Toast.makeText(this, "Не удалось открыть настройки доступа", Toast.LENGTH_SHORT).show(); }
            });
            return;
        }

        long now = System.currentTimeMillis();
        long start = now - 24L * 60L * 60L * 1000L;
        UsageStatsManager usm = (UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
        List<UsageStats> stats = usm == null ? Collections.emptyList() :
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now);
        if (stats == null || stats.isEmpty()) {
            addFindingTo(appUsage, "Пока нет статистики", "Android ещё не предоставил данные об активности приложений. Попробуй проверить позже.", muted);
            return;
        }

        PackageManager pm = getPackageManager();
        Map<String, Long> totals = new HashMap<>();
        for (UsageStats u : stats) {
            if (u.getTotalTimeInForeground() > 0) {
                String pkg = u.getPackageName();
                Long previous = totals.get(pkg);
                totals.put(pkg, (previous == null ? 0L : previous) + u.getTotalTimeInForeground());
            }
        }
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(totals.entrySet());
        Collections.sort(sorted, (a,b) -> Long.compare(b.getValue(), a.getValue()));

        int shown = 0;
        for (Map.Entry<String, Long> entry : sorted) {
            if (shown >= 8) break;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(entry.getKey(), 0);
                String label = pm.getApplicationLabel(ai).toString();
                long mins = entry.getValue() / 60000L;
                String duration = mins >= 60 ? (mins / 60) + " ч " + (mins % 60) + " мин" : mins + " мин";
                addFindingTo(appUsage, label, "Активность на экране: " + duration + " за последние 24 часа.", accent);
                shown++;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        if (shown == 0) addFindingTo(appUsage, "Нет данных об активности", "За последние 24 часа не найдено приложений с учтённым экранным временем.", muted);
        addFindingTo(appUsage, "Важно об измерениях",
            "Это время использования на экране, а не расход батареи или длительность фоновой работы. Android не предоставляет обычным приложениям точные данные о расходе батареи каждым приложением.",
            muted);
    }

    private void addFindingTo(LinearLayout parent, String title, String message, int color) {
        LinearLayout c = card();
        c.setPadding(dp(15), dp(13), dp(15), dp(13));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.bottomMargin = dp(8);
        parent.addView(c, cp);
        c.addView(text(title, 13, color, true));
        TextView body = text(message, 12, 0xffd1d8e0, false);
        LinearLayout.LayoutParams bp = params(-1, -2); bp.topMargin = dp(5);
        c.addView(body, bp);
    }

    private boolean hasNetwork() {
        try {
            ConnectivityManager cm = (ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
            Network n = cm == null ? null : cm.getActiveNetwork();
            NetworkCapabilities c = n == null ? null : cm.getNetworkCapabilities(n);
            return c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) { return false; }
    }

    private void addFinding(String title, String message, int color) {
        LinearLayout c = card();
        c.setPadding(dp(15), dp(13), dp(15), dp(13));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.bottomMargin = dp(8);
        findings.addView(c, cp);
        c.addView(text(title, 11, color, true));
        TextView body = text(message, 13, 0xffd1d8e0, false);
        LinearLayout.LayoutParams bp = params(-1, -2); bp.topMargin = dp(6);
        c.addView(body, bp);
    }

    private void addSection(String title) {
        TextView t = text(title, 11, accent, true);
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(24); p.bottomMargin = dp(10);
        root.addView(t, p);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(panel));
        return c;
    }

    private void addAction(String title, String description, String action) {
        LinearLayout c = card();
        c.setPadding(dp(15), dp(13), dp(15), dp(13));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.bottomMargin = dp(8);
        root.addView(c, cp);
        c.addView(text(title + "   ›", 15, Color.WHITE, true));
        TextView d = text(description, 12, muted, false);
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(5);
        c.addView(d, p);
        c.setOnClickListener(v -> {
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

    private String formatBytes(long bytes) {
        return String.format(Locale.getDefault(), "%.1f ГБ", bytes / (1024d * 1024d * 1024d));
    }

    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
}