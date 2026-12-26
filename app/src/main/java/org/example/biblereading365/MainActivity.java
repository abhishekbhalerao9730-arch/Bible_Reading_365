package org.example.biblereading365;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.util.*;

public class MainActivity extends Activity {

    LinearLayout root;
    SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("BibleProgress", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(Color.rgb(250, 247, 240));

        scroll.addView(root);
        setContentView(scroll);

        showHome();
    }

    void showHome() {
        root.removeAllViews();

        TextView title = new TextView(this);
        title.setText("📖 Bible Reading 365");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(90, 50, 20));
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("दररोज 3 अध्याय सकाळी • 4 अध्याय संध्याकाळी");
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        for (int month = 1; month <= 12; month++) {
            final int m = month;

            Button button = new Button(this);
            button.setText("महिना " + month);
            root.addView(button);

            button.setOnClickListener(v -> showMonth(m));
        }
    }

    void showMonth(int month) {
        root.removeAllViews();

        Button back = new Button(this);
        back.setText("← मागे");
        root.addView(back);
        back.setOnClickListener(v -> showHome());

        TextView title = new TextView(this);
        title.setText("महिना " + month);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        int startDay = (month - 1) * 30 + 1;
        int endDay = month == 12 ? 365 : month * 30;

        for (int day = startDay; day <= endDay; day++) {
            final int d = day;

            LinearLayout dayLayout = new LinearLayout(this);
            dayLayout.setOrientation(LinearLayout.VERTICAL);
            dayLayout.setPadding(8, 12, 8, 12);

            TextView dayTitle = new TextView(this);
            dayTitle.setText("दिवस " + day);
            dayTitle.setTextSize(18);
            dayLayout.addView(dayTitle);

            CheckBox morning = new CheckBox(this);
            morning.setText("सकाळचे 3 अध्याय");
            morning.setChecked(prefs.getBoolean("m" + d, false));
            dayLayout.addView(morning);

            CheckBox evening = new CheckBox(this);
            evening.setText("संध्याकाळचे 4 अध्याय");
            evening.setChecked(prefs.getBoolean("e" + d, false));
            dayLayout.addView(evening);

            morning.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("m" + d, checked).apply());

            evening.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean("e" + d, checked).apply());

            root.addView(dayLayout);
        }
    }
}
