package io.applist;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Adapter backing the app list. */
final class AppAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private List<AppEntry> items = new ArrayList<AppEntry>();

    AppAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    void setItems(List<AppEntry> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Object getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.app_row, parent, false);
        }
        AppEntry entry = items.get(position);

        ImageView icon = (ImageView) view.findViewById(R.id.row_icon);
        TextView name = (TextView) view.findViewById(R.id.row_name);
        TextView pkg = (TextView) view.findViewById(R.id.row_package);
        TextView info = (TextView) view.findViewById(R.id.row_info);

        icon.setImageDrawable(entry.icon);
        name.setText(entry.label);
        pkg.setText(entry.pkg);
        info.setText(entry.infoLine(view.getContext()));

        return view;
    }
}
