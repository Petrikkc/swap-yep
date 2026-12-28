package com.swapyep.reminder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = null;
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SwapYep:AlarmWakeLock");
            wakeLock.acquire(10_000L);
        }

        try {
            String id = intent.getStringExtra(AlarmHelper.EXTRA_ID);
            String title = intent.getStringExtra(AlarmHelper.EXTRA_TITLE);
            String note = intent.getStringExtra(AlarmHelper.EXTRA_NOTE);

            if (id != null && !id.isEmpty()) {
                AlarmHelper.removeAlarmRecord(context, id);
            }
            if (title == null || title.trim().isEmpty()) {
                title = "World";
            }

            String body = (note != null && !note.trim().isEmpty())
                    ? note.trim()
                    : "Waktu world " + title + " sudah tiba! Ketuk untuk membuka SwapYep.";

            AlarmHelper.ensureNotificationChannel(context);

            Intent openIntent = new Intent(context, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int notifId = (id != null && !id.isEmpty()) ? id.hashCode() : (int) System.currentTimeMillis();

            PendingIntent openPi = PendingIntent.getActivity(
                    context,
                    notifId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder = new Notification.Builder(context, AlarmHelper.CHANNEL_ID);
            } else {
                builder = new Notification.Builder(context);
                Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (alarmSound == null) {
                    alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                }
                if (alarmSound != null) {
                    builder.setSound(alarmSound);
                }
                builder.setVibrate(new long[]{0, 450, 220, 450, 220, 450});
                builder.setPriority(Notification.PRIORITY_MAX);
            }

            builder.setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Waktu World Tiba: " + title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setAutoCancel(true)
                    .setContentIntent(openPi);

            Notification notification = builder.build();
            notification.flags |= Notification.FLAG_INSISTENT;

            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                try {
                    nm.notify(notifId, notification);
                } catch (SecurityException ignored) {
                }
            }
        } finally {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        }
    }
}
