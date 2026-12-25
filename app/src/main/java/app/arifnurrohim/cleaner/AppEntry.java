package app.arifnurrohim.cleaner;

public final class AppEntry {

    public final String packageName;
    public final String label;
    public final long cacheBytes;
    public final boolean systemApp;

    public AppEntry(String packageName, String label, long cacheBytes, boolean systemApp) {
        this.packageName = packageName;
        this.label = label;
        this.cacheBytes = cacheBytes;
        this.systemApp = systemApp;
    }
}
