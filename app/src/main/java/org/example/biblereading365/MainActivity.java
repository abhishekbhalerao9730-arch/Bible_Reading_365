
package org.example.biblereading365;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {

    private final int BLACK = Color.rgb(5, 8, 18);
    private final int BLUE = Color.rgb(20, 75, 180);
    private final int DARK_BLUE = Color.rgb(12, 43, 105);
    private final int WHITE = Color.WHITE;

    private LinearLayout root;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("BibleProgress", MODE_PRIVATE);
        showHome();
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }

    private TextView makeText(String value, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(WHITE);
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
        root.setPadding(dp(16), dp(18), dp(16), dp(20));
        root.setBackgroundColor(BLACK);

        scroll.addView(root);
        setContentView(scroll);
    }

    private int completedChapters() {
        int total = 0;

        for (int day = 1; day <= 365; day++) {
            if (prefs.getBoolean("m" + day, false)) {
                total += 3;
            }

            if (prefs.getBoolean("e" + day, false)) {
                total += 4;
            }
        }

        return total;
    }

    private void showHome() {
        prepareScreen();

        TextView logo = makeText("📖", 42, true);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView title = makeText("Daily Bible Reading", 25, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = makeText(
                "दररोज सकाळी 3 • संध्याकाळी 4 अध्याय",
                14, false
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(20));
        root.addView(subtitle);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);

        for (int month = 1; month <= 12; month++) {
            final int selectedMonth = month;

            TextView tile = makeText(month + " महिना", 14, true);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(shape(BLUE, 12));
            tile.setPadding(dp(3), dp(18), dp(3), dp(18));

            tile.setOnClickListener(v -> showMonth(selectedMonth));

            GridLayout.LayoutParams params =
                    new GridLayout.LayoutParams();

            params.width = 0;
            params.height = dp(76);
            params.columnSpec =
                    GridLayout.spec((month - 1) % 4, 1f);
            params.rowSpec =
                    GridLayout.spec((month - 1) / 4);

            params.setMargins(dp(4), dp(4), dp(4), dp(4));

            grid.addView(tile, params);
        }

        root.addView(grid);

        TextView totalTitle = makeText("एकूण वाचन", 18, true);
        totalTitle.setGravity(Gravity.CENTER);
        totalTitle.setPadding(0, dp(24), 0, dp(6));
        root.addView(totalTitle);

        TextView count = makeText(
                completedChapters() + " अध्याय पूर्ण",
                16, true
        );
        count.setGravity(Gravity.CENTER);
        count.setBackground(shape(DARK_BLUE, 12));
        count.setPadding(dp(12), dp(14), dp(12), dp(14));
        root.addView(count);
    }

    private void showMonth(int month) {
        prepareScreen();

        TextView back = makeText("← मागे", 16, true);
        back.setPadding(dp(8), dp(8), dp(8), dp(14));
        back.setOnClickListener(v -> showHome());
        root.addView(back);

        TextView title = makeText(month + " महिना", 24, true);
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
            row.setBackground(shape(BLUE, 10));

            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(66)
                    );

            rowParams.setMargins(0, dp(4), 0, dp(4));
            root.addView(row, rowParams);

            TextView dayTitle = makeText("दिवस " + day, 13, true);
            dayTitle.setGravity(Gravity.CENTER_VERTICAL);

            row.addView(dayTitle,
                    new LinearLayout.LayoutParams(
                            dp(68),
                            LinearLayout.LayoutParams.MATCH_PARENT
                    ));

            CheckBox morning = new CheckBox(this);
            morning.setText("सकाळ\n3 अध्याय");
            morning.setTextColor(WHITE);
            morning.setTextSize(11);
            morning.setButtonTintList(
                    ColorStateList.valueOf(WHITE)
            );
            morning.setChecked(
                    prefs.getBoolean("m" + d, false)
            );

            row.addView(morning,
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                    ));

            attachConfirmation(morning, "m" + d);

            CheckBox evening = new CheckBox(this);
            evening.setText("संध्याकाळ\n4 अध्याय");
            evening.setTextColor(WHITE);
            evening.setTextSize(11);
            evening.setButtonTintList(
                    ColorStateList.valueOf(WHITE)
            );
            evening.setChecked(
                    prefs.getBoolean("e" + d, false)
            );

            row.addView(evening,
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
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
                                prefs.edit()
                                        .putBoolean(key, false)
                                        .apply())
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
}
