package app.arifnurrohim.cleaner;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {

    public static final int THEME_LAVENDER = 0;
    public static final int THEME_TEAL = 1;
    public static final int THEME_PINK = 2;

    private static final String NAME = "zero_cleaner_settings";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static void applyTheme(Activity activity) {
        activity.setTheme(themeRes(activity));
    }

    public static int themeRes(Context context) {
        switch (theme(context)) {
            case THEME_TEAL:
                return R.style.Theme_ZeroCleaner_Teal;
            case THEME_PINK:
                return R.style.Theme_ZeroCleaner_Pink;
            default:
                return R.style.Theme_ZeroCleaner;
        }
    }

    public static int theme(Context context) {
        return prefs(context).getInt("theme", THEME_LAVENDER);
    }

    public static void setTheme(Context context, int theme) {
        prefs(context).edit().putInt("theme", theme).apply();
    }

    public static boolean isAutoMode(Context context) {
        return prefs(context).getBoolean("auto_mode", true);
    }

    public static void setAutoMode(Context context, boolean value) {
        prefs(context).edit().putBoolean("auto_mode", value).apply();
    }

    public static boolean isTurbo(Context context) {
        return prefs(context).getBoolean("turbo", true);
    }

    public static void setTurbo(Context context, boolean value) {
        prefs(context).edit().putBoolean("turbo", value).apply();
    }

    public static boolean isCheckOnOpen(Context context) {
        return prefs(context).getBoolean("check_on_open", true);
    }

    public static void setCheckOnOpen(Context context, boolean value) {
        prefs(context).edit().putBoolean("check_on_open", value).apply();
    }

    public static boolean ignoreTiny(Context context) {
        return prefs(context).getBoolean("ignore_tiny", false);
    }

    public static void setIgnoreTiny(Context context, boolean value) {
        prefs(context).edit().putBoolean("ignore_tiny", value).apply();
    }

    public static long lastScan(Context context) {
        return prefs(context).getLong("last_scan", 0L);
    }

    public static void setLastScan(Context context, long value) {
        prefs(context).edit().putLong("last_scan", value).apply();
    }

    public static void addCacheSample(Context context, long bytes) {
        long[] samples = cacheSamples(context);
        StringBuilder builder = new StringBuilder();
        int start = Math.max(0, samples.length - 6);
        for (int i = start; i < samples.length; i++) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(samples[i]);
        }
        if (builder.length() > 0) {
            builder.append(',');
        }
        builder.append(Math.max(0L, bytes));
        prefs(context).edit().putString("cache_samples_v2", builder.toString()).apply();
    }

    public static long[] cacheSamples(Context context) {
        String raw = prefs(context).getString("cache_samples_v2", "");
        if (raw == null || raw.isEmpty()) {
            return new long[0];
        }
        String[] parts = raw.split(",");
        long[] samples = new long[parts.length];
        int count = 0;
        for (String part : parts) {
            try {
                samples[count++] = Long.parseLong(part.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        long[] trimmed = new long[count];
        System.arraycopy(samples, 0, trimmed, 0, count);
        return trimmed;
    }

    public static void reset(Context context) {
        prefs(context).edit().clear().apply();
    }
}
