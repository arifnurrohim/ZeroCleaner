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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final String MARK_UID = "__ZC_UID__";
    private static final String MARK_DONE = "__ZC_DU_DONE__";
    private static final String MARK_DISKSTATS = "__ZC_DISKSTATS__";
    private static final Pattern CACHE_LINE = Pattern.compile("^(\\d+)\\s+(.+)$");

    public static final String SCAN_COMMAND =
            "echo " + MARK_UID + "$(id -u); "
                    + "find /data/user/0 /data/user_de/0 /storage/emulated/0/Android/data "
                    + "-maxdepth 2 -type d \\( -name cache -o -name code_cache \\) "
                    + "-exec du -sk {} + 2>/dev/null; "
                    + "echo " + MARK_DONE + "; "
                    + "echo " + MARK_DISKSTATS + "; "
                    + "dumpsys diskstats";

    private CacheScanner() {
    }

    public static ScanResult scan(Context context, String shellOutput, boolean includeSystem)
            throws Exception {
        Map<String, Long> cacheByPackage = parseCacheSizes(shellOutput);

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

    private static Map<String, Long> parseCacheSizes(String shellOutput) {
        if (shellOutput == null) {
            return new HashMap<>();
        }

        int doneIndex = shellOutput.indexOf(MARK_DONE);
        int diskIndex = shellOutput.indexOf(MARK_DISKSTATS);
        String dirsText = doneIndex >= 0 ? shellOutput.substring(0, doneIndex) : "";
        Map<String, Long> actual = parseCacheDirs(dirsText);

        boolean scanCompleted = doneIndex >= 0;
        boolean isRoot = parseShellUid(shellOutput) == 0;
        if (scanCompleted && isRoot) {
            return actual;
        }

        String diskText = diskIndex >= 0
                ? shellOutput.substring(diskIndex + MARK_DISKSTATS.length())
                : shellOutput;
        Map<String, Long> fallback = parseDiskStats(diskText);
        if (!fallback.isEmpty()) {
            return fallback;
        }
        return actual;
    }

    private static int parseShellUid(String shellOutput) {
        for (String line : shellOutput.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith(MARK_UID)) {
                continue;
            }
            try {
                return Integer.parseInt(trimmed.substring(MARK_UID.length()).trim());
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }

    private static Map<String, Long> parseCacheDirs(String text) {
        Map<String, Long> result = new HashMap<>();
        for (String rawLine : text.split("\n")) {
            Matcher matcher = CACHE_LINE.matcher(rawLine.trim());
            if (!matcher.matches()) {
                continue;
            }
            long kilobytes;
            try {
                kilobytes = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException ignored) {
                continue;
            }
            if (kilobytes <= 4L) {
                continue;
            }

            String path = matcher.group(2).trim();
            if (path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            int leafSlash = path.lastIndexOf('/');
            if (leafSlash <= 0) {
                continue;
            }
            String leaf = path.substring(leafSlash + 1);
            if (!"cache".equals(leaf) && !"code_cache".equals(leaf)) {
                continue;
            }

            String parent = path.substring(0, leafSlash);
            int packageSlash = parent.lastIndexOf('/');
            if (packageSlash < 0) {
                continue;
            }
            String packageName = parent.substring(packageSlash + 1);
            if (packageName.isEmpty()) {
                continue;
            }

            long bytes = kilobytes * 1024L;
            Long existing = result.get(packageName);
            result.put(packageName, existing == null ? bytes : existing + bytes);
        }
        return result;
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
