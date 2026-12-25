package app.arifnurrohim.cleaner;

import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class HistoryDetailActivity extends BaseActivity {

    public static final String EXTRA_TIMESTAMP = "timestamp";

    private static final class Row {
        String packageName;
        String label;
        long bytes;
    }

    private final List<Row> rows = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history_detail);
        bindTopBar(R.string.history_details_title);

        long timestamp = getIntent().getLongExtra(EXTRA_TIMESTAMP, -1L);
        HistoryStore.Entry entry = null;
        for (HistoryStore.Entry candidate : HistoryStore.all(this)) {
            if (candidate.timestamp == timestamp) {
                entry = candidate;
                break;
            }
        }
        if (entry == null) {
            finish();
            return;
        }

        TextView total = findViewById(R.id.detail_total);
        TextView meta = findViewById(R.id.detail_meta);
        TextView empty = findViewById(R.id.detail_empty);
        ListView list = findViewById(R.id.detail_apps);

        total.setText(size(entry.bytes));
        String count = getResources().getQuantityString(
                R.plurals.app_count, entry.apps, entry.apps);
        String date = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(entry.timestamp));
        meta.setText(count + " · " + date);

        for (HistoryStore.CleanedApp app : entry.details) {
            Row row = new Row();
            row.packageName = app.packageName;
            row.bytes = app.bytes;
            row.label = resolveLabel(app.packageName);
            rows.add(row);
        }

        empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        list.setAdapter(new DetailAdapter());
    }

    private String resolveLabel(String packageName) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            return getPackageManager().getApplicationLabel(info).toString();
        } catch (Throwable t) {
            return packageName;
        }
    }

    private final class DetailAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Row getItem(int position) {
            return rows.get(position);
        }

        @Override
        public long getItemId(int position) {
            return getItem(position).packageName.hashCode();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                view = getLayoutInflater().inflate(R.layout.item_cleaned_app, parent, false);
            }
            Row row = getItem(position);
            ImageView icon = view.findViewById(R.id.cleaned_icon);
            TextView name = view.findViewById(R.id.cleaned_name);
            TextView packageName = view.findViewById(R.id.cleaned_package);
            TextView size = view.findViewById(R.id.cleaned_size);

            name.setText(row.label);
            packageName.setText(row.packageName);
            size.setText(Formatter.formatShortFileSize(HistoryDetailActivity.this, row.bytes));
            try {
                icon.setImageDrawable(getPackageManager().getApplicationIcon(row.packageName));
            } catch (Throwable t) {
                icon.setImageResource(R.drawable.ic_app_placeholder);
            }
            return view;
        }
    }
}
