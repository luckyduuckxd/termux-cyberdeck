package com.termux.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

public class CyberdeckCommandReceiver extends BroadcastReceiver {
    private static final String TAG = "CyberdeckCmd";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (!"com.termux.cyberdeck.action.EXEC".equals(action)) return;

        String cmd = intent.getStringExtra("cmd");
        String arg = intent.getStringExtra("arg");
        String outPath = intent.getStringExtra("out");
        StringBuilder out = new StringBuilder();
        try {
            if ("open".equals(cmd)) {
                handleOpen(context, arg, out);
            } else if ("apps".equals(cmd)) {
                for (CyberdeckCommands.AppItem a : CyberdeckCommands.listLaunchableApps(context)) {
                    out.append(a.label).append("\t").append(a.packageName).append("\n");
                }
            } else if ("searchapp".equals(cmd)) {
                for (CyberdeckCommands.AppItem a : CyberdeckCommands.searchApps(context, arg)) {
                    out.append(a.label).append("\t").append(a.packageName).append("\n");
                }
            } else if ("appinfo".equals(cmd)) {
                out.append(CyberdeckCommands.formatAppInfo(context, arg));
            } else if ("desktop".equals(cmd)) {
                handleDesktop(context, arg, out);
            } else {
                out.append("ERROR: unknown command: ").append(cmd).append("\n");
            }
        } catch (Exception e) {
            out.append("ERROR: ").append(e.getMessage()).append("\n");
            Log.e(TAG, "command failed", e);
        }

        if (outPath != null && !outPath.isEmpty()) {
            try {
                java.io.File f = new java.io.File(outPath);
                java.io.File parent = f.getParentFile();
                if (parent != null) parent.mkdirs();
                java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false);
                fos.write(out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                fos.close();
            } catch (Exception e) {
                Log.e(TAG, "Failed writing output", e);
            }
        }
    }

    private void handleOpen(Context context, String arg, StringBuilder out) {
        if (arg == null || arg.trim().isEmpty()) {
            out.append("Usage: open <app-name|package> | open --package <package>\n");
            return;
        }
        String q = arg.trim();
        String pkgMode = null;
        if (q.startsWith("--package ")) {
            pkgMode = q.substring("--package ".length()).trim();
        } else if (q.equals("--package")) {
            out.append("Usage: open --package <package>\n");
            return;
        }
        Intent launch = null;
        String label = q;
        if (pkgMode != null) {
            q = pkgMode;
            label = q;
            launch = CyberdeckCommands.launchIntentForPackage(context, q);
            if (launch == null) {
                // maybe installed but not launchable
                try {
                    context.getPackageManager().getApplicationInfo(q, 0);
                    out.append("ERROR: Package is installed but has no launchable activity: ").append(q).append("\n");
                    return;
                } catch (Exception e) {
                    out.append("ERROR: Package not found: ").append(q).append("\n");
                    return;
                }
            }
        } else {
            CyberdeckCommands.AppItem item = CyberdeckCommands.findApp(context, q);
            if (item == null) {
                // maybe they passed a package name not in launcher list
                launch = CyberdeckCommands.launchIntentForPackage(context, q);
                if (launch == null) {
                    out.append("ERROR: App not found: ").append(q).append("\n");
                    out.append("Tip: use `searchapp <name>` or `apps` to list launchable apps.\n");
                    return;
                }
                label = q;
            } else {
                launch = CyberdeckCommands.launchIntentFor(item);
                label = item.label + " (" + item.packageName + ")";
            }
        }
        try {
            context.startActivity(launch);
            out.append("Opened ").append(label).append("\n");
        } catch (Exception e) {
            out.append("ERROR: Failed to launch ").append(label).append(": ").append(e.getMessage()).append("\n");
        }
    }

    private void handleDesktop(Context context, String arg, StringBuilder out) {
        // Launch configured/default HOME/desktop app
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // Prefer explicit arg if provided
            if (arg != null && !arg.trim().isEmpty()) {
                String q = arg.trim();
                CyberdeckCommands.AppItem item = CyberdeckCommands.findApp(context, q);
                if (item == null) {
                    out.append("ERROR: Desktop app not found: ").append(q).append("\n");
                    return;
                }
                Intent i = CyberdeckCommands.launchIntentFor(item);
                context.startActivity(i);
                out.append("Opened desktop: ").append(item.label).append("\n");
                return;
            }
            Intent chooser = Intent.createChooser(home, "Select desktop");
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // createChooser may not be ideal from background; fallback to direct home intent
            context.startActivity(home);
            out.append("Opened desktop/home.\n");
        } catch (Exception e) {
            out.append("ERROR: Failed to open desktop: ").append(e.getMessage()).append("\n");
        }
    }
}
