package com.peshawar.callalert;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.telephony.TelephonyManager;

public class CallStateReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        SharedPreferences prefs = context.getSharedPreferences("CallAlertPrefs", Context.MODE_PRIVATE);
        if (!prefs.getBoolean("monitor_active", false)) return;

        String action = intent.getAction();

        // Mobile restart hone par 24/7 service khud dobara chalu hogi
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || "android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            Intent svc = new Intent(context, LifetimeCallGuardService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc);
            else context.startService(svc);
            return;
        }

        // Outgoing SIM Call
        if (Intent.ACTION_NEW_OUTGOING_CALL.equals(action)) {
            String outNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
            if (outNumber != null && !outNumber.trim().isEmpty()) {
                EmailDispatcher.sendCallAlert(context, "SIM OUTGOING CALL", outNumber);
            }
            return;
        }

        // Incoming SIM Call
        if (TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(action)) {
            String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
            if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
                String inNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
                if (inNumber != null && !inNumber.trim().isEmpty()) {
                    EmailDispatcher.sendCallAlert(context, "SIM INCOMING CALL", inNumber);
                }
            }
        }
    }
}
