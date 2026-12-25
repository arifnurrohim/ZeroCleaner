package app.arifnurrohim.cleaner;

import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import rikka.shizuku.Shizuku;

public final class ShizukuManager {

    public interface Listener {
        void onShizukuStatusChanged();
    }

    public static final class Result {
        public final int code;
        public final String output;

        Result(int code, String output) {
            this.code = code;
            this.output = output;
        }

        public boolean isSuccess() {
            return code == 0;
        }
    }

    private static final String TAG = "ShizukuManager";
    public static final int REQUEST_CODE = 4242;
    private static Method newProcessMethod;

    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean started;

    private final Shizuku.OnBinderReceivedListener binderReceivedListener =
            () -> notifyChanged();

    private final Shizuku.OnBinderDeadListener binderDeadListener =
            () -> notifyChanged();

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (requestCode == REQUEST_CODE) {
                    notifyChanged();
                }
            };

    public ShizukuManager(Listener listener) {
        this.listener = listener;
    }

    public void start() {
        if (started) {
            return;
        }
        started = true;
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
            Shizuku.addBinderDeadListener(binderDeadListener);
            Shizuku.addRequestPermissionResultListener(permissionListener);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to register Shizuku listeners", t);
        }
        notifyChanged();
    }

    public void stop() {
        if (!started) {
            return;
        }
        started = false;
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener);
            Shizuku.removeBinderDeadListener(binderDeadListener);
            Shizuku.removeRequestPermissionResultListener(permissionListener);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to remove Shizuku listeners", t);
        }
    }

    public boolean isAvailable() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean hasPermission() {
        try {
            return isAvailable()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public void requestPermission() {
        try {
            if (isAvailable() && !hasPermission()) {
                Shizuku.requestPermission(REQUEST_CODE);
            }
        } catch (Throwable t) {
            Log.w(TAG, "Unable to request Shizuku permission", t);
        }
    }

    public int getUid() {
        try {
            return Shizuku.getUid();
        } catch (Throwable t) {
            return -1;
        }
    }

    public Result exec(String command) {
        if (!hasPermission()) {
            return new Result(-1, "Shizuku permission is not granted");
        }
        Process process = null;
        try {
            Method method = getNewProcessMethod();
            process = (Process) method.invoke(
                    null,
                    new Object[]{
                            new String[]{"sh", "-c", command + " 2>&1"},
                            null,
                            null
                    });

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }
            int code = process.waitFor();
            return new Result(code, output.toString());
        } catch (Throwable t) {
            Log.w(TAG, "Command failed: " + command, t);
            return new Result(-1, String.valueOf(t));
        } finally {
            if (process != null) {
                try {
                    process.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static synchronized Method getNewProcessMethod() throws NoSuchMethodException {
        if (newProcessMethod == null) {
            Method method = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            method.setAccessible(true);
            newProcessMethod = method;
        }
        return newProcessMethod;
    }

    private void notifyChanged() {
        main.post(() -> {
            if (listener != null) {
                listener.onShizukuStatusChanged();
            }
        });
    }
}
