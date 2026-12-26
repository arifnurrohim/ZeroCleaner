package app.arifnurrohim.cleaner;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends BaseActivity
        implements ShizukuManager.Listener, AppAdapter.Callback, WhitelistAdapter.Callback {

    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    private static final String PORTER_PACKAGE = "eu.darken.porter";

    public static final String EXTRA_TAB = "tab";
    public static final String TAB_NAME_HOME = "home";
    public static final String TAB_NAME_APPS = "apps";
    public static final String TAB_NAME_WHITELIST = "whitelist";
    public static final String TAB_NAME_HISTORY = "history";
    public static final String TAB_NAME_MORE = "more";

    private static final int TAB_HOME = 0;
    private static final int TAB_APPS = 1;
    private static final int TAB_WHITELIST = 2;
    private static final int TAB_HISTORY = 3;
    private static final int TAB_MORE = 4;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<AppEntry> allEntries = new ArrayList<>();
    private final List<AppEntry> visibleEntries = new ArrayList<>();

    private ShizukuManager shizuku;
    private AppAdapter adapter;

    private View topStatus;
    private View topStatusDot;
    private TextView topStatusText;
    private TextView topTitle;
    private ImageView topIcon;

    private View homeView;
    private View appsView;
    private View whitelistView;
    private View historyView;
    private View moreView;
    private View analyzeFab;

    private View homeBanner;
    private View bannerDot;
    private TextView bannerText;
    private TextView bannerButton;

    private GaugeView gauge;
    private TextView totalValue;
    private TextView usedValue;
    private TextView cacheValue;
    private CacheChartView cacheChart;

    private EditText search;
    private TextView appsSummary;
    private CheckBox systemCheck;
    private ListView appsList;
    private TextView appsEmpty;
    private ProgressBar appsProgress;
    private TextView appsSelectAll;
    private ImageView fabIcon;
    private TextView fabLabel;
    private long visibleCacheTotal;

    private WhitelistAdapter whitelistAdapter;
    private TextView whitelistEmpty;
    private TextView whitelistSummary;

    private HistoryAdapter historyAdapter;
    private TextView historyEmpty;
    private TextView historySummary;

    private final int[] navIcons = new int[5];
    private final int[] navLabels = new int[5];
    private final int[] navContainers = new int[5];

    private int currentTab = TAB_HOME;
    private boolean busy;
    private boolean permissionRequested;
    private boolean lastHasPermission;
    private boolean includeSystem = true;
    private boolean scanCompleted;
    private long lastAutoScanAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        navContainers[0] = R.id.nav_home;
        navContainers[1] = R.id.nav_apps;
        navContainers[2] = R.id.nav_whitelist;
        navContainers[3] = R.id.nav_history;
        navContainers[4] = R.id.nav_more;
        navIcons[0] = R.id.nav_home_icon;
        navIcons[1] = R.id.nav_apps_icon;
        navIcons[2] = R.id.nav_whitelist_icon;
        navIcons[3] = R.id.nav_history_icon;
        navIcons[4] = R.id.nav_more_icon;
        navLabels[0] = R.id.nav_home_label;
        navLabels[1] = R.id.nav_apps_label;
        navLabels[2] = R.id.nav_whitelist_label;
        navLabels[3] = R.id.nav_history_label;
        navLabels[4] = R.id.nav_more_label;

        bindViews();
        setupNav();
        setupHome();
        setupApps();
        setupWhitelist();
        setupHistory();
        setupMore();

        shizuku = new ShizukuManager(this);
        shizuku.start();

        updateStatus();
        updateStats(0L, 0L, 0L);
        cacheChart.setValues(Prefs.cacheSamples(this));
        selectTab(TAB_HOME);
        handleTabIntent(getIntent());

        main.postDelayed(this::maybeRequestPermission, 400);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleTabIntent(intent);
    }

    private void handleTabIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String tab = intent.getStringExtra(EXTRA_TAB);
        if (TAB_NAME_APPS.equals(tab)) {
            selectTab(TAB_APPS);
        } else if (TAB_NAME_WHITELIST.equals(tab)) {
            selectTab(TAB_WHITELIST);
        } else if (TAB_NAME_HISTORY.equals(tab)) {
            selectTab(TAB_HISTORY);
        } else if (TAB_NAME_MORE.equals(tab)) {
            selectTab(TAB_MORE);
        } else if (TAB_NAME_HOME.equals(tab)) {
            selectTab(TAB_HOME);
        }
    }

    private void bindViews() {
        topStatus = findViewById(R.id.top_status);
        topStatusDot = findViewById(R.id.top_status_dot);
        topStatusText = findViewById(R.id.top_status_text);
        topTitle = findViewById(R.id.top_title);
        topIcon = findViewById(R.id.top_icon);

        homeView = findViewById(R.id.home_view);
        appsView = findViewById(R.id.apps_view);
        whitelistView = findViewById(R.id.whitelist_view);
        historyView = findViewById(R.id.history_view);
        moreView = findViewById(R.id.more_view);
        analyzeFab = findViewById(R.id.analyze_fab);

        homeBanner = findViewById(R.id.home_banner);
        bannerDot = findViewById(R.id.banner_dot);
        bannerText = findViewById(R.id.banner_text);
        bannerButton = findViewById(R.id.banner_button);

        gauge = findViewById(R.id.gauge);
        totalValue = findViewById(R.id.total_value);
        usedValue = findViewById(R.id.used_value);
        cacheValue = findViewById(R.id.cache_value);
        cacheChart = findViewById(R.id.cache_chart);

        search = findViewById(R.id.app_search);
        appsSummary = findViewById(R.id.apps_summary);
        systemCheck = findViewById(R.id.apps_system_check);
        appsList = findViewById(R.id.apps_list);
        appsEmpty = findViewById(R.id.apps_empty);
        appsProgress = findViewById(R.id.apps_progress);
        appsSelectAll = findViewById(R.id.apps_select_all);
        fabIcon = findViewById(R.id.fab_icon);
        fabLabel = findViewById(R.id.fab_label);

        whitelistEmpty = findViewById(R.id.whitelist_empty);
        whitelistSummary = findViewById(R.id.whitelist_summary);

        historyEmpty = findViewById(R.id.history_empty);
        historySummary = findViewById(R.id.history_summary);
    }

    private void setupNav() {
        findViewById(R.id.nav_home).setOnClickListener(v -> selectTab(TAB_HOME));
        findViewById(R.id.nav_apps).setOnClickListener(v -> selectTab(TAB_APPS));
        findViewById(R.id.nav_whitelist).setOnClickListener(v -> selectTab(TAB_WHITELIST));
        findViewById(R.id.nav_history).setOnClickListener(v -> selectTab(TAB_HISTORY));
        findViewById(R.id.nav_more).setOnClickListener(v -> selectTab(TAB_MORE));
        analyzeFab.setOnClickListener(v -> onFabClicked());
    }

    private void setupHome() {
        bannerButton.setOnClickListener(v -> onStatusButton());
        topStatus.setOnClickListener(v -> onStatusButton());

    }

    private void setupApps() {
        adapter = new AppAdapter(this, this);
        appsList.setAdapter(adapter);

        systemCheck.setChecked(includeSystem);
        systemCheck.setOnCheckedChangeListener((buttonView, checked) -> {
            includeSystem = checked;
            applyFilter();
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        appsSelectAll.setOnClickListener(v -> {
            if (busy) {
                return;
            }
            adapter.toggleSelectAll(visibleEntries);
            updateSelectionUi();
        });
    }

    private void setupWhitelist() {
        ListView list = findViewById(R.id.whitelist_list);
        whitelistAdapter = new WhitelistAdapter(this, this);
        list.setAdapter(whitelistAdapter);
    }

    private void reloadWhitelist() {
        if (whitelistAdapter == null) {
            return;
        }
        whitelistAdapter.reload();
        int count = whitelistAdapter.count();
        whitelistEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        whitelistSummary.setText(count == 0
                ? getString(R.string.whitelist_sub)
                : getString(R.string.whitelist_count, count));
    }

    @Override
    public void onWhitelistChanged() {
        reloadWhitelist();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setupHistory() {
        ListView list = findViewById(R.id.history_list);
        historyAdapter = new HistoryAdapter(this);
        list.setAdapter(historyAdapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            HistoryStore.Entry entry = historyAdapter.getItem(position);
            Intent intent = new Intent(this, HistoryDetailActivity.class);
            intent.putExtra(HistoryDetailActivity.EXTRA_TIMESTAMP, entry.timestamp);
            startActivity(intent);
        });
    }

    private void reloadHistory() {
        if (historyAdapter == null) {
            return;
        }
        List<HistoryStore.Entry> entries = HistoryStore.all(this);
        historyAdapter.setEntries(entries);
        int count = historyAdapter.count();
        historyEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        historySummary.setText(count == 0
                ? getString(R.string.history_sub)
                : getResources().getQuantityString(R.plurals.history_sessions, count, count));
    }

    private void setupMore() {
        MoreRowView settings = findViewById(R.id.more_settings);
        settings.setContent(R.drawable.ic_settings, R.string.settings, R.string.settings_sub);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        MoreRowView about = findViewById(R.id.more_about);
        about.setContent(R.drawable.ic_info, R.string.about, R.string.about_sub);
        about.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));

        TextView version = findViewById(R.id.more_version);
        version.setText(getString(R.string.version_footer, versionName()));
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "1.0.0";
        }
    }

    private void selectTab(int tab) {
        currentTab = tab;
        homeView.setVisibility(tab == TAB_HOME ? View.VISIBLE : View.GONE);
        appsView.setVisibility(tab == TAB_APPS ? View.VISIBLE : View.GONE);
        whitelistView.setVisibility(tab == TAB_WHITELIST ? View.VISIBLE : View.GONE);
        historyView.setVisibility(tab == TAB_HISTORY ? View.VISIBLE : View.GONE);
        moreView.setVisibility(tab == TAB_MORE ? View.VISIBLE : View.GONE);
        if (tab == TAB_HOME) {
            fabIcon.setImageResource(R.drawable.ic_refresh);
            fabLabel.setText(R.string.analyze);
        } else {
            fabIcon.setImageResource(R.drawable.ic_clean);
            fabLabel.setText(R.string.clean);
        }

        if (tab == TAB_WHITELIST) {
            reloadWhitelist();
        } else if (tab == TAB_HISTORY) {
            reloadHistory();
        }

        int title;
        int icon;
        if (tab == TAB_APPS) {
            title = R.string.nav_apps;
            icon = R.drawable.ic_apps;
        } else if (tab == TAB_WHITELIST) {
            title = R.string.whitelist;
            icon = R.drawable.ic_filter;
        } else if (tab == TAB_HISTORY) {
            title = R.string.history;
            icon = R.drawable.ic_history;
        } else if (tab == TAB_MORE) {
            title = R.string.nav_more;
            icon = R.drawable.ic_more;
        } else {
            title = R.string.nav_home;
            icon = R.drawable.ic_home;
        }
        topTitle.setText(title);
        topIcon.setImageResource(icon);

        ColorStateList accent = ColorStateList.valueOf(accentColor());
        ColorStateList dim = ColorStateList.valueOf(getColor(R.color.text_dim));
        for (int i = 0; i < 5; i++) {
            boolean selected = i == tab;
            ImageView iconView = findViewById(navIcons[i]);
            TextView labelView = findViewById(navLabels[i]);
            iconView.setImageTintList(selected ? accent : dim);
            iconView.setBackgroundResource(selected ? R.drawable.bg_nav_selected : 0);
            labelView.setTextColor(selected ? accentColor() : getColor(R.color.text_dim));
        }
        updateFabState();
        if (tab == TAB_APPS) {
            updateSelectionUi();
            maybeAutoScan(true);
        }
    }

    private void onFabClicked() {
        if (busy) {
            return;
        }
        if (currentTab == TAB_APPS) {
            cleanSelected();
        } else if (currentTab == TAB_HOME) {
            analyze();
        }
    }

    private int accentColor() {
        TypedValue value = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.colorAccent, value, true)) {
            return value.data;
        }
        return getColor(R.color.accent_lavender);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (shizuku != null) {
            shizuku.start();
            updateStatus();
            main.postDelayed(this::maybeRequestPermission, 300);
            if (currentTab == TAB_WHITELIST) {
                reloadWhitelist();
            } else if (currentTab == TAB_HISTORY) {
                reloadHistory();
            }
            maybeAutoScan(false);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (shizuku != null) {
            shizuku.stop();
        }
        main.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    @Override
    public void onShizukuStatusChanged() {
        updateStatus();
        boolean granted = shizuku != null && shizuku.hasPermission();
        if (granted && !lastHasPermission) {
            lastHasPermission = true;
            maybeAutoScan(false);
        } else if (!granted) {
            lastHasPermission = false;
        }
    }

    private void maybeAutoScan(boolean tabOpened) {
        if (busy || shizuku == null || !shizuku.hasPermission()) {
            return;
        }
        if (!Prefs.isCheckOnOpen(this)) {
            return;
        }
        if (!tabOpened && scanCompleted && currentTab != TAB_APPS) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAutoScanAt < 1500L) {
            return;
        }
        lastAutoScanAt = now;
        analyze();
    }

    private void maybeRequestPermission() {
        if (busy || shizuku == null) {
            return;
        }
        if (shizuku.isAvailable() && !shizuku.hasPermission() && !permissionRequested) {
            permissionRequested = true;
            shizuku.requestPermission();
        }
    }

    private void updateStatus() {
        boolean available = shizuku != null && shizuku.isAvailable();
        boolean granted = available && shizuku.hasPermission();

        if (!available) {
            topStatusDot.setBackgroundResource(R.drawable.dot_warn);
            topStatusText.setText(R.string.status_offline);
            bannerDot.setBackgroundResource(R.drawable.dot_warn);
            bannerText.setText(R.string.status_no_shizuku);
            bannerButton.setText(R.string.open_shizuku);
            homeBanner.setVisibility(View.VISIBLE);
        } else if (!granted) {
            topStatusDot.setBackgroundResource(R.drawable.dot_off);
            topStatusText.setText(R.string.status_grant);
            bannerDot.setBackgroundResource(R.drawable.dot_off);
            bannerText.setText(R.string.status_permission);
            bannerButton.setText(R.string.grant_access);
            homeBanner.setVisibility(View.VISIBLE);
        } else {
            topStatusDot.setBackgroundResource(R.drawable.dot_on);
            topStatusText.setText(R.string.status_ready);
            homeBanner.setVisibility(View.GONE);
        }
    }

    private void onStatusButton() {
        if (shizuku == null) {
            return;
        }
        if (!shizuku.isAvailable()) {
            openShizuku();
        } else if (!shizuku.hasPermission()) {
            permissionRequested = true;
            shizuku.requestPermission();
        } else {
            analyze();
        }
    }

    private void openShizuku() {
        if (launchPackage(PORTER_PACKAGE)) {
            return;
        }
        if (launchPackage(SHIZUKU_PACKAGE)) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")));
        } catch (Throwable t) {
            toast(R.string.shizuku_missing);
        }
    }

    private boolean launchPackage(String packageName) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch != null) {
                startActivity(launch);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void analyze() {
        if (busy || shizuku == null) {
            return;
        }
        if (!shizuku.hasPermission()) {
            updateStatus();
            maybeRequestPermission();
            toast(R.string.need_permission);
            return;
        }

        setBusy(true);
        executor.execute(() -> {
            try {
                ShizukuManager.Result result = shizuku.exec(CacheScanner.SCAN_COMMAND);
                if (result.output == null || result.output.trim().isEmpty()) {
                    throw new IllegalStateException("No output from cache scan");
                }
                CacheScanner.ScanResult scan = CacheScanner.scan(this, result.output, true);
                main.post(() -> applyScan(scan));
            } catch (Throwable t) {
                main.post(() -> {
                    setBusy(false);
                    toast(getString(R.string.scan_failed, String.valueOf(t.getMessage())));
                });
            }
        });
    }

    private void applyScan(CacheScanner.ScanResult scan) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        allEntries.clear();
        allEntries.addAll(scan.apps);
        scanCompleted = true;

        long total = totalBytes();
        long free = scan.freeBytes;
        long used = Math.max(0L, total - free);

        gauge.setData(scan.totalCacheBytes, used, total);
        updateStats(total, used, scan.totalCacheBytes);

        Prefs.addCacheSample(this, scan.totalCacheBytes);
        cacheChart.setValues(Prefs.cacheSamples(this));

        Prefs.setLastScan(this, System.currentTimeMillis());

        applyFilter();
        setBusy(false);
    }

    private void updateStats(long total, long used, long cache) {
        totalValue.setText(total <= 0L ? getString(R.string.dash) : size(total));
        usedValue.setText(used <= 0L ? getString(R.string.dash) : size(used));
        cacheValue.setText(cache <= 0L ? getString(R.string.dash) : size(cache));
    }

    private void applyFilter() {
        String query = search.getText().toString().trim().toLowerCase();
        visibleEntries.clear();
        long total = 0L;
        for (AppEntry entry : allEntries) {
            if (entry.systemApp && !includeSystem) {
                continue;
            }
            if (!query.isEmpty()
                    && !entry.label.toLowerCase().contains(query)
                    && !entry.packageName.toLowerCase().contains(query)) {
                continue;
            }
            visibleEntries.add(entry);
            total += entry.cacheBytes;
        }
        adapter.retainSelection(visibleEntries);
        adapter.setItems(visibleEntries);
        visibleCacheTotal = total;
        appsEmpty.setVisibility(visibleEntries.isEmpty() ? View.VISIBLE : View.GONE);
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        updateAppsHeader();
        updateSelectAllLabel();
        updateFabState();
    }

    private void updateAppsHeader() {
        int selected = adapter == null ? 0 : adapter.selectedCount();
        String count = getResources().getQuantityString(
                R.plurals.app_count, visibleEntries.size(), visibleEntries.size());
        String summary = count + " · " + size(visibleCacheTotal);
        if (selected > 0) {
            summary = summary + " · " + getString(R.string.selected_apps, selected);
        }
        appsSummary.setText(summary);
    }

    private void updateSelectAllLabel() {
        if (appsSelectAll == null) {
            return;
        }
        boolean allSelected = adapter != null && adapter.areAllSelected(visibleEntries);
        appsSelectAll.setText(allSelected ? R.string.deselect_all : R.string.select_all);
        appsSelectAll.setEnabled(!busy && !visibleEntries.isEmpty());
        appsSelectAll.setAlpha(busy || visibleEntries.isEmpty() ? 0.5f : 1f);
    }

    private void updateFabState() {
        if (analyzeFab == null) {
            return;
        }
        boolean visible;
        if (currentTab == TAB_HOME) {
            visible = true;
        } else if (currentTab == TAB_APPS) {
            visible = adapter != null && adapter.selectedCount() > 0;
        } else {
            visible = false;
        }
        analyzeFab.setVisibility(visible ? View.VISIBLE : View.GONE);
        analyzeFab.setAlpha(1f);
        analyzeFab.setEnabled(!busy);
    }

    private void setBusy(boolean value) {
        busy = value;
        appsProgress.setVisibility(value && currentTab == TAB_APPS ? View.VISIBLE : View.GONE);
        systemCheck.setEnabled(!value);
        topStatus.setEnabled(!value);
        search.setEnabled(!value);
        updateSelectionUi();
    }

    @Override
    public void onWhitelistToggled(AppEntry entry, boolean nowWhitelisted) {
        boolean added = WhitelistStore.toggle(this, entry.packageName);
        adapter.notifyDataSetChanged();
        toast(added ? getString(R.string.whitelisted) + ": " + entry.label
                : entry.label + " " + getString(R.string.clear).toLowerCase());
    }

    @Override
    public void onSelectionChanged() {
        updateSelectionUi();
    }

    private void cleanSelected() {
        if (busy || shizuku == null || adapter == null) {
            return;
        }
        if (!shizuku.hasPermission()) {
            updateStatus();
            maybeRequestPermission();
            toast(R.string.need_permission);
            return;
        }
        java.util.Set<String> selectedPackages = adapter.getSelectedPackages();
        if (selectedPackages.isEmpty()) {
            toast(R.string.select_apps_first);
            return;
        }
        final List<AppEntry> targets = new ArrayList<>();
        long bytes = 0L;
        for (AppEntry entry : allEntries) {
            if (!selectedPackages.contains(entry.packageName)) {
                continue;
            }
            if (WhitelistStore.contains(this, entry.packageName)) {
                continue;
            }
            targets.add(entry);
            bytes += entry.cacheBytes;
        }
        if (targets.isEmpty()) {
            toast(R.string.nothing_to_clean);
            return;
        }
        final long totalBytes = bytes;
        new AlertDialog.Builder(this)
                .setTitle(R.string.clean_selected_title)
                .setMessage(getString(R.string.clean_selected_message, targets.size())
                        + "\n" + size(totalBytes))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.clean, (dialog, which) -> cleanApps(targets))
                .show();
    }

    private void cleanApps(List<AppEntry> targets) {
        if (shizuku == null) {
            return;
        }
        setBusy(true);
        executor.execute(() -> {
            StringBuilder command = new StringBuilder();
            for (AppEntry entry : targets) {
                command.append("pm clear --cache-only ")
                        .append(shellQuote(entry.packageName))
                        .append("; ");
            }
            if (Prefs.isTurbo(this)) {
                command.append("pm trim-caches 999G; ");
            }
            shizuku.exec(command.toString());
            List<HistoryStore.CleanedApp> cleaned = new ArrayList<>();
            for (AppEntry entry : targets) {
                cleaned.add(new HistoryStore.CleanedApp(entry.packageName, entry.cacheBytes));
            }
            main.post(() -> {
                HistoryStore.add(this, cleaned);
                if (adapter != null) {
                    adapter.clearSelection();
                }
                setBusy(false);
                toast(getString(R.string.cleaned_all, targets.size()));
                analyze();
            });
        });
    }

    private static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private static String firstLine(String value) {
        if (TextUtils.isEmpty(value)) {
            return "";
        }
        int newline = value.indexOf('\n');
        return newline < 0 ? value : value.substring(0, newline);
    }

    private long totalBytes() {
        try {
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            return statFs.getTotalBytes();
        } catch (Throwable t) {
            return 0L;
        }
    }
}
