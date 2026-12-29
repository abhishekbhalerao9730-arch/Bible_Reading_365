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
import android.view.View;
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
        root.setBackgroundColor(bgColor);

        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int topPad = Math.max(dp(44), (int) (screenHeight * 0.065f));
        int bottomPad = Math.max(dp(32), (int) (screenHeight * 0.045f));

        root.setPadding(dp(12), topPad, dp(12), bottomPad);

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
            tile.setPadding(dp(6), dp(8), dp(6), dp(8));
            tile.setOnClickListener(v -> showMonth(selectedMonth));

            TextView mName = makeText(MONTH_NAMES[month - 1], 14, true, textColor);
            TextView mDays = makeText(totalDays + " दिवस", 11, false, accentCyan);
            tile.addView(mName);
            tile.addView(mDays);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(62);
            params.columnSpec = GridLayout.spec((month - 1) % 3, 1f);
            params.rowSpec = GridLayout.spec((month - 1) / 3);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(tile, params);
        }
        root.addView(grid);

        // Total Reading
        TextView totalTitle = makeText("एकूण वाचन", 16, true, textColor);
        totalTitle.setGravity(Gravity.CENTER);
        totalTitle.setPadding(0, dp(12), 0, dp(6));
        root.addView(totalTitle);

        int doneChapters = completedChapters();
        int percent = (int) ((doneChapters * 100.0f) / TOTAL_PLAN_CHAPTERS);

        LinearLayout totalCard = new LinearLayout(this);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setBackground(futuristicShape(totalCardColor, 12, accentCyan, 1));
        totalCard.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView count = makeText(doneChapters + " अध्याय पूर्ण", 16, true, textColor);
        count.setGravity(Gravity.CENTER);
        totalCard.addView(count);

        TextView meta = makeText(
                doneChapters + " / " + TOTAL_PLAN_CHAPTERS + " अध्याय (" + percent + "%) • 66 पुस्तके",
                12, false, accentCyan
        );
        meta.setGravity(Gravity.CENTER);
        meta.setPadding(0, dp(4), 0, 0);
        totalCard.addView(meta);

