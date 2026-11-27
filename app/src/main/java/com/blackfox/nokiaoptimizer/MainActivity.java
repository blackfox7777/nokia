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
import android.net.Uri;
import android.content.pm.ResolveInfo;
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
    private LinearLayout permissionPanel;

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

        addSection("ЦЕНТР РАЗРЕШЕНИЙ");
        permissionPanel = new LinearLayout(this);
        permissionPanel.setOrientation(LinearLayout.VERTICAL);
        root.addView(permissionPanel, params(-1, -2));
        renderPermissions();

        TextView refresh = button("↻   Запустить анализ заново");
        LinearLayout.LayoutParams rp = params(-1, dp(52)); rp.topMargin = dp(18);
        root.addView(refresh, rp);
        refresh.setOnClickListener(v -> { runAnalysis(); renderAppUsage(); });
        renderAppUsage();

        addSection("ИНСТРУМЕНТЫ");
        addAction("Экономия батареи", "Включить системный режим энергосбережения", Settings.ACTION_BATTERY_SAVER_SETTINGS);
        addAction("Расход батареи по приложениям", "Открыть системную статистику Android — фактический расход заряда", "android.settings.POWER_USAGE_SUMMARY");
        addAction("Управление приложениями", "Разрешения, уведомления, память и удаление приложений", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
        addAction("Хранилище", "Найти и удалить ненужные файлы", Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
        addAction("Экран", "Уменьшить яркость и время отключения экрана", Settings.ACTION_DISPLAY_SETTINGS);
        addAction("Сеть", "Настройки Wi-Fi и мобильного подключения", Settings.ACTION_WIRELESS_SETTINGS);

        TextView disclaimer = text("Важно: Android без Root не разрешает стороннему приложению принудительно очищать память, удалять кэш других приложений или отключать системные процессы. Поэтому Optimizer анализирует доступные показатели и предлагает безопасные действия, а не имитирует «ускорение» телефона.", 12, 0xff7f8b99, false);
        LinearLayout.LayoutParams dp = params(-1, -2); dp.topMargin = dp(18);
        root.addView(disclaimer, dp);
        TextView footer = text("Nokia Optimizer 1.4 • локальный анализ, данные не отправляются", 10, 0xff657383, false);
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

    private void renderPermissions() {
        if (permissionPanel == null) return;
        permissionPanel.removeAllViews();
        boolean usage = hasUsageAccess();
        addFindingTo(permissionPanel, usage ? "✓ Статистика использования — разрешено" : "⚠ Статистика использования — не разрешено",
            usage ? "Доступ включён. Можно показывать активность приложений за 24 часа." :
            "Это единственный специальный доступ, который нужен Optimizer для сортировки приложений по времени использования. Нажми кнопку и включи Nokia Optimizer в списке.",
            usage ? accent : 0xffffb45c);
        TextView usageButton = button(usage ? "Изменить доступ к статистике" : "Выдать нужное разрешение");
        LinearLayout.LayoutParams up = params(-1, dp(48)); up.bottomMargin = dp(8);
        permissionPanel.addView(usageButton, up);
        usageButton.setOnClickListener(v -> openSettings(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));

        addFindingTo(permissionPanel, "✓ Основные системные разрешения",
            "Доступ к сети предоставляется Android автоматически. Камера, микрофон, контакты, SMS и геолокация приложению не нужны — мы их не запрашиваем.",
            accent);
        TextView appSettings = button("Открыть разрешения Nokia Optimizer");
        LinearLayout.LayoutParams ap = params(-1, dp(48)); ap.bottomMargin = dp(8);
        permissionPanel.addView(appSettings, ap);
        appSettings.setOnClickListener(v -> openSettings(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:" + getPackageName()))));
        addFindingTo(permissionPanel, "Защита батареи",
            "Optimizer не требует отключать оптимизацию батареи для себя. Не выдавай приложению лишние разрешения и не включай режим «Без ограничений» без необходимости.",
            muted);
    }

    private void openSettings(Intent intent) {
        try { startActivity(intent); }
        catch (Exception e) { Toast.makeText(this, "Этот раздел настроек недоступен на устройстве", Toast.LENGTH_SHORT).show(); }
    }

    private void renderAppUsage() {
        if (appUsage == null) return;
        appUsage.removeAllViews();
        PackageManager pm = getPackageManager();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> launchables = pm.queryIntentActivities(launcherIntent, 0);
        Map<String, String> labels = new HashMap<>();
        for (ResolveInfo ri : launchables) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            String label = ri.loadLabel(pm).toString();
            labels.put(pkg, label);
        }

        if (!hasUsageAccess()) {
            addFindingTo(appUsage, "Список установленных приложений",
                "Ниже показаны приложения, которые можно запустить. Для сортировки по времени использования включи доступ в центре разрешений.",
                muted);
            List<Map.Entry<String, String>> installed = new ArrayList<>(labels.entrySet());
            Collections.sort(installed, (a,b) -> a.getValue().compareToIgnoreCase(b.getValue()));
            for (Map.Entry<String, String> e : installed) {
                addFindingTo(appUsage, e.getValue(), "Установлено • " + e.getKey(), muted);
            }
            if (installed.isEmpty()) addFindingTo(appUsage, "Приложения не найдены", "Android не вернул список запускаемых приложений.", muted);
            return;
        }

        long now = System.currentTimeMillis();
        long start = now - 24L * 60L * 60L * 1000L;
        UsageStatsManager usm = (UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
        List<UsageStats> stats = usm == null ? Collections.emptyList() :
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now);
        Map<String, Long> totals = new HashMap<>();
        if (stats != null) for (UsageStats u : stats) {
            if (u.getTotalTimeInForeground() > 0) {
                String pkg = u.getPackageName();
                Long previous = totals.get(pkg);
                totals.put(pkg, (previous == null ? 0L : previous) + u.getTotalTimeInForeground());
            }
        }
        List<Map.Entry<String, Long>> sorted = new ArrayList<>();
        for (Map.Entry<String, Long> e : totals.entrySet()) if (labels.containsKey(e.getKey())) sorted.add(e);
        Collections.sort(sorted, (a,b) -> Long.compare(b.getValue(), a.getValue()));

        addFindingTo(appUsage, "Топ приложений за 24 часа",
            "Сортировка по времени на экране. Это не измерение расхода батареи или оперативной памяти.",
            accent);
        int shown = 0;
        for (Map.Entry<String, Long> entry : sorted) {
            if (shown >= 12) break;
            long mins = entry.getValue() / 60000L;
            String duration = mins >= 60 ? (mins / 60) + " ч " + (mins % 60) + " мин" : mins + " мин";
            addFindingTo(appUsage, labels.get(entry.getKey()), "Активность на экране: " + duration + " • " + entry.getKey(), accent);
            shown++;
        }
        if (shown == 0) addFindingTo(appUsage, "Нет данных об активности",
            "За последние 24 часа Android не вернул учтённое экранное время. Список установленных приложений доступен в системных настройках.", muted);
        addFindingTo(appUsage, "Фактический расход батареи",
            "Его показывает сама система Android. Открой раздел «Расход батареи по приложениям» ниже. Стороннее приложение не может достоверно получить эту системную статистику через обычные API.",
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