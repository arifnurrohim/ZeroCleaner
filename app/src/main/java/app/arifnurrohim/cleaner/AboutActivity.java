package app.arifnurrohim.cleaner;

import android.os.Bundle;
import android.widget.TextView;

public final class AboutActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        bindTopBar(R.string.about);

        TextView version = findViewById(R.id.about_version);
        version.setText(getString(R.string.about_version, versionName()));
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "1.0.0";
        }
    }
}
