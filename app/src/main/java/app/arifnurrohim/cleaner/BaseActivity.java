package app.arifnurrohim.cleaner;

import android.app.Activity;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

public abstract class BaseActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Prefs.applyTheme(this);
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        applyContentInsets();
    }

    @SuppressWarnings("deprecation")
    private void applyContentInsets() {
        final View content = findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        final int baseLeft = content.getPaddingLeft();
        final int baseTop = content.getPaddingTop();
        final int baseRight = content.getPaddingRight();
        final int baseBottom = content.getPaddingBottom();
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(
                    baseLeft + insets.getSystemWindowInsetLeft(),
                    baseTop + insets.getSystemWindowInsetTop(),
                    baseRight + insets.getSystemWindowInsetRight(),
                    baseBottom + insets.getSystemWindowInsetBottom());
            return insets;
        });
        content.requestApplyInsets();
    }

    protected void bindTopBar(int titleRes) {
        View back = findViewById(R.id.top_back);
        if (back != null) {
            back.setOnClickListener(v -> finish());
        }
        TextView title = findViewById(R.id.top_title);
        if (title != null && titleRes != 0) {
            title.setText(titleRes);
        }
    }

    protected void showAction(int textRes, View.OnClickListener listener) {
        TextView action = findViewById(R.id.top_action);
        if (action == null) {
            return;
        }
        action.setText(textRes);
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(listener);
    }

    protected void hideAction() {
        TextView action = findViewById(R.id.top_action);
        if (action != null) {
            action.setVisibility(View.GONE);
        }
    }

    protected String size(long bytes) {
        return Formatter.formatShortFileSize(this, Math.max(0L, bytes));
    }

    protected int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    protected void toast(int textRes) {
        Toast.makeText(this, textRes, Toast.LENGTH_SHORT).show();
    }

    protected void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
