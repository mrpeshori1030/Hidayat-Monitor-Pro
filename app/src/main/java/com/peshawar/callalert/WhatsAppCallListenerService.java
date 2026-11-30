package com.peshawar.callalert;

import android.app.Notification;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class WhatsAppCallListenerService extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();
        if (!"com.whatsapp".equals(pkg) && !"com.whatsapp.w4b".equals(pkg)) return;

        SharedPreferences prefs = getSharedPreferences("CallAlertPrefs", MODE_PRIVATE);
        if (!prefs.getBoolean("monitor_active", false)) return;

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);

        String title = titleCs != null ? titleCs.toString().trim() : "";
        String text = textCs != null ? textCs.toString().trim() : "";
        String lower = (title + " " + text).toLowerCase();

        if (lower.contains("incoming voice call") || lower.contains("incoming video call")
                || lower.contains("whatsapp voice call") || lower.contains("whatsapp video call")) {
            if (!title.isEmpty()) {
                EmailDispatcher.sendCallAlert(this, "WHATSAPP INCOMING CALL", title);
            }
        } else if (lower.contains("outgoing voice call") || lower.contains("outgoing video call")
                || lower.contains("calling") || lower.contains("ringing")) {
            if (!title.isEmpty()) {
                EmailDispatcher.sendCallAlert(this, "WHATSAPP OUTGOING CALL", title);
            }
        }
    }
}
