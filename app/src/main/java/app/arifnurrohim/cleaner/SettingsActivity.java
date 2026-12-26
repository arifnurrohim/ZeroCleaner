package app.arifnurrohim.cleaner;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;

public final class SettingsActivity extends BaseActivity
        implements ShizukuManager.Listener {

    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    private static final String PORTER_PACKAGE = "eu.darken.porter";

    private ShizukuManager shizuku;
    private View accessDot;
    private TextView accessStatus;
    private Button accessButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        bindTopBar(R.string.settings);

        accessDot = findViewById(R.id.settings_access_dot);
        accessStatus = findViewById(R.id.settings_access_status);
        accessButton = findViewById(R.id.settings_access_button);

        Switch auto = findViewById(R.id.settings_auto);
        auto.setChecked(Prefs.isAutoMode(this));
        auto.setOnCheckedChangeListener((buttonView, checked) -> Prefs.setAutoMode(this, checked));

        Switch turbo = findViewById(R.id.settings_turbo);
        turbo.setChecked(Prefs.isTurbo(this));
        turbo.setOnCheckedChangeListener((buttonView, checked) -> Prefs.setTurbo(this, checked));

        Switch checkOpen = findViewById(R.id.settings_check_open);
        checkOpen.setChecked(Prefs.isCheckOnOpen(this));
        checkOpen.setOnCheckedChangeListener((buttonView, checked) ->
                Prefs.setCheckOnOpen(this, checked));

        Switch tiny = findViewById(R.id.settings_tiny);
        tiny.setChecked(Prefs.ignoreTiny(this));
        tiny.setOnCheckedChangeListener((buttonView, checked) -> Prefs.setIgnoreTiny(this, checked));

        RadioGroup group = findViewById(R.id.settings_theme_group);
        int theme = Prefs.theme(this);
        if (theme == Prefs.THEME_TEAL) {
            group.check(R.id.settings_theme_teal);
        } else if (theme == Prefs.THEME_PINK) {
            group.check(R.id.settings_theme_pink);
        } else {
            group.check(R.id.settings_theme_lavender);
        }
        group.setOnCheckedChangeListener((radioGroup, checkedId) -> {
            int selected;
            if (checkedId == R.id.settings_theme_teal) {
                selected = Prefs.THEME_TEAL;
            } else if (checkedId == R.id.settings_theme_pink) {
                selected = Prefs.THEME_PINK;
            } else {
                selected = Prefs.THEME_LAVENDER;
            }
            if (Prefs.theme(this) != selected) {
                Prefs.setTheme(this, selected);
                recreate();
            }
        });

        findViewById(R.id.settings_reset).setOnClickListener(v -> confirmReset());
        accessButton.setOnClickListener(v -> onAccessClicked());

        shizuku = new ShizukuManager(this);
        shizuku.start();
        updateAccess();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (shizuku != null) {
            shizuku.start();
            updateAccess();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (shizuku != null) {
            shizuku.stop();
        }
    }

    @Override
    public void onShizukuStatusChanged() {
        updateAccess();
    }

    private void updateAccess() {
        if (shizuku == null) {
            return;
        }
        boolean available = shizuku.isAvailable();
        boolean granted = available && shizuku.hasPermission();
        if (granted) {
            accessDot.setBackgroundResource(R.drawable.dot_on);
            accessStatus.setText(getString(R.string.status_connected_sub, shizuku.getUid()));
            accessButton.setText(R.string.done);
        } else if (available) {
            accessDot.setBackgroundResource(R.drawable.dot_off);
            accessStatus.setText(R.string.status_permission_sub);
            accessButton.setText(R.string.grant_access);
        } else {
            accessDot.setBackgroundResource(R.drawable.dot_warn);
            accessStatus.setText(R.string.status_no_shizuku_sub);
            accessButton.setText(R.string.open_shizuku);
        }
    }

    private void onAccessClicked() {
        if (shizuku == null) {
            return;
        }
        if (!shizuku.isAvailable()) {
            if (launchPackage(PORTER_PACKAGE) || launchPackage(SHIZUKU_PACKAGE)) {
                return;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")));
            } catch (Throwable t) {
                toast(R.string.shizuku_missing);
            }
        } else if (!shizuku.hasPermission()) {
            shizuku.requestPermission();
        } else {
            toast(R.string.permission_granted);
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

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_reset_title)
                .setMessage(R.string.settings_reset_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.settings_reset, (dialog, which) -> {
                    Prefs.reset(this);
                    toast(R.string.settings_reset_done);
                    recreate();
                })
                .show();
    }
}
