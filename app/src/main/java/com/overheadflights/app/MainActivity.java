package com.overheadflights.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setPadding(28, 48, 28, 28);
        screen.setBackgroundColor(Color.rgb(245, 248, 252));

        TextView title = new TextView(this);
        title.setText("Overhead Flights");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(25, 45, 70));
        title.setGravity(Gravity.CENTER);
        screen.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Aircraft tracking around your location");
        subtitle.setTextSize(16);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 16, 0, 32);
        screen.addView(subtitle);

        TextView status = new TextView(this);
        status.setText("Getting ready to track aircraft...");
        status.setTextSize(17);
        status.setTextColor(Color.rgb(40, 60, 80));
        status.setGravity(Gravity.CENTER);
        screen.addView(status);

        setContentView(screen);
    }
}
