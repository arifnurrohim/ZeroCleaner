package app.arifnurrohim.cleaner;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class WhitelistAdapter extends BaseAdapter {

    public interface Callback {
        void onWhitelistChanged();
    }

    private static final class Row {
        String packageName;
        String label;
    }

    private final Context context;
    private final Callback callback;
    private final LayoutInflater inflater;
    private final List<Row> rows = new ArrayList<>();

    public WhitelistAdapter(Context context, Callback callback) {
        this.context = context;
        this.callback = callback;
        this.inflater = LayoutInflater.from(context);
    }

    public void reload() {
        rows.clear();
        Set<String> packages = WhitelistStore.packages(context);
        PackageManager packageManager = context.getPackageManager();
        for (String packageName : packages) {
            Row row = new Row();
            row.packageName = packageName;
            try {
                ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
                row.label = packageManager.getApplicationLabel(info).toString();
            } catch (Throwable t) {
                row.label = packageName;
            }
            rows.add(row);
        }
        Collections.sort(rows, (a, b) -> a.label.compareToIgnoreCase(b.label));
        notifyDataSetChanged();
    }

    public int count() {
        return rows.size();
    }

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
            view = inflater.inflate(R.layout.item_whitelist, parent, false);
        }
        Row row = getItem(position);
        TextView name = view.findViewById(R.id.whitelist_name);
        TextView packageName = view.findViewById(R.id.whitelist_package);
        ImageView icon = view.findViewById(R.id.whitelist_icon);
        ImageView remove = view.findViewById(R.id.whitelist_remove);

        name.setText(row.label);
        packageName.setText(row.packageName);
        try {
            icon.setImageDrawable(context.getPackageManager().getApplicationIcon(row.packageName));
        } catch (Throwable t) {
            icon.setImageResource(R.drawable.ic_app_placeholder);
        }
        remove.setOnClickListener(v -> {
            WhitelistStore.toggle(context, row.packageName);
            callback.onWhitelistChanged();
        });
        return view;
    }
}
