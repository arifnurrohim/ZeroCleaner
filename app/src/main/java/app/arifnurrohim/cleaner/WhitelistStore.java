package app.arifnurrohim.cleaner;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public final class WhitelistStore {

    private static final String NAME = "zero_cleaner_whitelist";
    private static final String KEY = "packages";

    private WhitelistStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static Set<String> packages(Context context) {
        return new HashSet<>(prefs(context).getStringSet(KEY, new HashSet<>()));
    }

    public static boolean contains(Context context, String pkg) {
        return prefs(context).getStringSet(KEY, new HashSet<>()).contains(pkg);
    }

    public static boolean toggle(Context context, String pkg) {
        Set<String> current = packages(context);
        boolean added = current.add(pkg);
        if (!added) {
            current.remove(pkg);
        }
        prefs(context).edit().putStringSet(KEY, current).apply();
        return added;
    }
}
