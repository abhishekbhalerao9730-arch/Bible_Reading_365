package org.example.biblereading365;

import android.Manifest;
import android.animation.ValueAnimator;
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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "BibleProgress";
    private static final String CHANNEL_ID = "reading_reminder_channel";
    private static final String EXTRA_SLOT = "reminder_slot";
    private static final String SLOT_MORNING = "morning";
    private static final String SLOT_EVENING = "evening";
    private static final String APP_INVITE_URL =
            "https://github.com/abhishekbhalerao9730-arch/Bible_Reading_365/releases/latest";

    private static final int REMINDER_MORNING_CODE = 1001;
    private static final int REMINDER_EVENING_CODE = 1002;
    private static final int REQUEST_POST_NOTIFICATIONS = 2002;

    private static final int TRACKER_YEAR = 2027;
    private static final int TOTAL_BIBLE_CHAPTERS = 1189;
    private static final int TOTAL_PLAN_CHAPTERS = 365 * 7;
    private static final int PSALMS_BOOK_INDEX = 18;
    private static final int PSALM_119_CHAPTER = 119;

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
    private boolean showOnlyPendingDays = false;
    private int activeMonth = 1;
    private int activeDay = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        migrateLegacyReminderPrefs();
        applyThemeColors();
        createNotificationChannel(this);
        ensureNotificationPermission();

        if (getReaderName().isEmpty()) {
            showNameSignInScreen();
        } else {
            showHome();
        }
    }

    private void migrateLegacyReminderPrefs() {
        if (!prefs.contains("reminder_morning_enabled") && prefs.contains("reminder_enabled")) {
            prefs.edit()
                    .putBoolean("reminder_morning_enabled", prefs.getBoolean("reminder_enabled", false))
                    .putInt("reminder_morning_hour", prefs.getInt("reminder_hour", 7))
                    .putInt("reminder_morning_minute", prefs.getInt("reminder_minute", 0))
                    .putBoolean("reminder_evening_enabled", false)
                    .putInt("reminder_evening_hour", 20)
                    .putInt("reminder_evening_minute", 0)
                    .apply();
        }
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

    private String getReaderName() {
        return prefs.getString("reader_name", "").trim();
    }

    private void showNameSignInScreen() {
        isOnMonthScreen = false;
        prepareScreen();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(futuristicShape(surfaceDark, 16, accentCyan, 1));
        box.setPadding(dp(20), dp(28), dp(20), dp(28));

        TextView icon = makeText("📖", 42, true, textColor);
        icon.setGravity(Gravity.CENTER);
        box.addView(icon);

        TextView heading = makeText("स्वागत आहे", 24, true, textColor);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, dp(8), 0, dp(4));
        box.addView(heading);

        TextView sub = makeText("सर्टिफिकेट आणि रोजच्या ओळखीसाठी तुमचे नाव टाका", 13, false, accentCyan);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, dp(16));
        box.addView(sub);

        EditText nameInput = new EditText(this);
        nameInput.setHint("तुमचे नाव");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameInput.setTextColor(textColor);
        nameInput.setHintTextColor(Color.GRAY);
        nameInput.setBackground(futuristicShape(bgBottomColor, 10, accentCyan, 1));
        nameInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.addView(nameInput);

        TextView continueBtn = makeText("पुढे चला →", 15, true, Color.WHITE);
        continueBtn.setGravity(Gravity.CENTER);
        continueBtn.setBackground(futuristicShape(cardColor, 12, accentCyan, 1));
        continueBtn.setPadding(dp(16), dp(12), dp(16), dp(12));
        continueBtn.setOnClickListener(v -> {
            String entered = nameInput.getText().toString().trim();
            if (entered.isEmpty()) {
                Toast.makeText(this, "कृपया नाव टाका", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("reader_name", entered).apply();
            showHome();
        });

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.setMargins(0, dp(16), 0, 0);
        box.addView(continueBtn, btnParams);

        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        boxParams.setMargins(0, dp(48), 0, 0);
        root.addView(box, boxParams);
    }

    private void showEditNameDialog(Runnable onSaved) {
        EditText input = new EditText(this);
        input.setText(getReaderName());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("नाव बदला")
                .setView(input)
                .setPositiveButton("सेव्ह करा", (d, w) -> {
                    String updated = input.getText().toString().trim();
                    if (!updated.isEmpty()) {
                        prefs.edit().putString("reader_name", updated).apply();
                        if (onSaved != null) {
                            onSaved.run();
                        } else if (isOnMonthScreen) {
                            showMonth(activeMonth, activeDay);
                        } else {
                            showHome();
                        }
                    }
                })
                .setNegativeButton("रद्द", null)
                .show();
    }

    private void showProfileMenuSheet() {
        String currentName = getReaderName();
        boolean isDark = !"light".equals(currentTheme);

        boolean mEnabled = prefs.getBoolean("reminder_morning_enabled", false);
        int mHour = prefs.getInt("reminder_morning_hour", 7);
        int mMin = prefs.getInt("reminder_morning_minute", 0);
        boolean eEnabled = prefs.getBoolean("reminder_evening_enabled", false);
        int eHour = prefs.getInt("reminder_evening_hour", 20);
        int eMin = prefs.getInt("reminder_evening_minute", 0);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(futuristicShape(surfaceDark, 16, accentCyan, 1));
        sheet.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView head = makeText("👤 प्रोफाइल आणि मेनू", 17, true, accentGold);
        sheet.addView(head);

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.setPadding(0, dp(10), 0, dp(12));

        EditText nameEdit = new EditText(this);
        nameEdit.setText(currentName);
        nameEdit.setHint("तुमचे नाव");
        nameEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameEdit.setTextColor(textColor);
        nameEdit.setHintTextColor(Color.GRAY);
        nameEdit.setBackground(futuristicShape(bgBottomColor, 10, accentCyan, 1));
        nameEdit.setPadding(dp(10), dp(8), dp(10), dp(8));

        LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        editLp.setMarginEnd(dp(8));
        nameRow.addView(nameEdit, editLp);

        Button saveNameBtn = new Button(this);
        saveNameBtn.setText("सेव्ह");
        saveNameBtn.setAllCaps(false);
        nameRow.addView(saveNameBtn);
        sheet.addView(nameRow);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(sheet)
                .create();

        saveNameBtn.setOnClickListener(v -> {
            String updated = nameEdit.getText().toString().trim();
            if (updated.isEmpty()) {
                Toast.makeText(this, "कृपया नाव टाका", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("reader_name", updated).apply();
            Toast.makeText(this, "नाव सेव्ह झाले", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (isOnMonthScreen) showMonth(activeMonth, activeDay);
            else showHome();
        });

        LinearLayout darkRow = new LinearLayout(this);
        darkRow.setOrientation(LinearLayout.HORIZONTAL);
        darkRow.setGravity(Gravity.CENTER_VERTICAL);
        darkRow.setBackground(futuristicShape(headerBgColor, 10, borderIdle, 1));
        darkRow.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView darkLabel = makeText("🌙 डार्क मोड", 14, true, textColor);
        darkRow.addView(darkLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch darkSwitch = new Switch(this);
        darkSwitch.setChecked(isDark);
        darkSwitch.setOnCheckedChangeListener((btn, checked) -> {
            String nextTheme = checked ? "cyan" : "light";
            prefs.edit()
                    .putString("theme_name", nextTheme)
                    .putBoolean("dark_mode", checked)
                    .apply();
            applyThemeColors();
            dialog.dismiss();
            if (isOnMonthScreen) showMonth(activeMonth, activeDay);
            else showHome();
        });
        darkRow.addView(darkSwitch);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, 0, 0, dp(8));
        sheet.addView(darkRow, rowLp);

        String remSummary = String.format(Locale.US, "%02d:%02d / %02d:%02d", mHour, mMin, eHour, eMin)
                + ((mEnabled || eEnabled) ? " (सुरू)" : " (बंद)");

        addMenuItem(sheet, "🎨 थीम (" + themeLabel(currentTheme) + ")", accentCyan, () -> {
            dialog.dismiss();
            openThemePickerDialog();
        });
        addMenuItem(sheet, "🔔 रिमाइंडर (" + remSummary + ")", accentCyan, () -> {
            dialog.dismiss();
            openReminderDialog();
        });
        addMenuItem(sheet, "💾 बॅकअप / रिस्टोर", accentGreen, () -> {
            dialog.dismiss();
            openBackupRestoreDialog();
        });
        addMenuItem(sheet, "📤 शेअर अ‍ॅप (Invite Link)", accentGold, () -> {
            dialog.dismiss();
            shareAppInviteLink();
        });
        addMenuItem(sheet, "🗑️ डेटा रिसेट करा", Color.rgb(248, 113, 113), () -> {
            dialog.dismiss();
            confirmResetAll();
        });

        dialog.show();
    }

    private void addMenuItem(LinearLayout parent, String label, int stroke, Runnable action) {
        TextView item = makeText(label, 14, true, textColor);
        item.setBackground(futuristicShape(headerBgColor, 10, stroke, 1));
        item.setPadding(dp(12), dp(11), dp(12), dp(11));
        item.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, dp(8));
        parent.addView(item, lp);
    }

    private void shareAppInviteLink() {
        String text = "Daily Reading Tracker (Bible Reading 365) अ‍ॅप वापरून पहा — दररोजचे वाचन, बॅकलॉग आणि टप्पे ट्रॅक करता येतात.\n\n"
                + "APK डाउनलोड लिंक:\n" + APP_INVITE_URL + "\n\n"
                + "(इन्स्टॉल करताना 'Install unknown apps' परवानगी सुरू ठेवा.)";

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Daily Reading Tracker APK");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "अ‍ॅप लिंक शेअर करा"));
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

    private int getCompletedDaysCount() {
        int done = 0;
        for (int day = 1; day <= 365; day++) {
            if (isDayCompleted(day)) done++;
        }
        return done;
    }

    private String getTierLabel(int completedDays) {
        if (completedDays >= 341) return "💎 Platinum";
        if (completedDays >= 181) return "🥇 Gold";
        if (completedDays >= 91) return "🥈 Silver";
        return "🥉 Bronze";
    }

    private String formatOverallPercent(int doneChapters, int totalChapters) {
        if (doneChapters <= 0 || totalChapters <= 0) return "0%";
        double pct = (doneChapters * 100.0) / totalChapters;
        if (pct < 1.0) {
            return String.format(Locale.US, "%.1f%%", pct);
        }
        return Math.round(pct) + "%";
    }

    private int milestoneLevel(int doneChapters) {
        int pct = (doneChapters * 100) / TOTAL_PLAN_CHAPTERS;
        if (pct >= 75) return 75;
        if (pct >= 50) return 50;
        if (pct >= 25) return 25;
        return 0;
    }

    private int slotChapterCount(int startGlobalChapter, int count) {
        int remaining = count;
        int cursor = startGlobalChapter;
        int counted = 0;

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

            if (bookIdx == PSALMS_BOOK_INDEX && startCh == PSALM_119_CHAPTER) {
                counted += 1;
                break;
            }

            int availableInBook = bookChapters - startCh + 1;
            int take = Math.min(remaining, availableInBook);

            counted += take;
            cursor += take;
            remaining -= take;
        }

        return counted;
    }

    private int completedChapters() {
        int total = 0;
        for (int day = 1; day <= 365; day++) {
            int dayStartChapter = (day - 1) * 7;
            if (prefs.getBoolean("m" + day, false)) {
                total += slotChapterCount(dayStartChapter, 3);
            }
            if (prefs.getBoolean("e" + day, false)) {
                total += slotChapterCount(dayStartChapter + 3, 4);
            }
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

            if (bookIdx == PSALMS_BOOK_INDEX && startCh == PSALM_119_CHAPTER) {
                if (sb.length() > 0) {
                    sb.append(" + ");
                }
                sb.append(BIBLE_BOOKS[bookIdx]).append(" ").append(PSALM_119_CHAPTER);
                break;
            }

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

        String readerName = getReaderName();

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView profileChip = makeText("👤 " + readerName, 13, true, accentGold);
        profileChip.setBackground(futuristicShape(surfaceDark, 20, accentGold, 1));
        profileChip.setPadding(dp(14), dp(6), dp(14), dp(6));
        profileChip.setOnClickListener(v -> showProfileMenuSheet());
        topBar.addView(profileChip);

        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, dp(1), 1f));

        LinearLayout.LayoutParams topBarLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        topBarLp.setMargins(0, 0, 0, dp(6));
        root.addView(topBar, topBarLp);

        TextView title = makeText("Daily Reading Tracker", 22, true, textColor);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = makeText("दररोज सकाळी 3 • संध्याकाळी 4 अध्याय", 13, false, accentCyan);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(2), 0, dp(12));
        root.addView(subtitle);

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView todayBtn = makeText("📅 आजचे वाचन", 13, true, Color.WHITE);
        todayBtn.setGravity(Gravity.CENTER);
        todayBtn.setBackground(futuristicShape(cardColor, 10, accentCyan, 1));
        todayBtn.setPadding(dp(10), dp(9), dp(10), dp(9));
        todayBtn.setOnClickListener(v -> jumpToToday());

        LinearLayout.LayoutParams todayParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        todayParams.setMarginEnd(dp(4));

        TextView menuBtn = makeText("☰ मेनू व सेटिंग्ज", 13, true, textColor);
        menuBtn.setGravity(Gravity.CENTER);
        menuBtn.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        menuBtn.setPadding(dp(10), dp(9), dp(10), dp(9));
        menuBtn.setOnClickListener(v -> showProfileMenuSheet());

        LinearLayout.LayoutParams menuParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        menuParams.setMarginStart(dp(4));

        quickRow.addView(todayBtn, todayParams);
        quickRow.addView(menuBtn, menuParams);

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
        int doneDaysCount = getCompletedDaysCount();
        String tierLabel = getTierLabel(doneDaysCount);
        String percentText = formatOverallPercent(doneChapters, TOTAL_PLAN_CHAPTERS);
        int pctInt = (doneChapters * 100) / TOTAL_PLAN_CHAPTERS;

        int todayYearDay = getTodayYearDay();
        int curStreak = currentStreak(todayYearDay);
        int maxStreak = bestStreak();
        int pendingDays = backlogDays();

        LinearLayout totalCard = new LinearLayout(this);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setBackground(futuristicShape(totalCardColor, 12, accentCyan, 1));
        totalCard.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView tierBadge = makeText(tierLabel + " • " + doneDaysCount + "/365 दिवस", 12, true, accentGold);
        tierBadge.setGravity(Gravity.CENTER);
        totalCard.addView(tierBadge);

        TextView count = makeText(doneChapters + " अध्याय पूर्ण", 16, true, textColor);
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(2), 0, 0);
        totalCard.addView(count);

        TextView meta = makeText(
                doneChapters + " / " + TOTAL_PLAN_CHAPTERS + " अध्याय (" + percentText + ") • 66 पुस्तके",
                12, false, accentCyan
        );
        meta.setGravity(Gravity.CENTER);
        meta.setPadding(0, dp(4), 0, 0);
        totalCard.addView(meta);

        String milestonesStr = "टप्पे: "
                + (pctInt >= 25 ? "✅ 25%" : "⏳ 25%") + "  •  "
                + (pctInt >= 50 ? "✅ 50%" : "⏳ 50%") + "  •  "
                + (pctInt >= 75 ? "✅ 75%" : "⏳ 75%");
        TextView milestoneTv = makeText(milestonesStr, 11, true, accentGold);
        milestoneTv.setGravity(Gravity.CENTER);
        milestoneTv.setPadding(0, dp(5), 0, 0);
        totalCard.addView(milestoneTv);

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

        boolean unlocked1x = doneChapters >= TOTAL_BIBLE_CHAPTERS;
        boolean unlocked2x = doneChapters >= TOTAL_BIBLE_CHAPTERS * 2;

        LinearLayout certRow = new LinearLayout(this);
        certRow.setOrientation(LinearLayout.HORIZONTAL);
        certRow.setPadding(0, dp(10), 0, 0);

        TextView cert1xBtn = makeText(
                unlocked1x ? "📜 1x सर्टिफिकेट" : "🔒 1x सर्टिफिकेट",
                12, true, unlocked1x ? Color.WHITE : textColor
        );
        cert1xBtn.setGravity(Gravity.CENTER);
        cert1xBtn.setBackground(futuristicShape(
                unlocked1x ? accentGreen : surfaceDark, 10, unlocked1x ? accentGold : borderIdle, 1
        ));
        cert1xBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        cert1xBtn.setOnClickListener(v -> {
            if (!unlocked1x) {
                Toast.makeText(this, "1,189 अध्याय पूर्ण झाल्यावर अनलॉक होईल", Toast.LENGTH_SHORT).show();
            } else {
                showCertificateDialog(false, doneChapters);
            }
        });

        LinearLayout.LayoutParams c1Params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        c1Params.setMarginEnd(dp(4));

        TextView cert2xBtn = makeText(
                unlocked2x ? "💎 2x Platinum" : "🔒 2x Platinum",
                12, true, unlocked2x ? Color.BLACK : textColor
        );
        cert2xBtn.setGravity(Gravity.CENTER);
        cert2xBtn.setBackground(futuristicShape(
                unlocked2x ? accentGold : surfaceDark, 10, accentGold, 1
        ));
        cert2xBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        cert2xBtn.setOnClickListener(v -> {
            if (!unlocked2x) {
                Toast.makeText(this, "2,378 अध्याय पूर्ण झाल्यावर अनलॉक होईल", Toast.LENGTH_SHORT).show();
            } else {
                showCertificateDialog(true, doneChapters);
            }
        });

        LinearLayout.LayoutParams c2Params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        c2Params.setMarginStart(dp(4));

        certRow.addView(cert1xBtn, c1Params);
        certRow.addView(cert2xBtn, c2Params);
        totalCard.addView(certRow);

        root.addView(totalCard);
    }

    private void showCertificateDialog(boolean isPlatinum, int doneChapters) {
        String name = getReaderName();
        String dateStr = new SimpleDateFormat("dd MMM yyyy", new Locale("mr", "IN")).format(new Date());
        String badgeLabel = isPlatinum ? "PLATINUM 2x" : "1x पूर्ण";
        String certTitle = isPlatinum ? "Platinum वाचन प्रमाणपत्र" : "बायबल वाचन प्रमाणपत्र";
        String greeting = isPlatinum
                ? "अभिनंदन! तुम्ही 2 वेळा पूर्ण बायबल वाचन टप्पा गाठला आहे."
                : "अभिनंदन! तुम्ही 1 वेळा पूर्ण बायबल वाचन टप्पा गाठला आहे.";

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setBackground(futuristicShape(
                surfaceDark, 16, isPlatinum ? accentGold : accentCyan, 2
        ));
        wrap.setPadding(dp(12), dp(12), dp(12), dp(16));

        ConfettiEmojiView animView = new ConfettiEmojiView(this, badgeLabel, isPlatinum);
        wrap.addView(animView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(120)
        ));

        TextView titleTv = makeText(certTitle, 18, true, isPlatinum ? accentGold : accentCyan);
        titleTv.setGravity(Gravity.CENTER);
        wrap.addView(titleTv);

        TextView nameTv = makeText(name, 22, true, textColor);
        nameTv.setGravity(Gravity.CENTER);
        nameTv.setPadding(0, dp(6), 0, dp(4));
        wrap.addView(nameTv);

        TextView greetTv = makeText(greeting, 12, false, textColor);
        greetTv.setGravity(Gravity.CENTER);
        wrap.addView(greetTv);

        TextView metaTv = makeText(
                "पूर्ण अध्याय: " + doneChapters + "  •  तारीख: " + dateStr,
                11, true, accentGreen
        );
        metaTv.setGravity(Gravity.CENTER);
        metaTv.setPadding(0, dp(8), 0, 0);
        wrap.addView(metaTv);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(wrap)
                .setPositiveButton("इमेज शेअर करा", (d, w) -> shareCertificateImage(wrap, isPlatinum ? "cert_2x" : "cert_1x"))
                .setNeutralButton("नाव बदला", null)
                .setNegativeButton("बंद", null)
                .create();

        dialog.setOnShowListener(d -> {
            View neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (neutral != null) {
                neutral.setOnClickListener(v -> {
                    dialog.dismiss();
                    showEditNameDialog(() -> showCertificateDialog(isPlatinum, doneChapters));
                });
            }
        });

        dialog.setOnDismissListener(d -> animView.stopAnimation());
        dialog.show();
    }

    private void shareCertificateImage(View cardView, String baseName) {
        try {
            int w = cardView.getWidth();
            int h = cardView.getHeight();
            if (w <= 0 || h <= 0) {
                Toast.makeText(this, "कार्ड तयार होऊ शकले नाही", Toast.LENGTH_SHORT).show();
                return;
            }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            cardView.draw(canvas);

            File dir = new File(getCacheDir(), "certificates");
            if (!dir.exists() && !dir.mkdirs()) {
                Toast.makeText(this, "फोल्डर तयार होऊ शकले नाही", Toast.LENGTH_SHORT).show();
                return;
            }
            File outFile = new File(dir, baseName + "_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            bmp.recycle();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", outFile);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "प्रमाणपत्र इमेज शेअर करा"));
        } catch (Exception e) {
            Toast.makeText(this, "इमेज शेअर करताना अडचण आली", Toast.LENGTH_SHORT).show();
        }
    }

    private static class ConfettiEmojiView extends View {
        private final String badgeLabel;
        private final boolean platinum;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random(42);
        private final float[] px = new float[28];
        private final float[] py = new float[28];
        private final int[] colors;
        private final ValueAnimator animator;
        private float progress = 0f;

        ConfettiEmojiView(Context context, String badgeLabel, boolean platinum) {
            super(context);
            this.badgeLabel = badgeLabel;
            this.platinum = platinum;
            this.colors = platinum
                    ? new int[]{Color.rgb(250, 204, 21), Color.rgb(0, 229, 255), Color.rgb(244, 114, 182), Color.rgb(16, 185, 129)}
                    : new int[]{Color.rgb(0, 229, 255), Color.rgb(16, 185, 129), Color.rgb(250, 204, 21), Color.rgb(96, 165, 250)};

            for (int i = 0; i < px.length; i++) {
                px[i] = random.nextFloat();
                py[i] = random.nextFloat();
            }

            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(2200);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        void stopAnimation() {
            animator.cancel();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            stopAnimation();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();

            for (int i = 0; i < px.length; i++) {
                float x = px[i] * w;
                float y = ((py[i] + progress * (0.4f + (i % 3) * 0.25f)) % 1f) * h;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(colors[i % colors.length]);
                canvas.drawCircle(x, y, 4f + (i % 3) * 2.2f, paint);
            }

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(54f);
            canvas.drawText("🎉", w / 2f, h * 0.54f, paint);

            paint.setColor(platinum ? Color.rgb(250, 204, 21) : Color.rgb(56, 189, 248));
            paint.setTextSize(22f);
            paint.setFakeBoldText(true);
            canvas.drawText(badgeLabel, w / 2f, h * 0.88f, paint);
        }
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
            rootObj.put("reader_name", getReaderName());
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

            if (rootObj.has("reader_name")) {
                String savedName = rootObj.optString("reader_name", "").trim();
                if (!savedName.isEmpty()) {
                    editor.putString("reader_name", savedName);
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
        boolean mEnabled = prefs.getBoolean("reminder_morning_enabled", false);
        int mHour = prefs.getInt("reminder_morning_hour", 7);
        int mMin = prefs.getInt("reminder_morning_minute", 0);

        boolean eEnabled = prefs.getBoolean("reminder_evening_enabled", false);
        int eHour = prefs.getInt("reminder_evening_hour", 20);
        int eMin = prefs.getInt("reminder_evening_minute", 0);

        String[] options = {
                (mEnabled ? "सकाळचा रिमाइंडर बंद करा" : "सकाळचा रिमाइंडर सुरू करा")
                        + " (" + String.format(Locale.US, "%02d:%02d", mHour, mMin) + ")",
                "सकाळची वेळ बदला",
                (eEnabled ? "संध्याकाळचा रिमाइंडर बंद करा" : "संध्याकाळचा रिमाइंडर सुरू करा")
                        + " (" + String.format(Locale.US, "%02d:%02d", eHour, eMin) + ")",
                "संध्याकाळची वेळ बदला"
        };

        new AlertDialog.Builder(this)
                .setTitle("सकाळी व संध्याकाळी रिमाइंडर्स")
                .setItems(options, (dialog, which) -> {
                    ensureNotificationPermission();
                    if (which == 0) {
                        boolean next = !mEnabled;
                        prefs.edit().putBoolean("reminder_morning_enabled", next).apply();
                        if (next) scheduleSlotReminder(this, SLOT_MORNING, mHour, mMin);
                        else cancelSlotReminder(this, SLOT_MORNING);
                        showHome();
                    } else if (which == 1) {
                        new TimePickerDialog(this, (view, h, m) -> {
                            prefs.edit()
                                    .putInt("reminder_morning_hour", h)
                                    .putInt("reminder_morning_minute", m)
                                    .putBoolean("reminder_morning_enabled", true)
                                    .apply();
                            scheduleSlotReminder(this, SLOT_MORNING, h, m);
                            showHome();
                        }, mHour, mMin, true).show();
                    } else if (which == 2) {
                        boolean next = !eEnabled;
                        prefs.edit().putBoolean("reminder_evening_enabled", next).apply();
                        if (next) scheduleSlotReminder(this, SLOT_EVENING, eHour, eMin);
                        else cancelSlotReminder(this, SLOT_EVENING);
                        showHome();
                    } else {
                        new TimePickerDialog(this, (view, h, m) -> {
                            prefs.edit()
                                    .putInt("reminder_evening_hour", h)
                                    .putInt("reminder_evening_minute", m)
                                    .putBoolean("reminder_evening_enabled", true)
                                    .apply();
                            scheduleSlotReminder(this, SLOT_EVENING, h, m);
                            showHome();
                        }, eHour, eMin, true).show();
                    }
                })
                .show();
    }

    private static int requestCodeForSlot(String slot) {
        return SLOT_EVENING.equals(slot) ? REMINDER_EVENING_CODE : REMINDER_MORNING_CODE;
    }

    private static PendingIntent reminderPendingIntent(Context context, String slot) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_SLOT, slot);
        return PendingIntent.getBroadcast(
                context,
                requestCodeForSlot(slot),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static void scheduleSlotReminder(Context context, String slot, int hour, int minute) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pendingIntent = reminderPendingIntent(context, slot);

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

    public static void cancelSlotReminder(Context context, String slot) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        alarmManager.cancel(reminderPendingIntent(context, slot));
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

    private void showMonth(int month, int targetDay) {
        isOnMonthScreen = true;
        activeMonth = month;
        activeDay = targetDay;
        prepareScreen();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(8));

        TextView back = makeText("← मागे", 14, true, accentCyan);
        back.setPadding(dp(8), dp(6), dp(10), dp(6));
        back.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        back.setOnClickListener(v -> showHome());
        header.addView(back);

        TextView title = makeText(MONTH_NAMES[month - 1], 20, true, textColor);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView filterBtn = makeText(
                showOnlyPendingDays ? "⏳ अपूर्ण" : "📋 सर्व",
                12, true, showOnlyPendingDays ? accentGold : accentCyan
        );
        filterBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
        filterBtn.setBackground(futuristicShape(
                surfaceDark, 10, showOnlyPendingDays ? accentGold : accentCyan, 1
        ));
        filterBtn.setOnClickListener(v -> {
            showOnlyPendingDays = !showOnlyPendingDays;
            showMonth(month, 1);
        });
        LinearLayout.LayoutParams fParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        fParams.setMarginEnd(dp(6));
        header.addView(filterBtn, fParams);

        int totalDays = daysInMonth(month);
        int completedDays = getCompletedDaysInMonth(month);

        TextView daysBadge = makeText(completedDays + "/" + totalDays, 12, true, accentCyan);
        daysBadge.setPadding(dp(8), dp(6), dp(8), dp(6));
        daysBadge.setBackground(futuristicShape(surfaceDark, 10, accentCyan, 1));
        header.addView(daysBadge);

        headerContainer.addView(header);

        final int todayYearDay = getTodayYearDay();
        final View[] targetCardRef = new View[1];
        int shownCount = 0;

        for (int dayOfMonth = 1; dayOfMonth <= totalDays; dayOfMonth++) {
            final int currentDay = dayOfMonth;
            final int yearDay = Math.min(365, globalDayOfYear(month, currentDay));
            final String mKey = "m" + yearDay;
            final String eKey = "e" + yearDay;

            boolean mDone = prefs.getBoolean(mKey, false);
            boolean eDone = prefs.getBoolean(eKey, false);
            if (showOnlyPendingDays && mDone && eDone) {
                continue;
            }
            shownCount++;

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
                    14, strokeColor, strokeWidth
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

        if (shownCount == 0) {
            TextView emptyTv = makeText("✅ या महिन्यातील सर्व दिवस पूर्ण झाले आहेत.", 14, true, accentGreen);
            emptyTv.setGravity(Gravity.CENTER);
            emptyTv.setPadding(dp(12), dp(32), dp(12), dp(32));
            root.addView(emptyTv);
        }

        if (targetCardRef[0] != null && targetDay > 1 && !showOnlyPendingDays) {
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
            int beforeLevel = milestoneLevel(completedChapters());
            prefs.edit().putBoolean(key, true).apply();
            int afterLevel = milestoneLevel(completedChapters());
            if (afterLevel > beforeLevel) {
                Toast.makeText(this, "🎉 अभिनंदन! " + afterLevel + "% टप्पा पूर्ण!", Toast.LENGTH_LONG).show();
            }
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
                createNotificationChannel(context);
                if (p.getBoolean("reminder_morning_enabled", false)) {
                    scheduleSlotReminder(
                            context, SLOT_MORNING,
                            p.getInt("reminder_morning_hour", 7),
                            p.getInt("reminder_morning_minute", 0)
                    );
                }
                if (p.getBoolean("reminder_evening_enabled", false)) {
                    scheduleSlotReminder(
                            context, SLOT_EVENING,
                            p.getInt("reminder_evening_hour", 20),
                            p.getInt("reminder_evening_minute", 0)
                    );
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

            String slot = (intent != null && intent.getStringExtra(EXTRA_SLOT) != null)
                    ? intent.getStringExtra(EXTRA_SLOT)
                    : SLOT_MORNING;
            boolean isEvening = SLOT_EVENING.equals(slot);

            createNotificationChannel(context);

            android.app.Notification notification =
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? new android.app.Notification.Builder(context, CHANNEL_ID)
                            : new android.app.Notification.Builder(context))
                            .setSmallIcon(android.R.drawable.ic_popup_reminder)
                            .setContentTitle(isEvening ? "संध्याकाळचे वाचन रिमाइंडर" : "सकाळचे वाचन रिमाइंडर")
                            .setContentText(isEvening ? "संध्याकाळचे 4 अध्याय पूर्ण करा." : "सकाळचे 3 अध्याय पूर्ण करा.")
                            .setAutoCancel(true)
                            .build();

            nm.notify(isEvening ? 2002 : 2001, notification);

            SharedPreferences p = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (isEvening && p.getBoolean("reminder_evening_enabled", false)) {
                scheduleSlotReminder(context, SLOT_EVENING,
                        p.getInt("reminder_evening_hour", 20),
                        p.getInt("reminder_evening_minute", 0));
            } else if (!isEvening && p.getBoolean("reminder_morning_enabled", false)) {
                scheduleSlotReminder(context, SLOT_MORNING,
                        p.getInt("reminder_morning_hour", 7),
                        p.getInt("reminder_morning_minute", 0));
            }
        }
    }
}
