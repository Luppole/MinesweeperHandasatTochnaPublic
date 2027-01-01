package io.github.luppole.minesweeper;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;

/** Says at 19:00 that there is a new board, unless it was played already. */
public final class Reminder extends BroadcastReceiver {
    private static final String CHANNEL = "daily";
    private static final int HOUR = 19;

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean afterRestart = Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction());
        if (!afterRestart && !Players.get(context).current().playedDaily(LocalDate.now())) notify(context);
        // An alarm goes off once, and a restart of the phone forgets it.
        plan(context);
    }

    static void plan(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent alarm = PendingIntent.getBroadcast(context, 0, new Intent(context, Reminder.class),
                PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(alarm);
        if (!Options.REMINDER.isOn(context)) return;
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(ZonedDateTime.now()).toInstant().toEpochMilli(), alarm);
    }

    static ZonedDateTime next(ZonedDateTime now) {
        ZonedDateTime today = now.with(LocalTime.of(HOUR, 0));
        return today.isAfter(now) ? today : today.plusDays(1);
    }

    @SuppressLint("MissingPermission")
    private static void notify(Context context) {
        NotificationManagerCompat notifications = NotificationManagerCompat.from(context);
        if (!Options.REMINDER.isOn(context) || !notifications.areNotificationsEnabled()) return;
        notifications.createNotificationChannel(
                new NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                        .setName(context.getString(R.string.reminder_channel)).build());
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        notifications.notify(1, new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.reminder)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(context.getString(R.string.reminder_text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
