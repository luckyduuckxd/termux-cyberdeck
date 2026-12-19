package com.termux.app;

import com.termux.shared.logger.Logger;
import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public final class CyberdeckInstaller {
    private static final String LOG_TAG = "CyberdeckInstaller";
    private static volatile boolean sInstalled = false;

    public static void installCommands() {
        if (sInstalled) return;
        try {
            File bin = new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH);
            if (!bin.exists()) return;
            write(bin, "open", SCRIPT_OPEN);
            write(bin, "apps", SCRIPT_APPS);
            write(bin, "appinfo", SCRIPT_APPINFO);
            write(bin, "searchapp", SCRIPT_SEARCHAPP);
            write(bin, "desktop", SCRIPT_DESKTOP);
            write(bin, "cyberdeck-help", SCRIPT_HELP);
            sInstalled = true;
        } catch (Exception e) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to install cyberdeck commands", e);
        }
    }

    private static void write(File bin, String name, String content) throws Exception {
        File f = new File(bin, name);
        FileOutputStream fos = new FileOutputStream(f, false);
        fos.write(content.getBytes(StandardCharsets.UTF_8));
        fos.close();
        //noinspection ResultOfMethodCallIgnored
        f.setExecutable(true, false);
        //noinspection ResultOfMethodCallIgnored
        f.setReadable(true, false);
    }

    private static final String COMMON = "" +
        "OUT=\"$HOME/.cache/.cyberdeck_cmd_out\"\n" +
        "mkdir -p \"$HOME/.cache\"\n" +
        "rm -f \"$OUT\"\n" +
        "am broadcast --user 0 -n " + TermuxConstants.TERMUX_PACKAGE_NAME + "/com.termux.app.CyberdeckCommandReceiver " +
        "-a com.termux.cyberdeck.action.EXEC --es cmd \"$CMD\" --es arg \"$ARG\" --es out \"$OUT\" >/dev/null 2>&1\n" +
        "# wait briefly for receiver\n" +
        "i=0; while [ ! -f \"$OUT\" ] && [ $i -lt 20 ]; do sleep 0.1; i=$((i+1)); done\n" +
        "if [ -f \"$OUT\" ]; then cat \"$OUT\"; rm -f \"$OUT\"; else echo \"ERROR: no response from Termux Cyberdeck (is the app running?)\"; fi\n";

    private static final String SCRIPT_OPEN = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "CMD=\"open\"\n" +
        "if [ \"$1\" = \"--package\" ]; then\n" +
        "  shift\n" +
        "  ARG=\"--package $*\"\n" +
        "else\n" +
        "  ARG=\"$*\"\n" +
        "fi\n" +
        COMMON;

    private static final String SCRIPT_APPS = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "CMD=\"apps\"\nARG=\"\"\n" + COMMON;

    private static final String SCRIPT_APPINFO = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "CMD=\"appinfo\"\nARG=\"$*\"\n" + COMMON;

    private static final String SCRIPT_SEARCHAPP = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "CMD=\"searchapp\"\nARG=\"$*\"\n" + COMMON;

    private static final String SCRIPT_DESKTOP = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "CMD=\"desktop\"\nARG=\"$*\"\n" + COMMON;

    private static final String SCRIPT_HELP = "#!/data/data/com.termux/files/usr/bin/sh\n" +
        "cat <<'EOF'\n" +
        "Termux Cyberdeck - Android app commands\n\n" +
        "Commands:\n" +
        "  open <app>             Launch an Android app by name or package\n" +
        "  open --package <id>    Launch an Android app by package id\n" +
        "  apps                   List launchable installed apps\n" +
        "  appinfo <app>          Show app info (name, package, activity, version)\n" +
        "  searchapp <name>       Search launchable apps by name/package\n" +
        "  desktop [app]          Open HOME/desktop (or a specific launcher app)\n" +
        "  cyberdeck-help         Show this help\n\n" +
        "Examples:\n" +
        "  open Chrome\n" +
        "  open Settings\n" +
        "  open --package com.android.settings\n" +
        "  searchapp termux\n" +
        "EOF\n";
}
