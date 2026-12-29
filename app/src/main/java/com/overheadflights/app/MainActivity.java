package com.overheadflights.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private TextView status;
    private LinearLayout aircraftList;
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private long lastRequest = 0;

    private static final double SEARCH_RADIUS_KM = 30.0;
    private static final double OVERHEAD_RADIUS_KM = 3.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setPadding(28, 40, 28, 28);
        screen.setBackgroundColor(Color.rgb(245, 248, 252));

        TextView title = new TextView(this);
        title.setText("Overhead Flights");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(25, 45, 70));
        title.setGravity(Gravity.CENTER);
        screen.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Aircraft passing close to your location");
        subtitle.setTextSize(15);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 12, 0, 24);
        screen.addView(subtitle);

        status = new TextView(this);
        status.setText("Waiting for GPS permission...");
        status.setTextSize(16);
        status.setTextColor(Color.rgb(40, 60, 80));
        status.setPadding(0, 12, 0, 20);
        screen.addView(status);

        aircraftList = new LinearLayout(this);
        aircraftList.setOrientation(LinearLayout.VERTICAL);
        screen.addView(aircraftList);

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
                long now = System.currentTimeMillis();
                if (now - lastRequest >= 180000) {
                    lastRequest = now;
                    status.setText("GPS found. Searching for nearby aircraft...");
                    searchAircraft(location);
                }
            };

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 10000, 10, listener
                );
            }

            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 10000, 10, listener
                );
            }

            Location last = locationManager.getLastKnownLocation(
                LocationManager.GPS_PROVIDER
            );
            if (last != null) {
                searchAircraft(last);
            } else {
                status.setText("Waiting for your GPS location...");
            }

        } catch (SecurityException e) {
            status.setText("Location permission is required.");
        }
    }

    private void searchAircraft(Location location) {
        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                String urlText = String.format(
                    Locale.US,
                    "https://api.adsb.lol/v2/point/%.5f/%.5f/17",
                    location.getLatitude(),
                    location.getLongitude()
                );

                URL url = new URL(urlText);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();
                if (responseCode != 200) {
                    throw new Exception("Aircraft service returned HTTP " + responseCode);
                }

                java.io.InputStream input = connection.getInputStream();
                java.util.Scanner scanner = new java.util.Scanner(input)
                    .useDelimiter("\\A");
                String response = scanner.hasNext() ? scanner.next() : "";
                scanner.close();

                JSONObject data = new JSONObject(response);
                JSONArray aircraft = data.optJSONArray("ac");

                ArrayList<JSONObject> overhead = new ArrayList<>();

                if (aircraft != null) {
                    for (int i = 0; i < aircraft.length(); i++) {
                        JSONObject plane = aircraft.getJSONObject(i);

                        if (plane.isNull("lat") || plane.isNull("lon")) {
                            continue;
                        }

                        if ("ground".equalsIgnoreCase(
                                plane.optString("alt_baro", ""))) {
                            continue;
                        }

                        double lat = plane.getDouble("lat");
                        double lon = plane.getDouble("lon");
                        float[] results = new float[1];

                        Location.distanceBetween(
                            location.getLatitude(),
                            location.getLongitude(),
                            lat,
                            lon,
                            results
                        );

                        double distanceKm = results[0] / 1000.0;

                        if (distanceKm <= OVERHEAD_RADIUS_KM) {
                            plane.put("distance_km", distanceKm);
                            overhead.add(plane);
                        }
                    }
                }

                Collections.sort(overhead, Comparator.comparingDouble(
                    p -> p.optDouble("distance_km", 999)
                ));

                handler.post(() -> displayAircraft(overhead));

            } catch (Exception e) {
                handler.post(() ->
                    status.setText("Could not retrieve aircraft data: " + e.getMessage())
                );
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void displayAircraft(ArrayList<JSONObject> planes) {
        aircraftList.removeAllViews();

        status.setText(
            "Search area: 30 km\nShowing aircraft within 3 km of you\n\n"
            + planes.size() + " aircraft currently detected overhead"
        );

        if (planes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No aircraft currently detected overhead.");
            empty.setTextSize(16);
            empty.setTextColor(Color.DKGRAY);
            empty.setPadding(0, 20, 0, 0);
            aircraftList.addView(empty);
            return;
        }

        for (JSONObject plane : planes) {
            String callsign = plane.optString("flight", "").trim();
            if (callsign.isEmpty()) {
                callsign = plane.optString("r", "Unknown aircraft");
            }

            String type = plane.optString("t", "Unknown type");
            String altitude = plane.optString("alt_baro", "Unknown");
            String speed = plane.optString("gs", "Unknown");
            String distance = String.format(
                Locale.US, "%.1f km away",
                plane.optDouble("distance_km", 0)
            );

            if (!"Unknown".equals(altitude)) {
                altitude += " ft";
            }
            if (!"Unknown".equals(speed)) {
                speed += " knots";
            }

            TextView card = new TextView(this);
            card.setText(
                callsign + "\n" + type + "\n"
                + distance + "\nAltitude: " + altitude
                + "\nSpeed: " + speed
            );
            card.setTextSize(16);
            card.setTextColor(Color.rgb(25, 45, 70));
            card.setPadding(18, 18, 18, 18);
            card.setBackgroundColor(Color.WHITE);

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                );
            params.setMargins(0, 0, 0, 16);
            aircraftList.addView(card, params);
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 100 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else {
            status.setText("GPS permission was not granted.");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
        if (locationManager != null) {
            locationManager.removeUpdates(location -> {});
        }
    }
}
