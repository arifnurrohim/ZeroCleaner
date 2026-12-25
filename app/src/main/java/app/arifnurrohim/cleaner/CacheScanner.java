package app.arifnurrohim.cleaner;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.StatFs;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CacheScanner {

    public static final class ScanResult {
        public final List<AppEntry> apps;
        public final Map<String, Long> cacheByPackage;
        public final long totalCacheBytes;
        public final long freeBytes;

        ScanResult(List<AppEntry> apps, Map<String, Long> cacheByPackage,
                   long totalCacheBytes, long freeBytes) {
            this.apps = apps;
            this.cacheByPackage = cacheByPackage;
            this.totalCacheBytes = totalCacheBytes;
            this.freeBytes = freeBytes;
        }
    }

    private CacheScanner() {
    }

    public static ScanResult scan(Context context, String diskStats, boolean includeSystem)
            throws Exception {
        Map<String, Long> cacheByPackage = parseDiskStats(diskStats);

        PackageManager packageManager = context.getPackageManager();
        List<ApplicationInfo> installedApps = packageManager.getInstalledApplications(
                PackageManager.GET_META_DATA);

        List<AppEntry> entries = new ArrayList<>();
        for (ApplicationInfo info : installedApps) {
            boolean systemApp = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (systemApp && !includeSystem) {
                continue;
            }

            Long cached = cacheByPackage.get(info.packageName);
            long cacheBytes = cached == null ? 0L : cached;
            if (cacheBytes <= 0L) {
                continue;
            }

            String label;
            try {
                label = packageManager.getApplicationLabel(info).toString();
            } catch (Throwable t) {
                label = info.packageName;
            }
            entries.add(new AppEntry(info.packageName, label, cacheBytes, systemApp));
        }

        Collections.sort(entries, (left, right) ->
                Long.compare(right.cacheBytes, left.cacheBytes));

        long totalCacheBytes = 0L;
        for (Long value : cacheByPackage.values()) {
            totalCacheBytes += value;
        }

        return new ScanResult(entries, cacheByPackage, totalCacheBytes, freeBytes());
    }

    public static Map<String, Long> parseDiskStats(String diskStats) {
        Map<String, Long> result = new HashMap<>();
        if (diskStats == null) {
            return result;
        }

        String namesLine = findLine(diskStats, "Package Names:");
        String sizesLine = findLine(diskStats, "Cache Sizes:");
        if (namesLine == null || sizesLine == null) {
            return result;
        }

        try {
            JSONArray names = new JSONArray(extractArray(namesLine));
            JSONArray sizes = new JSONArray(extractArray(sizesLine));
            int count = Math.min(names.length(), sizes.length());
            for (int index = 0; index < count; index++) {
                String packageName = names.optString(index, "");
                long size = sizes.optLong(index, 0L);
                if (!packageName.isEmpty()) {
                    result.put(packageName, size);
                }
            }
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static String findLine(String text, String prefix) {
        for (String line : text.split("\n")) {
            if (line.trim().startsWith(prefix)) {
                return line;
            }
        }
        return null;
    }

    private static String extractArray(String line) {
        int start = line.indexOf('[');
        int end = line.lastIndexOf(']');
        if (start < 0 || end <= start) {
            return "[]";
        }
        return line.substring(start, end + 1);
    }

    private static long freeBytes() {
        try {
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            return statFs.getAvailableBytes();
        } catch (Throwable t) {
            return 0L;
        }
    }
}
