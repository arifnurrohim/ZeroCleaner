package app.arifnurrohim.cleaner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HistoryStore {

    private static final String NAME = "zero_cleaner_history";
    private static final String KEY = "entries";
    private static final int MAX_ENTRIES = 100;

    private HistoryStore() {
    }

    public static final class CleanedApp {
        public final String packageName;
        public final long bytes;

        public CleanedApp(String packageName, long bytes) {
            this.packageName = packageName;
            this.bytes = Math.max(0L, bytes);
        }
    }

    public static final class Entry {
        public final long timestamp;
        public final long bytes;
        public final int apps;
        public final List<CleanedApp> details;

        Entry(long timestamp, long bytes, int apps, List<CleanedApp> details) {
            this.timestamp = timestamp;
            this.bytes = bytes;
            this.apps = apps;
            this.details = details;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static void add(Context context, List<CleanedApp> cleanedApps) {
        if (cleanedApps == null || cleanedApps.isEmpty()) {
            return;
        }
        List<CleanedApp> details = new ArrayList<>(cleanedApps);
        long total = 0L;
        for (CleanedApp app : details) {
            total += app.bytes;
        }
        List<Entry> entries = new ArrayList<>(all(context));
        entries.add(0, new Entry(System.currentTimeMillis(), total, details.size(), details));
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
        prefs(context).edit().putString(KEY, serialize(entries)).apply();
    }

    public static List<Entry> all(Context context) {
        return parse(prefs(context).getString(KEY, ""));
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY).apply();
    }

    private static String serialize(List<Entry> entries) {
        StringBuilder builder = new StringBuilder();
        for (Entry entry : entries) {
            builder.append(entry.timestamp).append(';')
                    .append(entry.bytes).append(';')
                    .append(entry.apps).append(';');
            for (int i = 0; i < entry.details.size(); i++) {
                if (i > 0) {
                    builder.append('|');
                }
                CleanedApp app = entry.details.get(i);
                builder.append(app.packageName).append('=').append(app.bytes);
            }
            builder.append('\n');
        }
        return builder.toString();
    }

    private static List<Entry> parse(String raw) {
        List<Entry> entries = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return entries;
        }
        for (String line : raw.split("\n")) {
            String[] parts = line.split(";", -1);
            if (parts.length < 3) {
                continue;
            }
            try {
                long timestamp = Long.parseLong(parts[0]);
                long bytes = Long.parseLong(parts[1]);
                int apps = Integer.parseInt(parts[2]);
                List<CleanedApp> details = new ArrayList<>();
                if (parts.length >= 4 && !parts[3].isEmpty()) {
                    for (String item : parts[3].split("\\|")) {
                        String[] pair = item.split("=", 2);
                        if (pair.length == 2 && !pair[0].isEmpty()) {
                            try {
                                details.add(new CleanedApp(pair[0], Long.parseLong(pair[1])));
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                }
                entries.add(new Entry(timestamp, bytes, apps, details));
            } catch (NumberFormatException ignored) {
            }
        }
        Collections.sort(entries, (a, b) -> Long.compare(b.timestamp, a.timestamp));
        return entries;
    }
}
