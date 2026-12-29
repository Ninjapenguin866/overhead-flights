package com.overheadflights.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.view.Gravity;

public class MainActivity extends Activity {

    private TextView status;
    private LocationManager locationManager;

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

        status = new TextView(this);
        status.setText("Waiting for GPS permission...");
        status.setTextSize(17);
        status.setTextColor(Color.rgb(40, 60, 80));
        status.setGravity(Gravity.CENTER);
        screen.addView(status);

        setContentView(screen);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, 100);
        } else {
            startLocationUpdates();
        }
    }

    private void startLocationUpdates() {
        try {
            LocationListener listener = location -> {
                String coordinates = String.format(
                    java.util.Locale.US,
                    "GPS location found\n\nLatitude: %.5f\nLongitude: %.5f\n\nNext: connecting to aircraft data.",
                    location.getLatitude(),
                    location.getLongitude()
                );
                status.setText(coordinates);
            };

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 5000, 10, listener
                );
            }

            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 5000, 10, listener
                );
            }

            status.setText("Waiting for your GPS location...");
        } catch (SecurityException e) {
            status.setText("Location permission is required.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
            String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 100 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else {
            status.setText("GPS permission was not granted.");
        }
    }
}
