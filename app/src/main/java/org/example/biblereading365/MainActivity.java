package org.example.biblereading365;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "BibleProgress";
    private static final String CHANNEL_ID = "reading_reminder_channel";
    private static final int REMINDER_REQUEST_CODE = 1001;
    private static final int TRACKER_YEAR = 2026;

    private static final String[] MONTH_NAMES = {
            "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
            "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    };

    private int bgColor;
    private int cardColor;
    private int totalCardColor;
    private int textColor;
    private int accentCyan;
    private int accentGreen;
    private int surfaceDark;
    private int borderIdle;

    private LinearLayout root;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        applyThemeColors();
        createNotificationChannel();
        showHome();
    }

    private void applyThemeColors() {
        boolean isDark = prefs.getBoolean("dark_mode", true);
        accentCyan = Color.rgb(0, 229, 255);
        accentGreen = Color.rgb(16, 185, 129);
        if (isDark) {
            bgColor = Color.rgb(6, 9, 19);
            surfaceDark = Color.rgb(13, 20, 38);
            borderIdle = Color.rgb(30, 41, 59);
            cardColor = Color.rgb(2, 132, 199);
            totalCardColor = Color.rgb(12, 43, 105);
            textColor = Color.WHITE;
        } else {
            bgColor = Color.rgb(241, 245, 249);
            surfaceDark = Color.rgb(226, 232, 240);
            borderIdle = Color.rgb(148, 163, 184);
            cardColor = Color.rgb(2, 132, 199);
            totalCardColor = Color.rgb(203, 213, 225);
            textColor = Color.rgb(15, 23, 42);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        return futuristicShape(color, radius, Color.TRANSPARENT, 0);
    }

    private GradientDrawable futuristicShape(int fillColor, int radius, int strokeColor, int strokeDp) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fillColor);
        bg.setCornerRadius(dp(radius));
        if (strokeDp > 0) {
            bg.setStroke(dp(strokeDp), strokeColor);
        }
        return bg;
    }

    private TextView makeText(String value, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private void prepareScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(28), dp(12), dp(24));
        root.setBackgroundColor(bgColor);

        scroll.addView(root);
        setContentView(scroll);
    }

    private int daysInMonth(int month) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, TRACKER_YEAR);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    private int globalDayOfYear(int month, int dayOfMonth) {
        int total = 0;
        for (int m = 1; m < month; m++) {
            total += daysInMonth(m);
        }
        return total + dayOfMonth;
    }

    private int completedChapters() {
        int total = 0;
        for (int day = 1; day <= 365; day++) {
            if (prefs.getBoolean("m" + day, false)) total += 3;
            if (prefs.getBoolean("e" + day, false)) total += 4;
        }
        return total;
    }

    private void showHome() {
        prepareScreen();

        TextView logo = makeText("📖", 34, true, textColor);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView title = makeText("Daily Reading Tracker", 22, true, textColor);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = makeText("दररोज सकाळी 3 • संध्याकाळी 4 अध्याय", 13, false, accentCyan);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(4), 0, dp(12));
        root.addView(subtitle);

        // Mode & Reminder Quick Controls
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBackground(futuristicShape(surfaceDark, 12, accentCyan, 1));
        controls.setPadding(dp(12), dp(8), dp(12), dp(8));

        Switch modeSwitch = new Switch(this);
        boolean isDark = prefs.getBoolean("dark_mode", true);
        modeSwitch.setChecked(isDark);
        modeSwitch.setText(isDark ? "Dark मोड" : "Light मोड");
        modeSwitch.setTextColor(textColor);
        modeSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean("dark_mode", checked).apply();
            applyThemeColors();
            showHome();
        });

        controls.addView(modeSwitch, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        int hour = prefs.getInt("reminder_hour", 7);
        int minute = prefs.getInt("reminder_minute", 0);
        boolean reminderEnabled = prefs.getBoolean("reminder_enabled", false);

        TextView reminderBtn = makeText(
                (reminderEnabled ? "🔔 " : "🔕 ") + String.format("%02d:%02d", hour, minute),
                13, true, Color.WHITE
        );
        reminderBtn.setBackground(futuristicShape(cardColor, 10, accentCyan, 1));
        reminderBtn.setPadding(dp(10), dp(7), dp(10), dp(7));
        reminderBtn.setOnClickListener(v -> openReminderDialog());
        controls.addView(reminderBtn);

        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        controlsParams.setMargins(0, 0, 0, dp(12));
        root.addView(controls, controlsParams);

        // Months Grid (जानेवारी - डिसेंबर)
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);

        for (int month = 1; month <= 12; month++) {
            final int selectedMonth = month;
            int totalDays = daysInMonth(month);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(futuristicShape(surfaceDark, 12, accentCyan, 1));
            tile.setPadding(dp(6), dp(10), dp(6), dp(10));
            tile.setOnClickListener(v -> showMonth(selectedMonth));

            TextView mName = makeText(MONTH_NAMES[month - 1], 14, true, Color.WHITE);
            TextView mDays = makeText(totalDays + " दिवस", 11, false, accentCyan);
            tile.addView(mName);
            tile.addView(mDays);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(68);
            params.columnSpec = GridLayout.spec((month - 1) % 3, 1f);
            params.rowSpec = GridLayout.spec((month - 1) / 3);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(tile, params);
        }
        root.addView(grid);

        // Total Reading
        TextView totalTitle = makeText("एकूण वाचन", 16, true, textColor);
        totalTitle.setGravity(Gravity.CENTER);
        totalTitle.setPadding(0, dp(16), 0, dp(6));
        root.addView(totalTitle);

        TextView count = makeText(completedChapters() + " अध्याय पूर्ण", 16, true, accentCyan);
        count.setGravity(Gravity.CENTER);
        count.setBackground(futuristicShape(totalCardColor, 12, accentCyan, 1));
        count.setPadding(dp(12), dp(12), dp(12), dp(12));
        root.addView(count);
    }

    private void openReminderDialog() {
        boolean enabled = prefs.getBoolean("reminder_enabled", false);
        int hour = prefs.getInt("reminder_hour", 7);
        int minute = prefs.getInt("reminder_minute", 0);

        String[] options = {
                enabled ? "रिमाइंडर बंद करा" : "रिमाइंडर सुरू करा",
                "वेळ बदला (" + String.format("%02d:%02d", hour, minute) + ")"
        };

        new AlertDialog.Builder(this)
                .setTitle("दैनिक रिमाइंडर")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        boolean nextState = !enabled;
                        prefs.edit().putBoolean("reminder_enabled", nextState).apply();
                        if (nextState) {
                            scheduleReminder(hour, minute);
                            Toast.makeText(this, "रिमाइंडर सुरू केला", Toast.LENGTH_SHORT).show();
                        } else {
                            cancelReminder();
                            Toast.makeText(this, "रिमाइंडर बंद केला", Toast.LENGTH_SHORT).show();
                        }
                        showHome();
                    } else {
                        new TimePickerDialog(this, (view, pickedHour, pickedMinute) -> {
                            prefs.edit()
                                    .putInt("reminder_hour", pickedHour)
                                    .putInt("reminder_minute", pickedMinute)
                                    .putBoolean("reminder_enabled", true)
                                    .apply();
                            scheduleReminder(pickedHour, pickedMinute);
                            Toast.makeText(this, "वेळ सेट झाली", Toast.LENGTH_SHORT).show();
                            showHome();
                        }, hour, minute, true).show();
                    }
                })
                .show();
    }

    private void scheduleReminder(int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent
        );
    }

    private void cancelReminder() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Reading Reminder",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private void showMonth(int month) {
        prepareScreen();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(10));

        TextView back = makeText("← मागे", 15, true, accentCyan);
        back.setPadding(dp(6), dp(6), dp(12), dp(6));
        back.setOnClickListener(v -> showHome());
        header.addView(back);

        TextView title = makeText(MONTH_NAMES[month - 1], 21, true, textColor);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        int totalDays = daysInMonth(month);
        TextView daysBadge = makeText(totalDays + " दि.", 13, true, accentCyan);
        header.addView(daysBadge);

        root.addView(header);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);

        for (int dayOfMonth = 1; dayOfMonth <= totalDays; dayOfMonth++) {
            final int yearDay = Math.min(365, globalDayOfYear(month, dayOfMonth));
            final String mKey = "m" + yearDay;
            final String eKey = "e" + yearDay;

            boolean mDone = prefs.getBoolean(mKey, false);
            boolean eDone = prefs.getBoolean(eKey, false);

            LinearLayout block = new LinearLayout(this);
            block.setOrientation(LinearLayout.VERTICAL);
            block.setPadding(dp(6), dp(6), dp(6), dp(6));
            block.setBackground(futuristicShape(
                    surfaceDark,
                    12,
                    (mDone && eDone) ? accentGreen : ((mDone || eDone) ? accentCyan : borderIdle),
                    (mDone && eDone) ? 2 : 1
            ));

            TextView dayNum = makeText(String.valueOf(dayOfMonth), 13, true, textColor);
            dayNum.setPadding(dp(2), 0, 0, dp(5));
            block.addView(dayNum);

            LinearLayout slots = new LinearLayout(this);
            slots.setOrientation(LinearLayout.HORIZONTAL);

            TextView morningPill = makeText("स 3", 11, true, Color.WHITE);
            morningPill.setGravity(Gravity.CENTER);
            morningPill.setPadding(0, dp(6), 0, dp(6));
            morningPill.setBackground(futuristicShape(
                    mDone ? accentGreen : Color.rgb(22, 32, 56),
                    7,
                    mDone ? accentGreen : accentCyan,
                    1
            ));

            TextView eveningPill = makeText("सं 4", 11, true, Color.WHITE);
            eveningPill.setGravity(Gravity.CENTER);
            eveningPill.setPadding(0, dp(6), 0, dp(6));
            eveningPill.setBackground(futuristicShape(
                    eDone ? accentGreen : Color.rgb(22, 32, 56),
                    7,
                    eDone ? accentGreen : accentCyan,
                    1
            ));

            LinearLayout.LayoutParams mParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            mParams.setMarginEnd(dp(3));

            LinearLayout.LayoutParams eParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            eParams.setMarginStart(dp(3));

            slots.addView(morningPill, mParams);
            slots.addView(eveningPill, eParams);
            block.addView(slots);

            morningPill.setOnClickListener(v -> toggleSlot(month, mKey));
            eveningPill.setOnClickListener(v -> toggleSlot(month, eKey));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = LinearLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec((dayOfMonth - 1) % 3, 1f);
            params.rowSpec = GridLayout.spec((dayOfMonth - 1) / 3);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(block, params);
        }

        root.addView(grid);
    }

    private void toggleSlot(int month, String key) {
        boolean current = prefs.getBoolean(key, false);
        if (!current) {
            prefs.edit().putBoolean(key, true).apply();
            showMonth(month);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("वाचनाची टिक काढायची?")
                    .setMessage("ही वाचनाची नोंद काढायची आहे का?")
                    .setPositiveButton("हो", (dialog, which) -> {
                        prefs.edit().putBoolean(key, false).apply();
                        showMonth(month);
                    })
                    .setNegativeButton("नाही", null)
                    .show();
        }
    }

    public static class ReminderReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Daily Reading Reminder",
                        NotificationManager.IMPORTANCE_DEFAULT
                );
                nm.createNotificationChannel(channel);
            }

            android.app.Notification notification =
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? new android.app.Notification.Builder(context, CHANNEL_ID)
                            : new android.app.Notification.Builder(context))
                            .setSmallIcon(android.R.drawable.ic_popup_reminder)
                            .setContentTitle("दैनिक वाचन रिमाइंडर")
                            .setContentText("आजचे वाचन आणि टिक मार्क पूर्ण करा.")
                            .setAutoCancel(true)
                            .build();

            nm.notify(2001, notification);
        }
    }
}
