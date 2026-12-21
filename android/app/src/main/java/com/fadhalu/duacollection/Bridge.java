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
