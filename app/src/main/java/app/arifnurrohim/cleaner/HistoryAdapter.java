package app.arifnurrohim.cleaner;

import android.content.Context;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class HistoryAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private final List<HistoryStore.Entry> entries = new ArrayList<>();

    public HistoryAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setEntries(List<HistoryStore.Entry> newEntries) {
        entries.clear();
        if (newEntries != null) {
            entries.addAll(newEntries);
        }
        notifyDataSetChanged();
    }

    public int count() {
        return entries.size();
    }

    @Override
    public int getCount() {
        return entries.size();
    }

    @Override
    public HistoryStore.Entry getItem(int position) {
        return entries.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).timestamp;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_history, parent, false);
        }
        HistoryStore.Entry entry = getItem(position);
        TextView primary = view.findViewById(R.id.history_primary);
        TextView packages = view.findViewById(R.id.history_packages);
        TextView secondary = view.findViewById(R.id.history_secondary);

        String size = Formatter.formatShortFileSize(context, entry.bytes);
        String count = context.getResources().getQuantityString(
                R.plurals.app_count, entry.apps, entry.apps);
        primary.setText(size + " · " + count);
        secondary.setText(DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(entry.timestamp)));

        if (entry.details.isEmpty()) {
            packages.setVisibility(View.GONE);
        } else {
            StringBuilder names = new StringBuilder();
            for (HistoryStore.CleanedApp app : entry.details) {
                if (names.length() > 0) {
                    names.append(", ");
                }
                names.append(app.packageName);
            }
            packages.setText(names.toString());
            packages.setVisibility(View.VISIBLE);
        }
        return view;
    }
}
