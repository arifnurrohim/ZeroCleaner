package app.arifnurrohim.cleaner;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AppAdapter extends BaseAdapter {

    public interface Callback {
        void onWhitelistToggled(AppEntry entry, boolean nowWhitelisted);

        void onSelectionChanged();
    }

    private static final class ViewHolder {
        ImageView icon;
        TextView name;
        TextView packageName;
        TextView size;
        ImageView star;
        CheckBox check;
    }

    private final Context context;
    private final Callback callback;
    private final LayoutInflater inflater;
    private final List<AppEntry> items = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private final LruCache<String, Drawable> iconCache = new LruCache<>(96);
    private final ExecutorService iconExecutor = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ColorStateList accent;
    private final int dimColor;

    public AppAdapter(Context context, Callback callback) {
        this.context = context;
        this.callback = callback;
        this.inflater = LayoutInflater.from(context);

        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.colorAccent, value, true);
        accent = ColorStateList.valueOf(value.data);
        dimColor = context.getColor(R.color.text_dim);
    }

    public void setItems(List<AppEntry> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    public void retainSelection(List<AppEntry> visible) {
        Set<String> keep = new HashSet<>();
        if (visible != null) {
            for (AppEntry entry : visible) {
                keep.add(entry.packageName);
            }
        }
        selected.retainAll(keep);
    }

    public Set<String> getSelectedPackages() {
        return new HashSet<>(selected);
    }

    public int selectedCount() {
        return selected.size();
    }

    public void clearSelection() {
        selected.clear();
        notifyDataSetChanged();
    }

    public boolean areAllSelected(List<AppEntry> visible) {
        if (visible == null || visible.isEmpty()) {
            return false;
        }
        for (AppEntry entry : visible) {
            if (!selected.contains(entry.packageName)) {
                return false;
            }
        }
        return true;
    }

    public void toggleSelectAll(List<AppEntry> visible) {
        if (visible == null || visible.isEmpty()) {
            return;
        }
        if (areAllSelected(visible)) {
            for (AppEntry entry : visible) {
                selected.remove(entry.packageName);
            }
        } else {
            for (AppEntry entry : visible) {
                selected.add(entry.packageName);
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).packageName.hashCode();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_app, parent, false);
            holder = new ViewHolder();
            holder.icon = convertView.findViewById(R.id.app_icon);
            holder.name = convertView.findViewById(R.id.app_name);
            holder.packageName = convertView.findViewById(R.id.app_package);
            holder.size = convertView.findViewById(R.id.app_size);
            holder.star = convertView.findViewById(R.id.app_star);
            holder.check = convertView.findViewById(R.id.app_check);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        AppEntry entry = items.get(position);
        holder.name.setText(entry.label);
        holder.packageName.setText(entry.packageName);
        holder.size.setText(Formatter.formatShortFileSize(context, entry.cacheBytes));

        boolean whitelisted = WhitelistStore.contains(context, entry.packageName);
        holder.star.setImageTintList(whitelisted ? accent : ColorStateList.valueOf(dimColor));
        holder.star.setContentDescription(context.getString(
                whitelisted ? R.string.whitelisted : R.string.whitelist));

        holder.icon.setTag(entry.packageName);
        Drawable cached = iconCache.get(entry.packageName);
        if (cached != null) {
            holder.icon.setImageDrawable(cached);
        } else {
            holder.icon.setImageResource(R.drawable.ic_app_placeholder);
            loadIcon(entry.packageName, holder.icon);
        }

        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(selected.contains(entry.packageName));
        holder.check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selected.add(entry.packageName);
            } else {
                selected.remove(entry.packageName);
            }
            callback.onSelectionChanged();
        });

        convertView.setOnClickListener(view -> holder.check.toggle());
        holder.star.setOnClickListener(view ->
                callback.onWhitelistToggled(entry, !WhitelistStore.contains(context, entry.packageName)));
        return convertView;
    }

    private void loadIcon(String packageName, ImageView imageView) {
        iconExecutor.execute(() -> {
            try {
                Drawable drawable = context.getPackageManager().getApplicationIcon(packageName);
                iconCache.put(packageName, drawable);
                main.post(() -> {
                    if (packageName.equals(imageView.getTag())) {
                        imageView.setImageDrawable(drawable);
                    }
                });
            } catch (Throwable ignored) {
            }
        });
    }
}
