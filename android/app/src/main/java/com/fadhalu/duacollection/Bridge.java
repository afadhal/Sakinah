package com.fadhalu.duacollection;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.media.MediaScannerConnection;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

/** Functions the web app can call as window.SakinahNative.* */
public class Bridge {
    private final Activity act;

    Bridge(Activity a) { act = a; }

    static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return "3.0"; }
    }

    @JavascriptInterface public String version() { return versionName(act); }

    /** json: [{id, at (ms since epoch), kind: "adhan"|"fast"|"general", title, text}] – replaces all earlier alarms. */
    @JavascriptInterface public void schedule(String json) { Alarms.saveAndSchedule(act, json); }

    @JavascriptInterface public void test(String kind) { Alarms.notify(act, kind, 999, "Sakinah test", kind.equals("adhan") ? "This is how the adhan alert sounds." : "Tomorrow is a Sunnah fast. Make your intention tonight."); }

    @JavascriptInterface public void testSound(String kind, String sound) {
        Alarms.notify(act, kind, sound, 999, "Sakinah test", "This is how the adhan alert sounds.");
    }

    // ---- saving files to the phone's Downloads/Sakinah folder, sent from the page in base64 chunks
    private final Map<String, OutputStream> outs = new HashMap<>();
    private final Map<String, Object> targets = new HashMap<>();
    private int nextId = 1;

    @JavascriptInterface public String saveStart(String name, String mime) {
        try {
            String clean = name.replaceAll("[\\\\/:*?\"<>|]", " ").trim();
            if (clean.isEmpty()) clean = "Sakinah file";
            String id = "s" + (nextId++);
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, clean);
                v.put(MediaStore.Downloads.MIME_TYPE, mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Sakinah");
                v.put(MediaStore.Downloads.IS_PENDING, 1);
                ContentResolver cr = act.getContentResolver();
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return "";
                outs.put(id, cr.openOutputStream(uri));
                targets.put(id, uri);
            } else {
                if (act.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    act.runOnUiThread(() -> act.requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 3));
                    return "";
                }
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Sakinah");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, clean);
                int n = 1; String base = clean.replaceAll("\\.[^.]+$", ""), ext = clean.substring(base.length());
                while (f.exists()) f = new File(dir, base + " (" + (n++) + ")" + ext);
                outs.put(id, new FileOutputStream(f));
                targets.put(id, f);
            }
            return id;
        } catch (Exception e) { return ""; }
    }

    @JavascriptInterface public boolean saveChunk(String id, String b64) {
        try { OutputStream o = outs.get(id); if (o == null) return false; o.write(Base64.decode(b64, Base64.DEFAULT)); return true; }
        catch (Exception e) { return false; }
    }

    @JavascriptInterface public String saveEnd(String id) {
        try {
            OutputStream o = outs.remove(id); if (o != null) o.close();
            Object t = targets.remove(id);
            if (t instanceof Uri && Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues(); v.put(MediaStore.Downloads.IS_PENDING, 0);
                act.getContentResolver().update((Uri) t, v, null, null);
            } else if (t instanceof File) {
                MediaScannerConnection.scanFile(act, new String[]{((File) t).getAbsolutePath()}, null, null);
            }
            return "Downloads › Sakinah";
        } catch (Exception e) { return ""; }
    }

    @JavascriptInterface public String status() {
        try {
            JSONObject o = new JSONObject();
            NotificationManager nm = (NotificationManager) act.getSystemService(Context.NOTIFICATION_SERVICE);
            o.put("notifications", Build.VERSION.SDK_INT < 24 || nm.areNotificationsEnabled());
            AlarmManager am = (AlarmManager) act.getSystemService(Context.ALARM_SERVICE);
            o.put("exact", Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms());
            o.put("madinahAdhan", Alarms.hasAdhan(act));
            o.put("scheduled", Alarms.count(act));
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }

    @JavascriptInterface public void openNotificationSettings() {
        act.runOnUiThread(() -> {
            try {
                Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, act.getPackageName());
                act.startActivity(i);
            } catch (Exception e) { openAppSettings(); }
        });
    }

    @JavascriptInterface public void openExactAlarmSettings() {
        act.runOnUiThread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= 31) act.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + act.getPackageName())));
            } catch (Exception e) { openAppSettings(); }
        });
    }

    @JavascriptInterface public void requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) act.runOnUiThread(() -> act.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2));
    }

    @JavascriptInterface public void openUrl(String url) {
        act.runOnUiThread(() -> { try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) { } });
    }

    private void openAppSettings() {
        try { act.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.getPackageName()))); } catch (Exception ignored) { }
    }
}
