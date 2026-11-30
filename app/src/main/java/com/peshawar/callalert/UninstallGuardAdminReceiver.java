package com.peshawar.callalert;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class UninstallGuardAdminReceiver extends DeviceAdminReceiver {

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        Toast.makeText(context, "SECURITY LOCKED: Enter 4-Digit PIN to Uninstall!", Toast.LENGTH_LONG).show();
        Intent lockIntent = new Intent(context, MainActivity.class);
        lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        lockIntent.putExtra("UNINSTALL_PIN_CHECK", true);
        context.startActivity(lockIntent);
        return "SECURITY PROTECTED: Enter 4-Digit Security PIN inside Telecom Call Shield before uninstalling!";
    }
}
