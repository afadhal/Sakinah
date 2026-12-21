package com.fadhalu.duacollection;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** Schedules prayer (adhan) and fasting reminders with AlarmManager and shows them as notifications with sound. */
final class Alarms {
    private static final String PREFS = "sakinah_alarms";

    static boolean hasAdhan(Context c) { return c.getResources().getIdentifier("adhan", "raw", c.getPackageName()) != 0; }

    private static Uri raw(Context c, String name) {
        int id = c.getResources().getIdentifier(name, "raw", c.getPackageName());
        return id == 0 ? null : Uri.parse("android.resource://" + c.getPackageName() + "/" + id);
    }

    static String channel(Context c, String kind) { return channel(c, kind, "makkah"); }

    /** One notification channel per sound, because Android fixes a channel's sound once it is created. */
    static String channel(Context c, String kind, String sound) {
        if ("adhan".equals(kind)) {
            if ("mishary".equals(sound) && raw(c, "adhan_mishary") != null) return "adhan_mishary_1";
            if ("chime".equals(sound)) return "adhan_chime_1";
            return hasAdhan(c) ? "adhan_makkah_1" : "adhan_default_1";
        }
        if ("iftar".equals(kind)) return raw(c, "iftar_dua") != null ? "iftar_dua_1" : "fasting_chime_1";
        if ("fast".equals(kind)) return "fasting_chime_1";
        return "general_1";
    }

    static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        AudioAttributes alarm = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        AudioAttributes note = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        Uri adhan = raw(c, "adhan");
        NotificationChannel a = new NotificationChannel(channel(c, "adhan"), "Adhan (prayer times)", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("Plays the adhan when each prayer time begins");
        a.setSound(adhan != null ? adhan : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm);
        a.enableVibration(true);
        NotificationChannel f = new NotificationChannel(channel(c, "fast"), "Fasting reminders", NotificationManager.IMPORTANCE_HIGH);
        f.setDescription("Evening reminder that tomorrow is a fasting day, and iftar reminders");
        Uri chime = raw(c, "chime");
        f.setSound(chime != null ? chime : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), note);
        f.enableVibration(true);
        NotificationChannel g = new NotificationChannel(channel(c, "general"), "General", NotificationManager.IMPORTANCE_DEFAULT);
        Uri mish = raw(c, "adhan_mishary");
        if (mish != null) {
            NotificationChannel m = new NotificationChannel("adhan_mishary_1", "Adhan · Mishary Alafasy", NotificationManager.IMPORTANCE_HIGH);
            m.setDescription("Adhan by Mishary Alafasy at each prayer time");
            m.setSound(mish, alarm); m.enableVibration(true); nm.createNotificationChannel(m);
        }
        NotificationChannel ch = new NotificationChannel("adhan_chime_1", "Adhan · gentle chime", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(chime != null ? chime : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), note); nm.createNotificationChannel(ch);
        Uri ifd = raw(c, "iftar_dua");
        if (ifd != null) {
            NotificationChannel i = new NotificationChannel("iftar_dua_1", "Iftar du’a", NotificationManager.IMPORTANCE_HIGH);
            i.setDescription("Plays the du’a for breaking the fast at Maghrib on fasting days");
            i.setSound(ifd, note); i.enableVibration(true); nm.createNotificationChannel(i);
        }
        nm.createNotificationChannel(a);
        nm.createNotificationChannel(f);
        nm.createNotificationChannel(g);
    }

    static int count(Context c) {
        try { return new JSONArray(c.getSharedPreferences(PREFS, 0).getString("items", "[]")).length(); } catch (Exception e) { return 0; }
    }

    static void saveAndSchedule(Context c, String json) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        cancelAll(c, p.getString("items", "[]"));
        p.edit().putString("items", json == null ? "[]" : json).apply();
        scheduleAll(c, json);
    }

    static void rescheduleSaved(Context c) {
        scheduleAll(c, c.getSharedPreferences(PREFS, 0).getString("items", "[]"));
    }

    private static PendingIntent pending(Context c, JSONObject o) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("id", o.optInt("id"));
        i.putExtra("kind", o.optString("kind", "general"));
        i.putExtra("sound", o.optString("sound", "makkah"));
        i.putExtra("title", o.optString("title", "Sakinah"));
        i.putExtra("text", o.optString("text", ""));
        return PendingIntent.getBroadcast(c, o.optInt("id"), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void cancelAll(Context c, String json) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            JSONArray a = new JSONArray(json);
            for (int k = 0; k < a.length(); k++) am.cancel(pending(c, a.getJSONObject(k)));
        } catch (Exception ignored) { }
    }

    private static void scheduleAll(Context c, String json) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
            JSONArray a = new JSONArray(json);
            long now = System.currentTimeMillis();
            for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.getJSONObject(k);
                long at = o.optLong("at");
                if (at <= now) continue;
                PendingIntent pi = pending(c, o);
                if (exact && Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                else if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                else am.set(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Exception ignored) { }
    }

    @SuppressWarnings("deprecation")
    static void notify(Context c, String kind, int id, String title, String text) { notify(c, kind, "makkah", id, title, text); }

    @SuppressWarnings("deprecation")
    static void notify(Context c, String kind, String sound, int id, String title, String text) {
        ensureChannels(c);
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, channel(c, kind, sound)) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(pi)
            .setColor(0xFFF3922B);
        if (Build.VERSION.SDK_INT < 26) {
            Uri s = "adhan".equals(kind) ? ("mishary".equals(sound) && raw(c, "adhan_mishary") != null ? raw(c, "adhan_mishary") : "chime".equals(sound) ? raw(c, "chime") : raw(c, "adhan"))
                : "iftar".equals(kind) && raw(c, "iftar_dua") != null ? raw(c, "iftar_dua") : raw(c, "chime");
            b.setSound(s != null ? s : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)).setPriority(Notification.PRIORITY_HIGH);
        }
        if ("adhan".equals(kind)) b.setCategory(Notification.CATEGORY_ALARM);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        try { nm.notify(id, b.build()); } catch (SecurityException ignored) { }
    }
}
