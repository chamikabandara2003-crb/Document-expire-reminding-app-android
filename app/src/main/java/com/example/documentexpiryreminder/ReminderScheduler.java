package com.example.documentexpiryreminder;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.time.LocalDate;
import java.time.ZoneId;

public class ReminderScheduler {

    public static final String CHANNEL_ID = "document_reminders";
    public static final String KEY_ENABLED = "remindersEnabled";
    public static final String KEY_DAYS = "daysBefore";

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Document reminders", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Reminders before your documents expire");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    public static boolean isEnabled(Context context) {
        DbHelper db = new DbHelper(context);
        return Boolean.parseBoolean(db.getSetting(KEY_ENABLED, "true"));
    }

    public static int getDaysBefore(Context context) {
        DbHelper db = new DbHelper(context);
        try {
            return Integer.parseInt(db.getSetting(KEY_DAYS, "7"));
        } catch (NumberFormatException e) {
            return 7;
        }
    }

    private static void setAlarm(Context context, int requestCode, long time, String message) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("message", message);
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending);
    }

    public static void cancel(Context context, long id) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) id, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pending != null) {
            AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
            alarmManager.cancel(pending);
            pending.cancel();
        }
    }

    public static void schedule(Context context, Document doc) {
        cancel(context, doc.getId());
        if (!isEnabled(context)) {
            return;
        }
        LocalDate day = LocalDate.parse(doc.getExpiryDate()).minusDays(getDaysBefore(context));
        long time = day.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (time <= System.currentTimeMillis()) {
            return;
        }
        String message = doc.getName() + " (" + doc.getCategory() + ") expires on "
                + doc.getExpiryDate() + ".";
        setAlarm(context, (int) doc.getId(), time, message);
    }

    public static void rescheduleAll(Context context) {
        DbHelper db = new DbHelper(context);
        for (Document doc : db.getAllDocuments()) {
            schedule(context, doc);
        }
    }

    public static void sendTest(Context context) {
        setAlarm(context, 0, System.currentTimeMillis() + 5000,
                "Passport expires in 7 days. This is a test reminder.");
    }
}