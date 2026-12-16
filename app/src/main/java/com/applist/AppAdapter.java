package com.applist;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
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
            holder.details = (TextView) convertView.findViewById(R.id.appDetails);
            holder.badgeType = (TextView) convertView.findViewById(R.id.badgeType);
            holder.badgeCompat = (TextView) convertView.findViewById(R.id.badgeCompat);
            holder.openBtn = (Button) convertView.findViewById(R.id.openButton);
            holder.settingsBtn = (Button) convertView.findViewById(R.id.settingsButton);
            holder.shareBtn = (Button) convertView.findViewById(R.id.shareButton);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final AppInfo app = getItem(position);
        holder.icon.setImageDrawable(app.icon);
        holder.name.setText(app.label);
        holder.pkg.setText(app.packageName);
        holder.details.setText(app.getDetailsLine());

        if (app.isSystem) {
            holder.badgeType.setText(R.string.system);
            holder.badgeType.setBackgroundColor(0xFFFF9800);
        } else {
            holder.badgeType.setText(R.string.user);
            holder.badgeType.setBackgroundColor(0xFF4CAF50);
        }

        if (app.isCompatible) {
            holder.badgeCompat.setText(R.string.compatible);
            holder.badgeCompat.setBackgroundColor(0xFF4CAF50);
        } else {
            holder.badgeCompat.setText(R.string.incompatible);
            holder.badgeCompat.setBackgroundColor(0xFFF44336);
        }

        holder.openBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onOpen(app);
            }
        });
        holder.settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onSettings(app);
            }
        });
        holder.shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onShare(app);
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        ImageView icon;
        TextView name;
        TextView pkg;
        TextView details;
        TextView badgeType;
        TextView badgeCompat;
        Button openBtn;
        Button settingsBtn;
        Button shareBtn;
    }
}
