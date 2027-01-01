package org.example.biblereading365;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "BibleProgress";
    private static final String CHANNEL_ID = "reading_reminder_channel";
    private static final int REMINDER_REQUEST_CODE = 1001;
    private static final int REQUEST_POST_NOTIFICATIONS = 2002;
    private static final int TRACKER_YEAR = 2027;
    private static final int TOTAL_BIBLE_CHAPTERS = 1189;
    private static final int TOTAL_PLAN_CHAPTERS = 365 * 7;

    private static final String[] MONTH_NAMES = {
            "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
            "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    };

    private static final String[] BIBLE_BOOKS = {
            "उत्पती", "निर्गम", "लेवीय", "गणना", "अनुवाद",
            "यहोशवा", "शास्ते", "रूथ", "1 शमुवेल", "2 शमुवेल",
            "1 राजे", "2 राजे", "1 इतिहास", "2 इतिहास", "एज्रा",
            "नहेम्या", "एस्तेर", "ईयोब", "स्तोत्रसंहिता", "नीतिसूत्रे",
            "उपदेशक", "श्रेष्ठगीत", "यशया", "यिर्मया", "विलापगीत",
            "यहेज्केल", "दानीएल", "होशेय", "योएल", "आमोस",
            "ओबद्या", "योना", "मीखा", "नाहूम", "हबक्कूक",
            "सफन्या", "हाग्गय", "जखऱ्या", "मलाखी",
            "मत्तय", "मार्क", "लूक", "योहान", "प्रेषितांची कृत्ये",
            "रोम", "1 करिंथ", "2 करिंथ", "गलती", "इफिस",
            "फिलिप्पै", "कलस्सै", "1 थेस्सलनीका", "2 थेस्सलनीका", "1 तीमथ्य",
            "2 तीमथ्य", "तीतुस", "फिलेमोन", "इब्री", "याकोब",
            "1 पेत्र", "2 पेत्र", "1 योहान", "2 योहान", "3 योहान",
            "यहूदा", "प्रकटीकरण"
    };

    private static final int[] BIBLE_CHAPTERS = {
            50, 40, 27, 36, 34,
            24, 21, 4, 31, 24,
            22, 25, 29, 36, 10,
            13, 10, 42, 150, 31,
            12, 8, 66, 52, 5,
            48, 12, 14, 3, 9,
            1, 4, 7, 3, 3,
            3, 2, 14, 4,
            28, 16, 24, 21, 28,
            16, 16, 13, 6, 6,
            4, 4, 5, 3, 6,
            4, 3, 1, 13, 5,
            5, 3, 5, 1, 1,
            1, 22
    };

    private String currentTheme;
    private int bgTopColor;
    private int bgBottomColor;
    private int headerBgColor;
    private int cardColor;
    private int totalCardColor;
    private int slotIdleColor;
    private int slotDoneColor;
    private int todayCardColor;
    private int textColor;
    private int accentCyan;
    private int accentGreen;
    private int accentGold;
    private int surfaceDark;
    private int borderIdle;

    private LinearLayout screenContainer;
    private LinearLayout headerContainer;
    private ScrollView scrollView;
    private LinearLayout root;
    private SharedPreferences prefs;
    private boolean isOnMonthScreen = false;
    private int activeMonth = 1;
    private int activeDay = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        applyThemeColors();
        createNotificationChannel(this);
        ensureNotificationPermission();
        showHome();
    }

    @Override
    public void onBackPressed() {
        if (isOnMonthScreen) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(
                    this,
                    granted ? "नोटिफिकेशन परवानगी मिळाली" : "सेटिंग्जमधून नोटिफिकेशन चालू करा",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_POST_NOTIFICATIONS
                );
            }
        }
    }

    private String resolveThemeName() {
        String saved = prefs.getString("theme_name", null);
        if (saved != null) return saved;
        return prefs.getBoolean("dark_mode", true) ? "cyan" : "light";
    }

    private String themeLabel(String theme) {
        switch (theme) {
            case "emerald":
                return "Emerald";
            case "gold":
                return "Royal Gold";
            case "light":
                return "Clean Light";
            case "cyan":
            default:
                return "Cyber Cyan";
        }
    }

    private void applyThemeColors() {
        currentTheme = resolveThemeName();
        accentGreen = Color.rgb(16, 185, 129);
        accentGold = Color.rgb(250, 204, 21);

        switch (currentTheme) {
            case "emerald":
                accentCyan = Color.rgb(52, 211, 153);
                bgTopColor = Color.rgb(7, 29, 24);
                bgBottomColor = Color.rgb(3, 10, 9);
                headerBgColor = Color.rgb(6, 23, 19);
                surfaceDark = Color.rgb(12, 37, 31);
                borderIdle = Color.rgb(28, 74, 62);
                cardColor = Color.rgb(5, 150, 105);
                totalCardColor = Color.rgb(10, 56, 44);
                slotIdleColor = Color.rgb(10, 31, 26);
                slotDoneColor = Color.rgb(11, 74, 54);
                todayCardColor = Color.rgb(21, 52, 42);
                textColor = Color.WHITE;
                break;

            case "gold":
                accentCyan = Color.rgb(251, 191, 36);
                bgTopColor = Color.rgb(36, 26, 9);
                bgBottomColor = Color.rgb(10, 7, 3);
                headerBgColor = Color.rgb(28, 20, 7);
                surfaceDark = Color.rgb(38, 29, 14);
                borderIdle = Color.rgb(92, 69, 28);
                cardColor = Color.rgb(180, 120, 14);
                totalCardColor = Color.rgb(69, 46, 12);
                slotIdleColor = Color.rgb(29, 22, 10);
                slotDoneColor = Color.rgb(22, 71, 54);
                todayCardColor = Color.rgb(64, 47, 17);
                textColor = Color.WHITE;
                break;

            case "light":
                accentCyan = Color.rgb(2, 132, 199);
                bgTopColor = Color.rgb(248, 250, 252);
                bgBottomColor = Color.rgb(203, 213, 225);
                headerBgColor = Color.rgb(241, 245, 249);
                surfaceDark = Color.rgb(255, 255, 255);
                borderIdle = Color.rgb(148, 163, 184);
                cardColor = Color.rgb(2, 132, 199);
                totalCardColor = Color.rgb(219, 234, 254);
                slotIdleColor = Color.rgb(226, 232, 240);
                slotDoneColor = Color.rgb(16, 185, 129);
                todayCardColor = Color.rgb(254, 249, 195);
                textColor = Color.rgb(15, 23, 42);
                break;

            case "cyan":
            default:
                currentTheme = "cyan";
                accentCyan = Color.rgb(0, 229, 255);
                bgTopColor = Color.rgb(9, 22, 48);
                bgBottomColor = Color.rgb(4, 6, 14);
                headerBgColor = Color.rgb(8, 18, 38);
                surfaceDark = Color.rgb(13, 20, 38);
                borderIdle = Color.rgb(30, 41, 59);
                cardColor = Color.rgb(2, 132, 199);
                totalCardColor = Color.rgb(12, 43, 105);
                slotIdleColor = Color.rgb(16, 26, 48);
                slotDoneColor = Color.rgb(11, 59, 46);
                todayCardColor = Color.rgb(24, 34, 62);
                textColor = Color.WHITE;
                break;
        }
    }

    private GradientDrawable screenGradient() {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bgTopColor, bgBottomColor}
        );
        gd.setCornerRadius(0f);
        return gd;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int topPad = Math.max(dp(44), (int) (screenHeight * 0.065f));
        int bottomPad = Math.max(dp(32), (int) (screenHeight * 0.045f));

        screenContainer = new LinearLayout(this);
        screenContainer.setOrientation(LinearLayout.VERTICAL);
        screenContainer.setBackground(screenGradient());
        screenContainer.setPadding(dp(12), topPad, dp(12), 0);

        headerContainer = new LinearLayout(this);
        headerContainer.setOrientation(LinearLayout.VERTICAL);
        headerContainer.setBackgroundColor(isOnMonthScreen ? headerBgColor : Color.TRANSPARENT);
        screenContainer.addView(headerContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        root.setPadding(0, dp(4), 0, bottomPad);

        scrollView.addView(root);
        screenContainer.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        setContentView(screenContainer);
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

    private int getTodayYearDay() {
        Calendar now = Calendar.getInstance();
        int m = Math.min(12, Math.max(1, now.get(Calendar.MONTH) + 1));
        int d = Math.min(daysInMonth(m), Math.max(1, now.get(Calendar.DAY_OF_MONTH)));
        return Math.min(365, globalDayOfYear(m, d));
    }

    private int getCurrentMonthIndex() {
        Calendar now = Calendar.getInstance();
        return Math.min(12, Math.max(1, now.get(Calendar.MONTH) + 1));
    }

    private int getCompletedDaysInMonth(int month) {
        int totalDays = daysInMonth(month);
        int done = 0;
        for (int dayOfMonth = 1; dayOfMonth <= totalDays; dayOfMonth++) {
            int yearDay = Math.min(365, globalDayOfYear(month, dayOfMonth));
            if (prefs.getBoolean("m" + yearDay, false) && prefs.getBoolean("e" + yearDay, false)) {
                done++;
            }
        }
        return done;
    }

    private String formatOverallPercent(int doneChapters, int totalChapters) {
        if (doneChapters <= 0 || totalChapters <= 0) return "0%";
        double pct = (doneChapters * 100.0) / totalChapters;
        if (pct < 1.0) {
            return String.format(Locale.US, "%.1f%%", pct);
        }
        return Math.round(pct) + "%";
    }

    private int completedChapters() {
        int total = 0;
        for (int day = 1; day <= 365; day++) {
            if (prefs.getBoolean("m" + day, false)) total += 3;
            if (prefs.getBoolean("e" + day, false)) total += 4;
        }
        return total;
    }

    private boolean isDayCompleted(int day) {
        return prefs.getBoolean("m" + day, false) && prefs.getBoolean("e" + day, false);
    }

    private int currentStreak(int todayDay) {
        int streak = 0;
        int cursor = Math.min(365, Math.max(1, todayDay));
        if (!isDayCompleted(cursor) && cursor > 1) {
            cursor--;
        }
        while (cursor >= 1 && isDayCompleted(cursor)) {
            streak++;
            cursor--;
        }
        return streak;
    }

    private int bestStreak() {
        int best = 0;
        int run = 0;
        for (int day = 1; day <= 365; day++) {
            if (isDayCompleted(day)) {
                run++;
                if (run > best) best = run;
            } else {
                run = 0;
            }
        }
        return best;
    }

    private int backlogDays() {
        int todayDay = getTodayYearDay();
        int pending = 0;
        for (int day = 1; day <= todayDay; day++) {
            if (!isDayCompleted(day)) {
                pending++;
            }
        }
        return pending;
    }

    private String formatChapterRange(String book, int startCh, int endCh) {
        if (startCh == endCh) {
            return book + " " + startCh;
        }
        return book + " " + startCh + "-" + endCh;
    }

    private String getReadingRange(int startGlobalChapter, int count) {
        StringBuilder sb = new StringBuilder();
        int remaining = count;
        int cursor = startGlobalChapter;

        while (remaining > 0) {
            int idx = cursor % TOTAL_BIBLE_CHAPTERS;
            int bookIdx = 0;
            int acc = 0;

            while (bookIdx < BIBLE_BOOKS.length - 1 && acc + BIBLE_CHAPTERS[bookIdx] <= idx) {
                acc += BIBLE_CHAPTERS[bookIdx];
                bookIdx++;
            }

            int bookChapters = BIBLE_CHAPTERS[bookIdx];
            int startCh = (idx - acc) + 1;
            int availableInBook = bookChapters - startCh + 1;
            int take = Math.min(remaining, availableInBook);
            int endCh = startCh + take - 1;

            if (sb.length() > 0) {
                sb.append(" + ");
            }
            sb.append(formatChapterRange(BIBLE_BOOKS[bookIdx], startCh, endCh));

            cursor += take;
            remaining -= take;
        }

        return sb.toString();
    }

    private void jumpToToday() {
        Calendar now = Calendar.getInstance();
        int m = Math.min(12, Math.max(1, now.get(Calendar.MONTH) + 1));
        int d = Math.min(daysInMonth(m), Math.max(1, now.get(Calendar.DAY_OF_MONTH)));
        showMonth(m, d);
    }

    private void openThemePickerDialog() {
        final String[] keys = {"cyan", "emerald", "gold", "light"};
        final String[] labels = {
                "Cyber Cyan (गडद निळा ग्रेडियंट)",
                "Emerald (गडद हिरवा ग्रेडियंट)",
                "Royal Gold (सोनेरी-तपकिरी ग्रेडियंट)",
                "Clean Light (स्वच्छ पांढरा ग्रेडियंट)"
        };

        int checked = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(currentTheme)) {
                checked = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("थीम निवडा")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    String chosen = keys[which];
                    boolean isDark = !"light".equals(chosen);
                    prefs.edit()
                            .putString("theme_name", chosen)
                            .putBoolean("dark_mode", isDark)
                            .apply();
                    applyThemeColors();
                    dialog.dismiss();
                    if (isOnMonthScreen) {
                        showMonth(activeMonth, activeDay);
                    } else {
                        showHome();
                    }
                })
                .setNegativeButton("बंद करा", null)
                .show();
    }

    private void showHome() {
        isOnMonthScreen = false;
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

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBackground(futuristicShape(surfaceDark, 12, accentCyan, 1));
        controls.setPadding(dp(12), dp(8), dp(12), dp(8));

        Switch modeSwitch = new Switch(this);
        boolean isDark = !"light".equals(currentTheme);
        modeSwitch.setChecked(isDark);
        modeSwitch.setText(isDark ? "Dark मोड" : "Light मोड");
        modeSwitch.setTextColor(textColor);
        modeSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
            String nextTheme = checked ? "cyan" : "light";
            prefs.edit()
                    .putString("theme_name", nextTheme)
                    .putBoolean("dark_mode", checked)
                    .apply();
            applyThemeColors();
            showHome();
        });

        controls.addView(modeSwitch, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView themeBtn = makeText("🎨 " + themeLabel(currentTheme), 12, true, textColor);
        themeBtn.setBackground(futuristicShape(headerBgColor, 10, accentGold, 1));
        themeBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
        themeBtn.setOnClickListener(v -> openThemePickerDialog());

        LinearLayout.LayoutParams themeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        themeParams.setMarginEnd(dp(6));
        controls.addView(themeBtn, themeParams);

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
        controlsParams.setMargins(0, 0, 0, dp(10));
        root.addView(controls, controlsParams);

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView todayBtn = makeText("📅 आजचे वाचन", 13, true, Color.WHITE);
        todayBtn.setGravity(Gravity.CENTER);
        todayBtn.setBackground(futuristicShape(cardColor, 10, accentCyan, 1));
        todayBtn.setPadding(dp(10), dp(8), dp(10), dp(8));
        todayBtn.setOnClickListener(v -> jumpToToday());

        LinearLayout.LayoutParams todayParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        todayParams.setMarginEnd(dp(4));

        TextView backupBtn = makeText("💾 बॅकअप / रिस्टोर", 13, true, textColor);
        backupBtn.setGravity(Gravity.CENTER);
        backupBtn.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        backupBtn.setPadding(dp(10), dp(8), dp(10), dp(8));
        backupBtn.setOnClickListener(v -> openBackupRestoreDialog());

        LinearLayout.LayoutParams backupParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        backupParams.setMarginStart(dp(4));

        quickRow.addView(todayBtn, todayParams);
        quickRow.addView(backupBtn, backupParams);

        LinearLayout.LayoutParams quickParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        quickParams.setMargins(0, 0, 0, dp(12));
        root.addView(quickRow, quickParams);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);

        int currentMonth = getCurrentMonthIndex();

        for (int month = 1; month <= 12; month++) {
            final int selectedMonth = month;
            int totalDays = daysInMonth(month);
            int doneDays = getCompletedDaysInMonth(month);
            boolean isCurrentMonth = (month == currentMonth);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(futuristicShape(
                    isCurrentMonth ? todayCardColor : surfaceDark,
                    12,
                    isCurrentMonth ? accentGold : (doneDays == totalDays ? accentGreen : accentCyan),
                    isCurrentMonth ? 2 : 1
            ));
            tile.setPadding(dp(6), dp(7), dp(6), dp(7));
            tile.setOnClickListener(v -> showMonth(selectedMonth, 1));

            TextView mName = makeText(
                    (isCurrentMonth ? "★ " : "") + MONTH_NAMES[month - 1],
                    13, true, isCurrentMonth ? accentGold : textColor
            );
            TextView mDays = makeText(doneDays + "/" + totalDays + " पूर्ण", 10, false, accentCyan);
            mDays.setPadding(0, dp(1), 0, dp(4));

            // बारीक प्रोग्रेस बार
            LinearLayout barTrack = new LinearLayout(this);
            barTrack.setOrientation(LinearLayout.HORIZONTAL);
            barTrack.setBackground(futuristicShape(borderIdle, 4, Color.TRANSPARENT, 0));

            float ratio = totalDays > 0 ? Math.min(1f, Math.max(0f, (float) doneDays / totalDays)) : 0f;
            if (ratio > 0f) {
                View barFill = new View(this);
                barFill.setBackground(futuristicShape(
                        doneDays == totalDays ? accentGreen : (isCurrentMonth ? accentGold : accentCyan),
                        4, Color.TRANSPARENT, 0
                ));
                barTrack.addView(barFill, new LinearLayout.LayoutParams(0, dp(4), ratio));
            }
            if (ratio < 1f) {
                View barEmpty = new View(this);
                barTrack.addView(barEmpty, new LinearLayout.LayoutParams(0, dp(4), 1f - ratio));
            }

            tile.addView(mName);
            tile.addView(mDays);

            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(4)
            );
            barParams.setMargins(dp(4), 0, dp(4), 0);
            tile.addView(barTrack, barParams);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(68);
            params.columnSpec = GridLayout.spec((month - 1) % 3, 1f);
            params.rowSpec = GridLayout.spec((month - 1) / 3);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(tile, params);
        }
        root.addView(grid);

        TextView totalTitle = makeText("एकूण वाचन", 16, true, textColor);
        totalTitle.setGravity(Gravity.CENTER);
        totalTitle.setPadding(0, dp(12), 0, dp(6));
        root.addView(totalTitle);

        int doneChapters = completedChapters();
        String percentText = formatOverallPercent(doneChapters, TOTAL_PLAN_CHAPTERS);

        int todayYearDay = getTodayYearDay();
        int curStreak = currentStreak(todayYearDay);
        int maxStreak = bestStreak();
        int pendingDays = backlogDays();

        LinearLayout totalCard = new LinearLayout(this);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setBackground(futuristicShape(totalCardColor, 12, accentCyan, 1));
        totalCard.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView count = makeText(doneChapters + " अध्याय पूर्ण", 16, true, textColor);
        count.setGravity(Gravity.CENTER);
        totalCard.addView(count);

        TextView meta = makeText(
                doneChapters + " / " + TOTAL_PLAN_CHAPTERS + " अध्याय (" + percentText + ") • 66 पुस्तके",
                12, false, accentCyan
        );
        meta.setGravity(Gravity.CENTER);
        meta.setPadding(0, dp(4), 0, 0);
        totalCard.addView(meta);

        TextView streakText = makeText(
                "🔥 सलग " + curStreak + " दिवस • सर्वोत्तम " + maxStreak + " दिवस",
                12, true, accentGreen
        );
        streakText.setGravity(Gravity.CENTER);
        streakText.setPadding(0, dp(6), 0, 0);
        totalCard.addView(streakText);

        TextView backlogText = makeText(
                pendingDays == 0
                        ? "✅ बॅकलॉग नाही • वेळापत्रकानुसार चालू"
                        : "⏳ बॅकलॉग: " + pendingDays + " दिवस (अतिरिक्त ~" + (pendingDays * 7) + " अध्याय)",
                11, false, pendingDays == 0 ? accentGreen : accentGold
        );
        backlogText.setGravity(Gravity.CENTER);
        backlogText.setPadding(0, dp(4), 0, 0);
        totalCard.addView(backlogText);

        root.addView(totalCard);
    }

    private void openBackupRestoreDialog() {
        String[] options = {
                "JSON क्लिपबोर्डवर कॉपी करा",
                "JSON शेअर करा",
                "JSON पेस्ट करून रिस्टोर करा",
                "सर्व टिक रीसेट करा"
        };

        new AlertDialog.Builder(this)
                .setTitle("डेटा बॅकअप आणि रिस्टोर")
                .setItems(options, (dialog, which) -> {
                    String json = exportProgressJson();
                    if (which == 0) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("BibleReading365Backup", json));
                            Toast.makeText(this, "JSON बॅकअप कॉपी झाला", Toast.LENGTH_SHORT).show();
                        }
                    } else if (which == 1) {
                        Intent share = new Intent(Intent.ACTION_SEND);
                        share.setType("text/plain");
                        share.putExtra(Intent.EXTRA_SUBJECT, "Bible Reading 365 Backup");
                        share.putExtra(Intent.EXTRA_TEXT, json);
                        startActivity(Intent.createChooser(share, "बॅकअप शेअर करा"));
                    } else if (which == 2) {
                        showRestoreDialog();
                    } else {
                        confirmResetAll();
                    }
                })
                .show();
    }

    private void showRestoreDialog() {
        EditText input = new EditText(this);
        input.setHint("{\"year\":2027,\"days\":[...]}");
        input.setMinLines(4);

        new AlertDialog.Builder(this)
                .setTitle("JSON रिस्टोर करा")
                .setMessage("बॅकअप JSON पेस्ट करा (सध्याच्या टिक बदलतील):")
                .setView(input)
                .setPositiveButton("रिस्टोर", (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (importProgressJson(raw)) {
                        Toast.makeText(this, "बॅकअप रिस्टोर झाला", Toast.LENGTH_SHORT).show();
                        showHome();
                    } else {
                        Toast.makeText(this, "JSON फॉरमॅट बरोबर नाही", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("रद्द", null)
                .show();
    }

    private void confirmResetAll() {
        new AlertDialog.Builder(this)
                .setTitle("पूर्ण रीसेट?")
                .setMessage("सर्व 365 दिवसांच्या टिक काढायच्या आहेत का?")
                .setPositiveButton("हो, रीसेट करा", (d, w) -> {
                    SharedPreferences.Editor editor = prefs.edit();
                    for (int day = 1; day <= 365; day++) {
                        editor.remove("m" + day);
                        editor.remove("e" + day);
                    }
                    editor.apply();
                    Toast.makeText(this, "डेटा रीसेट झाला", Toast.LENGTH_SHORT).show();
                    showHome();
                })
                .setNegativeButton("नाही", null)
                .show();
    }

    private String exportProgressJson() {
        try {
            JSONObject rootObj = new JSONObject();
            rootObj.put("app", "Bible_Reading_365");
            rootObj.put("year", TRACKER_YEAR);
            rootObj.put("theme_name", currentTheme);
            rootObj.put("dark_mode", !"light".equals(currentTheme));

            JSONArray daysArr = new JSONArray();
            for (int day = 1; day <= 365; day++) {
                boolean m = prefs.getBoolean("m" + day, false);
                boolean e = prefs.getBoolean("e" + day, false);
                if (m || e) {
                    JSONObject item = new JSONObject();
                    item.put("day", day);
                    item.put("m", m);
                    item.put("e", e);
                    daysArr.put(item);
                }
            }
            rootObj.put("days", daysArr);
            return rootObj.toString(2);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private boolean importProgressJson(String raw) {
        try {
            JSONObject rootObj = new JSONObject(raw);
            JSONArray daysArr = rootObj.getJSONArray("days");

            SharedPreferences.Editor editor = prefs.edit();
            for (int day = 1; day <= 365; day++) {
                editor.putBoolean("m" + day, false);
                editor.putBoolean("e" + day, false);
            }

            for (int i = 0; i < daysArr.length(); i++) {
                JSONObject item = daysArr.getJSONObject(i);
                int day = item.optInt("day", -1);
                if (day >= 1 && day <= 365) {
                    editor.putBoolean("m" + day, item.optBoolean("m", false));
                    editor.putBoolean("e" + day, item.optBoolean("e", false));
                }
            }

            if (rootObj.has("theme_name")) {
                String t = rootObj.optString("theme_name", "cyan");
                editor.putString("theme_name", t);
                editor.putBoolean("dark_mode", !"light".equals(t));
            } else if (rootObj.has("dark_mode")) {
                boolean dark = rootObj.optBoolean("dark_mode", true);
                editor.putBoolean("dark_mode", dark);
                editor.putString("theme_name", dark ? "cyan" : "light");
            }

            editor.apply();
            applyThemeColors();
            return true;
        } catch (Exception ex) {
            return false;
        }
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
                            ensureNotificationPermission();
                            scheduleReminderStatic(this, hour, minute);
                            Toast.makeText(this, "रिमाइंडर सुरू केला", Toast.LENGTH_SHORT).show();
                        } else {
                            cancelReminderStatic(this);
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
                            ensureNotificationPermission();
                            scheduleReminderStatic(this, pickedHour, pickedMinute);
                            Toast.makeText(this, "वेळ सेट झाली", Toast.LENGTH_SHORT).show();
                            showHome();
                        }, hour, minute, true).show();
                    }
                })
                .show();
    }

    private static PendingIntent reminderPendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        return PendingIntent.getBroadcast(
                context,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static void scheduleReminderStatic(Context context, int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pendingIntent = reminderPendingIntent(context);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        long triggerAt = cal.getTimeInMillis();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        }
    }

    public static void cancelReminderStatic(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        alarmManager.cancel(reminderPendingIntent(context));
    }

    private static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Reading Reminder",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private void showMonth(int month) {
        showMonth(month, 1);
    }

    private void showMonth(int month, int targetDay) {
        isOnMonthScreen = true;
        activeMonth = month;
        activeDay = targetDay;
        prepareScreen();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(10));

        TextView back = makeText("← मागे", 15, true, accentCyan);
        back.setPadding(dp(8), dp(6), dp(12), dp(6));
        back.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        back.setOnClickListener(v -> showHome());
        header.addView(back);

        TextView title = makeText(MONTH_NAMES[month - 1], 21, true, textColor);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        int totalDays = daysInMonth(month);
        int completedDays = getCompletedDaysInMonth(month);

        TextView daysBadge = makeText(completedDays + "/" + totalDays + " पूर्ण", 12, true, accentCyan);
        daysBadge.setPadding(dp(8), dp(6), dp(8), dp(6));
        daysBadge.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        header.addView(daysBadge);

        headerContainer.addView(header);

        final int todayYearDay = getTodayYearDay();
        final View[] targetCardRef = new View[1];

        for (int dayOfMonth = 1; dayOfMonth <= totalDays; dayOfMonth++) {
            final int currentDay = dayOfMonth;
            final int yearDay = Math.min(365, globalDayOfYear(month, currentDay));
            final String mKey = "m" + yearDay;
            final String eKey = "e" + yearDay;

            boolean mDone = prefs.getBoolean(mKey, false);
            boolean eDone = prefs.getBoolean(eKey, false);
            boolean isTodayCard = (yearDay == todayYearDay);

            int dayStartChapter = (yearDay - 1) * 7;
            String morningRange = getReadingRange(dayStartChapter, 3);
            String eveningRange = getReadingRange(dayStartChapter + 3, 4);

            int strokeColor = isTodayCard
                    ? accentGold
                    : ((mDone && eDone) ? accentGreen : ((mDone || eDone) ? accentCyan : borderIdle));
            int strokeWidth = isTodayCard ? 3 : ((mDone && eDone) ? 2 : 1);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            card.setBackground(futuristicShape(
                    isTodayCard ? todayCardColor : surfaceDark,
                    14,
                    strokeColor,
                    strokeWidth
            ));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView dateLabel = makeText(currentDay + " " + MONTH_NAMES[month - 1], 14, true, textColor);
            topRow.addView(dateLabel, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ));

            TextView dayLabel = makeText(
                    (isTodayCard ? "★ आज • " : "") + "दिवस " + yearDay,
                    12, isTodayCard, isTodayCard ? accentGold : accentCyan
            );
            topRow.addView(dayLabel);

            card.addView(topRow);

            LinearLayout slotsRow = new LinearLayout(this);
            slotsRow.setOrientation(LinearLayout.HORIZONTAL);
            slotsRow.setPadding(0, dp(8), 0, 0);

            LinearLayout morningBlock = buildSlotBlock("सकाळी", morningRange, mDone, v -> toggleSlot(month, currentDay, mKey));
            LinearLayout eveningBlock = buildSlotBlock("संध्याकाळी", eveningRange, eDone, v -> toggleSlot(month, currentDay, eKey));

            LinearLayout.LayoutParams mParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            mParams.setMarginEnd(dp(4));

            LinearLayout.LayoutParams eParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            eParams.setMarginStart(dp(4));

            slotsRow.addView(morningBlock, mParams);
            slotsRow.addView(eveningBlock, eParams);
            card.addView(slotsRow);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, dp(8));
            root.addView(card, cardParams);

            if (currentDay == targetDay) {
                targetCardRef[0] = card;
            }
        }

        if (targetCardRef[0] != null && targetDay > 1) {
            root.post(() -> {
                if (scrollView != null) {
                    scrollView.smoothScrollTo(0, Math.max(0, targetCardRef[0].getTop() - dp(24)));
                }
            });
        }
    }

    private LinearLayout buildSlotBlock(
            String timeLabel,
            String rangeText,
            boolean done,
            View.OnClickListener listener
    ) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(dp(10), dp(8), dp(10), dp(8));
        block.setBackground(futuristicShape(
                done ? slotDoneColor : slotIdleColor,
                10,
                done ? accentGreen : accentCyan,
                1
        ));
        block.setOnClickListener(listener);

        TextView label = makeText(timeLabel, 11, true, done ? accentGreen : accentCyan);
        block.addView(label);

        TextView range = makeText(rangeText, 12, true, textColor);
        range.setPadding(0, dp(2), 0, 0);
        block.addView(range);

        return block;
    }

    private void toggleSlot(int month, int dayOfMonth, String key) {
        boolean current = prefs.getBoolean(key, false);
        if (!current) {
            prefs.edit().putBoolean(key, true).apply();
            showMonth(month, dayOfMonth);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("वाचनाची टिक काढायची?")
                    .setMessage("ही वाचनाची नोंद काढायची आहे का?")
                    .setPositiveButton("हो", (dialog, which) -> {
                        prefs.edit().putBoolean(key, false).apply();
                        showMonth(month, dayOfMonth);
                    })
                    .setNegativeButton("नाही", null)
                    .show();
        }
    }

    public static class BootReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
                SharedPreferences p = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                if (p.getBoolean("reminder_enabled", false)) {
                    int hour = p.getInt("reminder_hour", 7);
                    int minute = p.getInt("reminder_minute", 0);
                    createNotificationChannel(context);
                    scheduleReminderStatic(context, hour, minute);
                }
            }
        }
    }

    public static class ReminderReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            createNotificationChannel(context);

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

            SharedPreferences p = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (p.getBoolean("reminder_enabled", false)) {
                int hour = p.getInt("reminder_hour", 7);
                int minute = p.getInt("reminder_minute", 0);
                scheduleReminderStatic(context, hour, minute);
            }
        }
    }
}
