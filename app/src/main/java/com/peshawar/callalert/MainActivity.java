package com.peshawar.callalert;

import android.Manifest;
import android.accounts.AccountManager;
import android.app.admin.DevicePolicyManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {
    private SharedPreferences prefs;
    private DevicePolicyManager dpm;
    private ComponentName adminComponent;
    private LinearLayout rootLayout;
    private TextView tvGmailStatus;
    private boolean isSessionUnlocked = false;
    private boolean isUninstallCheck = false;

    private final ActivityResultLauncher<Intent> gmailPicker =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String email = result.getData().getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
                    if (email != null && !email.isEmpty()) {
                        prefs.edit().putString("sender_gmail", email).apply();
                        if (tvGmailStatus != null) {
                            tvGmailStatus.setText("LINKED: " + email);
                            tvGmailStatus.setTextColor(Color.parseColor("#4ADE80"));
                        }
                        Toast.makeText(this, "Gmail Connected: " + email, Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) getSupportActionBar().hide();
        prefs = getSharedPreferences("CallAlertPrefs", MODE_PRIVATE);
        dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, UninstallGuardAdminReceiver.class);

        if (getIntent() != null && getIntent().getBooleanExtra("UNINSTALL_PIN_CHECK", false)) {
            isSessionUnlocked = false;
            isUninstallCheck = true;
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isSessionUnlocked && isSetupDone()) {
                    Toast.makeText(MainActivity.this, "LOCKED: Enter 4-Digit PIN!", Toast.LENGTH_SHORT).show();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.parseColor("#040B14"));

        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setGravity(Gravity.CENTER);
        rootLayout.setPadding(dp(18), dp(18), dp(18), dp(18));

        scrollView.addView(rootLayout);
        setContentView(scrollView);
        renderScreen();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.getBooleanExtra("UNINSTALL_PIN_CHECK", false)) {
            isSessionUnlocked = false;
            isUninstallCheck = true;
            renderScreen();
        }
    }

    private boolean isSetupDone() {
        return prefs.getBoolean("setup_permanent_locked", false)
                && !prefs.getString("sender_gmail", "").isEmpty()
                && prefs.getString("master_pin", "").length() == 4
                && prefs.getString("app_password", "").length() >= 16;
    }

    private void renderScreen() {
        rootLayout.removeAllViews();
        String gmail = prefs.getString("sender_gmail", "");
        String pin = prefs.getString("master_pin", "");

        TextView badge = new TextView(this);
        badge.setText("🔒 SECURE • ENCRYPTED");
        badge.setTextColor(Color.parseColor("#4ADE80"));
        badge.setTextSize(10);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setPadding(dp(12), dp(4), dp(12), dp(4));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(dp(20));
        badgeBg.setColor(Color.parseColor("#07221B"));
        badgeBg.setStroke(dp(1), Color.parseColor("#10B981"));
        badge.setBackground(badgeBg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.gravity = Gravity.CENTER;
        bLp.setMargins(0, 0, 0, dp(10));
        badge.setLayoutParams(bLp);
        rootLayout.addView(badge);

        TextView title = new TextView(this);
        title.setText("TELECOM COMMAND");
        title.setTextColor(Color.parseColor("#F5D06F"));
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        rootLayout.addView(title);

        TextView sub = new TextView(this);
        sub.setText("2-WAY SIM & WHATSAPP LIVE EMAIL DISPATCH");
        sub.setTextColor(Color.parseColor("#38BDF8"));
        sub.setTextSize(10);
        sub.setTypeface(null, Typeface.BOLD);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(18));
        rootLayout.addView(sub);

        if (!isSetupDone()) {
            showOneTimeSetup(gmail);
            return;
        }

        if (!isSessionUnlocked) {
            showPinScreen(gmail, pin);
            return;
        }

        showOnlySingleRoundButton(gmail);
    }

    private void showOneTimeSetup(String gmail) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor("#0A1526"));
        bg.setStroke(dp(1), Color.parseColor("#D4AF37"));
        card.setBackground(bg);
        card.setPadding(dp(16), dp(18), dp(16), dp(18));

        Button btnPickGmail = makeButton(gmail.isEmpty() ? "1. CONNECT GMAIL ACCOUNT" : "GMAIL: " + gmail, "#10B981");
        btnPickGmail.setOnClickListener(v -> gmailPicker.launch(AccountManager.newChooseAccountIntent(
                null, null, new String[]{"com.google"}, null, null, null, null)));
        card.addView(btnPickGmail);

        tvGmailStatus = new TextView(this);
        tvGmailStatus.setText(gmail.isEmpty() ? "Select Gmail to receive all call numbers" : "LINKED: " + gmail);
        tvGmailStatus.setTextColor(Color.parseColor("#94A3B8"));
        tvGmailStatus.setTextSize(11);
        tvGmailStatus.setGravity(Gravity.CENTER);
        tvGmailStatus.setPadding(0, dp(4), 0, dp(10));
        card.addView(tvGmailStatus);

        Button btnDirectCodePage = makeButton("2. OPEN GOOGLE SECRET CODE PAGE", "#1E3A5F");
        btnDirectCodePage.setOnClickListener(v -> {
            Toast.makeText(this, "Copy 16-Digit Code & return here!", Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/apppasswords")));
            } catch (Exception ignored) {}
        });
        card.addView(btnDirectCodePage);

        LinearLayout pasteRow = new LinearLayout(this);
        pasteRow.setOrientation(LinearLayout.HORIZONTAL);
        pasteRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prLp.setMargins(0, dp(4), 0, dp(8));
        pasteRow.setLayoutParams(prLp);

        EditText etPass = new EditText(this);
        etPass.setHint("16-Digit Google Code");
        etPass.setHintTextColor(Color.parseColor("#94A3B8"));
        etPass.setTextColor(Color.WHITE);
        etPass.setInputType(InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPass.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        etPass.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable inBg = new GradientDrawable();
        inBg.setCornerRadius(dp(8));
        inBg.setColor(Color.parseColor("#132238"));
        inBg.setStroke(dp(1), Color.parseColor("#334F73"));
        etPass.setBackground(inBg);
        etPass.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        pasteRow.addView(etPass);

        Button btnOnePressPaste = new Button(this);
        btnOnePressPaste.setText("PASTE");
        btnOnePressPaste.setTextColor(Color.parseColor("#040B14"));
        btnOnePressPaste.setTypeface(null, Typeface.BOLD);
        GradientDrawable pBg = new GradientDrawable();
        pBg.setCornerRadius(dp(8));
        pBg.setColor(Color.parseColor("#38BDF8"));
        btnOnePressPaste.setBackground(pBg);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(82), dp(46));
        pLp.setMargins(dp(6), 0, 0, 0);
        btnOnePressPaste.setLayoutParams(pLp);
        btnOnePressPaste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData clip = cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getText() != null) {
                    etPass.setText(clip.getItemAt(0).getText().toString().replace(" ", "").trim());
                    Toast.makeText(this, "Code Pasted!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        pasteRow.addView(btnOnePressPaste);
        card.addView(pasteRow);

        EditText etPin = new EditText(this);
        etPin.setHint("3. Set 4-Digit Security PIN (For App & Delete Lock)");
        etPin.setHintTextColor(Color.parseColor("#94A3B8"));
        etPin.setTextColor(Color.WHITE);
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etPin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        etPin.setPadding(dp(12), dp(10), dp(12), dp(10));
        etPin.setBackground(inBg);
        LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        pinLp.setMargins(0, dp(2), 0, dp(10));
        etPin.setLayoutParams(pinLp);
        card.addView(etPin);

        Button btnConfirm = makeButton("VERIFY & LOCK FOREVER", "#D4AF37");
        btnConfirm.setTextColor(Color.parseColor("#040B14"));
        btnConfirm.setOnClickListener(v -> {
            String gm = prefs.getString("sender_gmail", "");
            String ap = etPass.getText().toString().replace(" ", "").trim();
            String pn = etPin.getText().toString().trim();

            if (gm.isEmpty() || ap.length() < 16 || pn.length() != 4) {
                Toast.makeText(this, "Connect Gmail, Paste 16-Digit Code & Set 4-Digit PIN!", Toast.LENGTH_SHORT).show();
                return;
            }

            prefs.edit()
                    .putString("app_password", ap)
                    .putString("master_pin", pn)
                    .putBoolean("setup_permanent_locked", true)
                    .putBoolean("monitor_active", true)
                    .apply();

            activateAllProtections();
            EmailDispatcher.sendCallAlert(this, "LIFETIME SYSTEM ARMED", "Telecom Call Shield Locked & Active 24/7");
            isSessionUnlocked = true;
            renderScreen();
        });
        card.addView(btnConfirm);
        rootLayout.addView(card);
    }

    private void showPinScreen(String gmail, String savedPin) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor("#0A1526"));
        bg.setStroke(dp(1), Color.parseColor(isUninstallCheck ? "#EF4444" : "#D4AF37"));
        card.setBackground(bg);
        card.setPadding(dp(18), dp(20), dp(18), dp(20));

        TextView tv = new TextView(this);
        tv.setText(isUninstallCheck
                ? "UNINSTALL BLOCKED!\nEnter 4-Digit PIN to Unlock Delete Option"
                : "SECURITY LOCKED\nEnter 4-Digit PIN\n" + gmail);
        tv.setTextColor(isUninstallCheck ? Color.parseColor("#FCA5A5") : Color.WHITE);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(4), 0, dp(14));
        card.addView(tv);

        EditText etPin = new EditText(this);
        etPin.setHint("Enter 4-Digit PIN");
        etPin.setHintTextColor(Color.parseColor("#94A3B8"));
        etPin.setTextColor(Color.WHITE);
        etPin.setGravity(Gravity.CENTER);
        etPin.setTextSize(18);
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etPin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        etPin.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable inBg = new GradientDrawable();
        inBg.setCornerRadius(dp(8));
        inBg.setColor(Color.parseColor("#132238"));
        inBg.setStroke(dp(1), Color.parseColor("#334F73"));
        etPin.setBackground(inBg);
        card.addView(etPin);

        Button btnUnlock = makeButton("CONFIRM PIN", "#10B981");
        btnUnlock.setOnClickListener(v -> {
            if (etPin.getText().toString().trim().equals(savedPin)) {
                isSessionUnlocked = true;
                if (isUninstallCheck && dpm != null && dpm.isAdminActive(adminComponent)) {
                    dpm.removeActiveAdmin(adminComponent);
                    Toast.makeText(this, "PIN Verified! Uninstall Lock Released.", Toast.LENGTH_LONG).show();
                }
                isUninstallCheck = false;
                renderScreen();
            } else {
                Toast.makeText(this, "WRONG PIN!", Toast.LENGTH_SHORT).show();
                etPin.setText("");
            }
        });
        card.addView(btnUnlock);
        rootLayout.addView(card);
    }

    private void showOnlySingleRoundButton(String gmail) {
        boolean isActive = prefs.getBoolean("monitor_active", false);

        Button singleRoundButton = new Button(this);
        singleRoundButton.setText(isActive
                ? "LIFETIME ACTIVE\n\n24/7 BACKGROUND GUARD\n(TAP TO STOP)"
                : "TAP TO START\nLIFETIME MONITOR\n\n24/7 BACKGROUND GUARD");
        singleRoundButton.setTextColor(Color.WHITE);
        singleRoundButton.setTextSize(14);
        singleRoundButton.setTypeface(null, Typeface.BOLD);
        singleRoundButton.setGravity(Gravity.CENTER);
        singleRoundButton.setBackground(new RadarOrbDrawable(isActive));

        LinearLayout.LayoutParams orbLp = new LinearLayout.LayoutParams(dp(260), dp(260));
        orbLp.gravity = Gravity.CENTER;
        orbLp.setMargins(0, dp(8), 0, dp(24));
        singleRoundButton.setLayoutParams(orbLp);

        singleRoundButton.setOnClickListener(v -> {
            if (isActive) {
                prefs.edit().putBoolean("monitor_active", false).apply();
                stopService(new Intent(this, LifetimeCallGuardService.class));
                if (dpm != null && dpm.isAdminActive(adminComponent)) {
                    try { dpm.removeActiveAdmin(adminComponent); } catch (Exception ignored) {}
                }
                Toast.makeText(this, "Lifetime Monitor Stopped", Toast.LENGTH_SHORT).show();
            } else {
                prefs.edit().putBoolean("monitor_active", true).apply();
                activateAllProtections();
                EmailDispatcher.sendCallAlert(this, "SYSTEM ARMED", "Lifetime 2-Way Call Monitor Started");
                Toast.makeText(this, "Lifetime Monitor Active 24/7!", Toast.LENGTH_SHORT).show();
            }
            renderScreen();
        });

        rootLayout.addView(singleRoundButton);

        TextView tvPill = new TextView(this);
        tvPill.setText("🔒 LOCKED GMAIL • UNINSTALL PIN PROTECTED\n" + gmail);
        tvPill.setTextColor(Color.parseColor("#F5D06F"));
        tvPill.setTextSize(11);
        tvPill.setTypeface(null, Typeface.BOLD);
        tvPill.setGravity(Gravity.CENTER);
        tvPill.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(22));
        pillBg.setColor(Color.parseColor("#0A1526"));
        pillBg.setStroke(dp(1), Color.parseColor("#D4AF37"));
        tvPill.setBackground(pillBg);
        rootLayout.addView(tvPill);
    }

    private static class RadarOrbDrawable extends Drawable {
        private final boolean active;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        RadarOrbDrawable(boolean active) {
            this.active = active;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            float cx = getBounds().exactCenterX();
            float cy = getBounds().exactCenterY();
            float r = Math.min(cx, cy) - 8f;

            // Outer glowing ring
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(10f);
            paint.setColor(Color.parseColor(active ? "#22C55E" : "#D4AF37"));
            canvas.drawCircle(cx, cy, r, paint);

            // Inner metallic radar gradient
            paint.setStyle(Paint.Style.FILL);
            int innerColor = Color.parseColor(active ? "#10B981" : "#1E3A5F");
            int outerColor = Color.parseColor(active ? "#062C22" : "#081220");
            paint.setShader(new RadialGradient(cx, cy, r - 12f, innerColor, outerColor, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r - 12f, paint);
            paint.setShader(null);

            // Gold radar tick ring
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(Color.parseColor("#F5D06F"));
            canvas.drawCircle(cx, cy, r - 24f, paint);
            for (int deg = 0; deg < 360; deg += 10) {
                double rad = Math.toRadians(deg);
                float x1 = (float) (cx + (r - 24f) * Math.cos(rad));
                float y1 = (float) (cy + (r - 24f) * Math.sin(rad));
                float x2 = (float) (cx + (r - 36f) * Math.cos(rad));
                float y2 = (float) (cy + (r - 36f) * Math.sin(rad));
                canvas.drawLine(x1, y1, x2, y2, paint);
            }
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(@Nullable ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private void activateAllProtections() {
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.PROCESS_OUTGOING_CALLS,
                Manifest.permission.READ_CONTACTS
        }, 201);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                try {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception ignored) {}
            }
        }

        if (dpm != null && !dpm.isAdminActive(adminComponent)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Protects Telecom Call Shield from unauthorized deletion without PIN.");
            startActivity(intent);
        }

        if (!isNotificationListenerEnabled()) {
            Toast.makeText(this, "Turn ON 'Telecom Call Shield WhatsApp Guard'", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }

        Intent svc = new Intent(this, LifetimeCallGuardService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
        else startService(svc);
    }

    private boolean isNotificationListenerEnabled() {
        String pkgName = getPackageName();
        final String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (!TextUtils.isEmpty(flat)) {
            for (String name : flat.split(":")) {
                ComponentName cn = ComponentName.unflattenFromString(name);
                if (cn != null && TextUtils.equals(pkgName, cn.getPackageName())) return true;
            }
        }
        return false;
    }

    private Button makeButton(String text, String bgHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTypeface(null, Typeface.BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        bg.setColor(Color.parseColor(bgHex));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs.getBoolean("monitor_active", false)) {
            Intent svc = new Intent(this, LifetimeCallGuardService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
            else startService(svc);
        }
        renderScreen();
    }
}
