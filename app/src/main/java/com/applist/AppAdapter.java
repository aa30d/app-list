package com.applist;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

public class AppAdapter extends BaseAdapter {

    public interface AppActionListener {
        void onOpen(AppInfo app);
        void onSettings(AppInfo app);
        void onShare(AppInfo app);
    }

    private final Context context;
    private List<AppInfo> apps;
    private final AppActionListener listener;

    public AppAdapter(Context context, List<AppInfo> apps, AppActionListener listener) {
        this.context = context;
        this.apps = apps;
        this.listener = listener;
    }

    public void setApps(List<AppInfo> apps) {
        this.apps = apps;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return apps == null ? 0 : apps.size();
    }

    @Override
    public AppInfo getItem(int position) {
        return apps.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            convertView = inflater.inflate(R.layout.item_app, parent, false);
            holder = new ViewHolder();
            holder.icon = (ImageView) convertView.findViewById(R.id.appIcon);
            holder.name = (TextView) convertView.findViewById(R.id.appName);
            holder.pkg = (TextView) convertView.findViewById(R.id.appPackage);
            int[] chipIds = {R.id.chipVersion, R.id.chipMinApi, R.id.chipAndroid,
                    R.id.chipTargetApi, R.id.chipSize};
            for (int i = 0; i < chipIds.length; i++) {
                holder.chips[i] = (TextView) convertView.findViewById(chipIds[i]);
            }
            holder.openBtn = (ImageButton) convertView.findViewById(R.id.openButton);
            holder.settingsBtn = (ImageButton) convertView.findViewById(R.id.settingsButton);
            holder.shareBtn = (ImageButton) convertView.findViewById(R.id.shareButton);
            holder.openBtn.setColorFilter(0xFF37474F);
            holder.settingsBtn.setColorFilter(0xFF37474F);
            holder.shareBtn.setColorFilter(0xFF37474F);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final AppInfo app = getItem(position);
        holder.icon.setImageDrawable(app.icon);
        holder.name.setText(app.label);
        holder.pkg.setText(app.packageName);
        String[] chips = app.getDetailChips(context);
        for (int i = 0; i < chips.length; i++) {
            holder.chips[i].setText(chips[i]);
            holder.chips[i].setContentDescription(chips[i]);
        }
        holder.openBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (listener != null) listener.onOpen(app);
            }
        });
        holder.settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (listener != null) listener.onSettings(app);
            }
        });
        holder.shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (listener != null) listener.onShare(app);
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        ImageView icon;
        TextView name;
        TextView pkg;
        TextView[] chips = new TextView[5];
        ImageButton openBtn;
        ImageButton settingsBtn;
        ImageButton shareBtn;
    }
}
