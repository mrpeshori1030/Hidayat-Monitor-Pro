package com.peshawar.callalert;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.telephony.TelephonyManager;
import androidx.core.app.ActivityCompat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailDispatcher {

    public static void sendCallAlert(Context context, String callDirectionType, String rawNumberOrName) {
        SharedPreferences prefs = context.getSharedPreferences("CallAlertPrefs", Context.MODE_PRIVATE);
        if (!prefs.getBoolean("monitor_active", false)) return;

        String sender = prefs.getString("sender_gmail", "");
        String appPass = prefs.getString("app_password", "");
        if (sender.isEmpty() || appPass.isEmpty() || rawNumberOrName == null || rawNumberOrName.trim().isEmpty()) return;

        String formattedNumber = formatNumberAndContact(context, rawNumberOrName.trim());
        String simDetails = getActiveSimDetails(context);

        long now = System.currentTimeMillis();
        String lastKey = prefs.getString("last_sent_key", "");
        long lastTime = prefs.getLong("last_sent_time", 0);
        String currentKey = callDirectionType + "_" + formattedNumber;
        if (currentKey.equals(lastKey) && (now - lastTime) < 10000L) return;

        prefs.edit().putString("last_sent_key", currentKey).putLong("last_sent_time", now).apply();

        new Thread(() -> {
            try {
                String timeNow = new SimpleDateFormat("dd-MMM-yyyy hh:mm:ss a", Locale.getDefault()).format(new Date());
                String reportMessage = "Is waqt (" + timeNow + ") par is number (" + formattedNumber
                        + ") ne aapke mobile (" + Build.MANUFACTURER.toUpperCase() + " " + Build.MODEL
                        + ") ki SIM [" + simDetails + "] par [" + callDirectionType + "] ki hai.";

                String body = "LIVE CALL & WHATSAPP ALERT REPORT\n"
                        + "==================================================\n"
                        + reportMessage + "\n\n"
                        + "• CALL TYPE: " + callDirectionType + "\n"
                        + "• NUMBER / CONTACT: " + formattedNumber + "\n"
                        + "• EXACT TIME: " + timeNow + "\n"
                        + "• MOBILE SIM NETWORK: " + simDetails + "\n"
                        + "• DEVICE MODEL: " + Build.MANUFACTURER.toUpperCase() + " " + Build.MODEL + "\n"
                        + "==================================================";

                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(sender, appPass);
                    }
                });

                Message msg = new MimeMessage(session);
                msg.setFrom(new InternetAddress(sender));
                msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(sender));
                msg.setSubject("[" + callDirectionType + "] " + formattedNumber + " (" + timeNow + ")");
                msg.setText(body);
                Transport.send(msg);
            } catch (Exception ignored) {}
        }).start();
    }

    private static String getActiveSimDetails(Context context) {
        try {
            TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) {
                String operator = tm.getNetworkOperatorName();
                String simLine = "";
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    String num = tm.getLine1Number();
                    if (num != null && !num.isEmpty()) simLine = " - " + num;
                }
                if (operator != null && !operator.isEmpty()) {
                    return operator.toUpperCase() + simLine;
                }
            }
        } catch (Exception ignored) {}
        return "Active Device SIM";
    }

    private static String formatNumberAndContact(Context context, String input) {
        String clean = input.replaceAll("\\s+", "");
        if (clean.startsWith("+92")) clean = "0" + clean.substring(3);
        else if (clean.startsWith("92") && clean.length() == 12) clean = "0" + clean.substring(2);

        String contactName = lookupContactName(context, input);
        if (!contactName.isEmpty() && !contactName.equalsIgnoreCase(clean)) {
            return clean + " (" + contactName + ")";
        }
        return clean;
    }

    private static String lookupContactName(Context context, String phoneNumber) {
        try {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                return "";
            }
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber));
            try (Cursor cursor = context.getContentResolver().query(uri,
                    new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) return cursor.getString(0);
            }
        } catch (Exception ignored) {}
        return "";
    }
}
