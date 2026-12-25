package app.arifnurrohim.cleaner;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class MoreRowView extends LinearLayout {

    private final ImageView icon;
    private final TextView title;
    private final TextView subtitle;

    public MoreRowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(android.view.Gravity.CENTER_VERTICAL);
        setPadding(dp(18), dp(14), dp(14), dp(14));
        setClickable(true);
        setFocusable(true);

        TypedValue background = new TypedValue();
        context.getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, background, true);
        setBackgroundResource(background.resourceId);

        LayoutInflater.from(context).inflate(R.layout.item_more, this, true);
        icon = findViewById(R.id.row_icon);
        title = findViewById(R.id.row_title);
        subtitle = findViewById(R.id.row_subtitle);
    }

    public void setContent(int iconRes, int titleRes, int subtitleRes) {
        icon.setImageResource(iconRes);
        title.setText(titleRes);
        subtitle.setText(subtitleRes);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
