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
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.CheckBox;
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

    private int bgColor;
    private int cardColor;
    private int totalCardColor;
    private int textColor;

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
        if (isDark) {
            bgColor = Color.rgb(5, 8, 18);
            cardColor = Color.rgb(20, 75, 180);
            totalCardColor = Color.rgb(12, 43, 105);
            textColor = Color.WHITE;
        } else {
            bgColor = Color.rgb(244, 247, 252);
            cardColor = Color.rgb(25, 95, 210);
            totalCardColor = Color.rgb(214, 228, 250);
            textColor = Color.rgb(12, 20, 38);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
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
        // Top ~2 in (120dp), Bottom ~1 in (64dp)
        root.setPadding(dp(16), dp(120), dp(16), dp(64));
        root.setBackgroundColor(bgColor);

        scroll.addView(root);
        setContentView(scroll);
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

        TextView logo = makeText("📖", 42, true, textColor);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView title = makeText("Daily Reading Tracker", 24, true, textColor);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = makeText("दररोज सकाळी 3 • संध्याकाळी 4 अध्याय", 14, false, textColor);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(6), 0, dp(16));
        root.addView(subtitle);

        // Mode & Reminder Quick Controls
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBackground(shape(totalCardColor, 12));
        controls.setPadding(dp(12), dp(10), dp(12), dp(10));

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

        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        controls.addView(modeSwitch, switchParams);

        int hour = prefs.getInt("reminder_hour", 7);
        int minute = prefs.getInt("reminder_minute", 0);
        boolean reminderEnabled = prefs.getBoolean("reminder_enabled", false);

        TextView reminderBtn = makeText(
                (reminderEnabled ? "🔔 " : "🔕 ") + String.format("%02d:%02d", hour, minute),
                14, true, Color.WHITE
        );
        reminderBtn.setBackground(shape(cardColor, 10));
        reminderBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        reminderBtn.setOnClickListener(v -> openReminderDialog());
        controls.addView(reminderBtn);

        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        controlsParams.setMargins(0, 0, 0, dp(14));
        root.addView(controls, controlsParams);

        // Months Grid
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);

        for (int month = 1; month <= 12; month++) {
            final int selectedMonth = month;

            TextView tile = makeText(month + " महिना", 14, true, Color.WHITE);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(shape(cardColor, 12));
            tile.setPadding(dp(3), dp(18), dp(3), dp(18));
            tile.setOnClickListener(v -> showMonth(selectedMonth));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(76);
            params.columnSpec = GridLayout.spec((month - 1) % 4, 1f);
            params.rowSpec = GridLayout.spec((month - 1) / 4);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(tile, params);
        }
        root.addView(grid);

        // Total Reading
        TextView totalTitle = makeText("एकूण वाचन", 18, true, textColor);
        totalTitle.setGravity(Gravity.CENTER);
        totalTitle.setPadding(0, dp(22), 0, dp(6));
        root.addView(totalTitle);

        TextView count = makeText(completedChapters() + " अध्याय पूर्ण", 16, true, textColor);
        count.setGravity(Gravity.CENTER);
        count.setBackground(shape(totalCardColor, 12));
        count.setPadding(dp(12), dp(14), dp(12), dp(14));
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

        TextView back = makeText("← मागे", 16, true, textColor);
        back.setPadding(dp(8), dp(8), dp(8), dp(14));
        back.setOnClickListener(v -> showHome());
        root.addView(back);

        TextView title = makeText(month + " महिना", 24, true, textColor);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, dp(16));
        root.addView(title);

        int startDay = (month - 1) * 30 + 1;
        int endDay = month == 12 ? 365 : month * 30;

        for (int day = startDay; day <= endDay; day++) {
            final int d = day;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(5), dp(5), dp(5));
            row.setBackground(shape(cardColor, 10));

            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(66)
            );
            rowParams.setMargins(0, dp(4), 0, dp(4));
            root.addView(row, rowParams);

            TextView dayTitle = makeText("दिवस " + day, 13, true, Color.WHITE);
            dayTitle.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(dayTitle, new LinearLayout.LayoutParams(
                    dp(68), LinearLayout.LayoutParams.MATCH_PARENT
            ));

            CheckBox morning = new CheckBox(this);
            morning.setText("सकाळ\n3 अध्याय");
            morning.setTextColor(Color.WHITE);
            morning.setTextSize(11);
            morning.setButtonTintList(ColorStateList.valueOf(Color.WHITE));
            morning.setChecked(prefs.getBoolean("m" + d, false));
            row.addView(morning, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
            ));
            attachConfirmation(morning, "m" + d);

            CheckBox evening = new CheckBox(this);
            evening.setText("संध्याकाळ\n4 अध्याय");
            evening.setTextColor(Color.WHITE);
            evening.setTextSize(11);
            evening.setButtonTintList(ColorStateList.valueOf(Color.WHITE));
            evening.setChecked(prefs.getBoolean("e" + d, false));
            row.addView(evening, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
            ));
            attachConfirmation(evening, "e" + d);
        }
    }

    private void attachConfirmation(CheckBox box, String key) {
        final boolean[] changing = {false};

        box.setOnCheckedChangeListener((button, checked) -> {
            if (changing[0]) return;

            if (checked) {
                prefs.edit().putBoolean(key, true).apply();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("वाचनाची टिक काढायची?")
                        .setMessage("ही वाचनाची नोंद काढायची आहे का?")
                        .setPositiveButton("हो", (dialog, which) ->
                                prefs.edit().putBoolean(key, false).apply())
                        .setNegativeButton("नाही", (dialog, which) -> {
                            changing[0] = true;
                            box.setChecked(true);
                            changing[0] = false;
                        })
                        .setOnCancelListener(dialog -> {
                            changing[0] = true;
                            box.setChecked(true);
                            changing[0] = false;
                        })
                        .show();
            }
        });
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
