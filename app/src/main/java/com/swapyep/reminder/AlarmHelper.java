package com.swapyep.reminder;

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

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

public final class AlarmHelper {
    public static final String CHANNEL_ID = "swapyep_world_alarm_v1";
    private static final String PREFS_NAME = "swapyep_alarms";
    private static final String KEY_MAP = "scheduled_map";

    public static final String EXTRA_ID = "reminder_id";
    public static final String EXTRA_TITLE = "reminder_title";
    public static final String EXTRA_NOTE = "reminder_note";
    public static final String EXTRA_SOUND = "reminder_sound";

    private AlarmHelper() {}

    public static void ensureNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
        if (existing != null) return;

        Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmSound == null) {
            alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }

        AudioAttributes audioAttrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Pengingat World SwapYep",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Notifikasi dan suara alarm saat waktu world tiba.");
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 450, 220, 450, 220, 450});
        channel.enableLights(true);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        if (alarmSound != null) {
            channel.setSound(alarmSound, audioAttrs);
        }

        nm.createNotificationChannel(channel);
    }

    public static void scheduleAlarm(Context context, String id, String title, String note, long triggerAtMs, String sound) {
        if (id == null || id.isEmpty() || triggerAtMs <= System.currentTimeMillis()) return;

        saveAlarmRecord(context, id, title, note, triggerAtMs, sound);
        scheduleSystemAlarm(context, id, title, note, triggerAtMs, sound);
    }

    private static void scheduleSystemAlarm(Context context, String id, String title, String note, long triggerAtMs, String sound) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        int reqCode = id.hashCode();
        Intent alarmIntent = new Intent(context, AlarmReceiver.class);
        alarmIntent.putExtra(EXTRA_ID, id);
        alarmIntent.putExtra(EXTRA_TITLE, title);
        alarmIntent.putExtra(EXTRA_NOTE, note);
        alarmIntent.putExtra(EXTRA_SOUND, sound);

        PendingIntent alarmPi = PendingIntent.getBroadcast(
                context,
                reqCode,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent showAppIntent = new Intent(context, MainActivity.class);
        showAppIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent showPi = PendingIntent.getActivity(
                context,
                reqCode,
                showAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAtMs, showPi), alarmPi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, alarmPi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAtMs, showPi), alarmPi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, alarmPi);
            }
        } catch (SecurityException e) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, alarmPi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMs, alarmPi);
            }
        }
    }

    public static void cancelAlarm(Context context, String id) {
        if (id == null || id.isEmpty()) return;

        removeAlarmRecord(context, id);
        int reqCode = id.hashCode();

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            Intent alarmIntent = new Intent(context, AlarmReceiver.class);
            PendingIntent alarmPi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    alarmIntent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            if (alarmPi != null) {
                am.cancel(alarmPi);
                alarmPi.cancel();
            }
        }

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(reqCode);
        }
    }

    public static void rescheduleAll(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_MAP, "{}");
        long now = System.currentTimeMillis();

        try {
            JSONObject map = new JSONObject(raw);
            JSONObject updated = new JSONObject();
            Iterator<String> keys = map.keys();

            while (keys.hasNext()) {
                String id = keys.next();
                JSONObject item = map.optJSONObject(id);
                if (item == null) continue;

                long triggerAtMs = item.optLong("triggerAtMs", 0L);
                if (triggerAtMs > now) {
                    String title = item.optString("title", "World");
                    String note = item.optString("note", "");
                    String sound = item.optString("sound", "chime");
                    scheduleSystemAlarm(context, id, title, note, triggerAtMs, sound);
                    updated.put(id, item);
                }
            }

            prefs.edit().putString(KEY_MAP, updated.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    private static void saveAlarmRecord(Context context, String id, String title, String note, long triggerAtMs, String sound) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONObject map = new JSONObject(prefs.getString(KEY_MAP, "{}"));
            JSONObject item = new JSONObject();
            item.put("title", title != null ? title : "World");
            item.put("note", note != null ? note : "");
            item.put("triggerAtMs", triggerAtMs);
            item.put("sound", sound != null ? sound : "chime");
            map.put(id, item);
            prefs.edit().putString(KEY_MAP, map.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public static void removeAlarmRecord(Context context, String id) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONObject map = new JSONObject(prefs.getString(KEY_MAP, "{}"));
            if (map.has(id)) {
                map.remove(id);
                prefs.edit().putString(KEY_MAP, map.toString()).apply();
            }
        } catch (JSONException ignored) {
        }
    }
}
