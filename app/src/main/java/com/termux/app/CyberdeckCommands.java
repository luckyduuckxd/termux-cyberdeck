package com.termux.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class CyberdeckCommands {

    public static class AppItem {
        public final String label;
        public final String packageName;
        public final String activityName;
        public AppItem(String label, String packageName, String activityName) {
            this.label = label; this.packageName = packageName; this.activityName = activityName;
        }
    }

    public static List<AppItem> listLaunchableApps(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(intent, 0);
        List<AppItem> out = new ArrayList<>();
        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            String act = ri.activityInfo.name;
            CharSequence l = ri.loadLabel(pm);
            String label = l == null ? pkg : l.toString();
            out.add(new AppItem(label, pkg, act));
        }
        Collections.sort(out, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));
        return out;
    }

    public static AppItem findApp(Context context, String query) {
        if (query == null) return null;
        String q = query.trim();
        if (q.isEmpty()) return null;
        List<AppItem> apps = listLaunchableApps(context);
        String ql = q.toLowerCase(Locale.ROOT);
        // exact package
        for (AppItem a : apps) if (a.packageName.equalsIgnoreCase(q)) return a;
        // exact label
        for (AppItem a : apps) if (a.label.equalsIgnoreCase(q)) return a;
        // startswith label
        for (AppItem a : apps) if (a.label.toLowerCase(Locale.ROOT).startsWith(ql)) return a;
        // contains label
        for (AppItem a : apps) if (a.label.toLowerCase(Locale.ROOT).contains(ql)) return a;
        // contains package
        for (AppItem a : apps) if (a.packageName.toLowerCase(Locale.ROOT).contains(ql)) return a;
        return null;
    }

    public static List<AppItem> searchApps(Context context, String query) {
        List<AppItem> apps = listLaunchableApps(context);
        if (query == null || query.trim().isEmpty()) return apps;
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<AppItem> out = new ArrayList<>();
        for (AppItem a : apps) {
            if (a.label.toLowerCase(Locale.ROOT).contains(q) || a.packageName.toLowerCase(Locale.ROOT).contains(q)) out.add(a);
        }
        return out;
    }

    public static String formatAppList(List<AppItem> apps) {
        StringBuilder sb = new StringBuilder();
        for (AppItem a : apps) {
            sb.append(a.label).append("\t").append(a.packageName).append("\n");
        }
        if (apps.isEmpty()) sb.append("(no launchable apps found)\n");
        return sb.toString();
    }

    public static String formatAppInfo(Context context, String query) {
        PackageManager pm = context.getPackageManager();
        AppItem a = findApp(context, query);
        if (a == null) {
            // try package directly
            try {
                ApplicationInfo ai = pm.getApplicationInfo(query, 0);
                CharSequence l = pm.getApplicationLabel(ai);
                return "Name: " + (l == null ? query : l) + "\nPackage: " + ai.packageName + "\nLaunchable: no (no MAIN/LAUNCHER activity found)\n";
            } catch (Exception e) {
                return "ERROR: App not found: " + query + "\n";
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Name: ").append(a.label).append("\n");
        sb.append("Package: ").append(a.packageName).append("\n");
        sb.append("Activity: ").append(a.activityName).append("\n");
        try {
            android.content.pm.PackageInfo pi = pm.getPackageInfo(a.packageName, 0);
            sb.append("Version: ").append(pi.versionName).append(" (").append(pi.getLongVersionCode()).append(")\n");
            ApplicationInfo ai = pi.applicationInfo;
            if (ai != null) {
                sb.append("Enabled: ").append(ai.enabled).append("\n");
                sb.append("System: ").append(((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0)).append("\n");
            }
        } catch (Exception ignored) {}
        return sb.toString();
    }

    public static Intent launchIntentFor(AppItem a) {
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        i.setClassName(a.packageName, a.activityName);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    public static Intent launchIntentForPackage(Context context, String pkg) {
        PackageManager pm = context.getPackageManager();
        Intent i = pm.getLaunchIntentForPackage(pkg);
        if (i != null) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }
}
