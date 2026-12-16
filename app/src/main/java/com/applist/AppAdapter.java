package com.applist;

import android.content.Context;
import android.app.AlertDialog;
import android.content.DialogInterface;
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
            holder.actionsBtn = (Button) convertView.findViewById(R.id.actionsButton);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final AppInfo app = getItem(position);
        holder.icon.setImageDrawable(app.icon);
        holder.name.setText(app.label);
        holder.pkg.setText(app.packageName);
        holder.details.setText(app.getDetailsLine(context));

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

        holder.actionsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(context)
                        .setTitle(app.label)
                        .setItems(new CharSequence[]{context.getString(R.string.open),
                                context.getString(R.string.settings), context.getString(R.string.share)},
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        if (listener == null) return;
                                        if (which == 0) listener.onOpen(app);
                                        else if (which == 1) listener.onSettings(app);
                                        else listener.onShare(app);
                                    }
                                }).show();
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
        Button actionsBtn;
    }
}
