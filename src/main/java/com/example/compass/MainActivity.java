package com.example.compass;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final int REQ_LOCATION = 100;

    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private LocationManager locationManager;

    private CompassView compassView;
    private TextView degreeText;
    private TextView directionText;
    private TextView locationText;

    private final float[] rotationMatrix = new float[9];
    private final float[] orientation = new float[3];

    private float smoothed = 0f;
    private boolean hasReading = false;

    private final String[] directions = {
            "North", "North-East", "East", "South-East",
            "South", "South-West", "West", "North-West"
    };

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            showLocation(location);
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
            // Not needed.
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            // Not needed.
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            // Not needed.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        compassView = findViewById(R.id.compassView);
        degreeText = findViewById(R.id.degreeText);
        directionText = findViewById(R.id.directionText);
        locationText = findViewById(R.id.locationText);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (rotationSensor == null) {
            degreeText.setText("--");
            directionText.setText("Is phone mein compass sensor nahi hai");
        }

        if (!hasLocationPermission()) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    REQ_LOCATION);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
        if (hasLocationPermission()) {
            startLocation();
        } else {
            locationText.setText("Location ki permission chahiye");
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        locationManager.removeUpdates(locationListener);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (hasLocationPermission()) {
                startLocation();
            } else {
                locationText.setText("Location premission has not been granted");
            }
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startLocation() {
        if (!hasLocationPermission()) return;

        boolean gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkOn = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsOn && !networkOn) {
            locationText.setText("Phone ki Location (GPS) on karo");
            return;
        }

        try {
            locationManager.removeUpdates(locationListener);

            Location best = null;
            if (gpsOn) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 2000L, 1f, locationListener);
                best = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (networkOn) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 2000L, 1f, locationListener);
                if (best == null) {
                    best = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
            }

            if (best != null) {
                showLocation(best);
            } else {
                locationText.setText("Search the location..");
            }
        } catch (SecurityException e) {
            locationText.setText("Location premission has not been granted");
        }
    }

    private void showLocation(Location location) {
        double lat = location.getLatitude();
        double lon = location.getLongitude();
        String latText = String.format(Locale.US, "%.4f° %s", Math.abs(lat), lat >= 0 ? "N" : "S");
        String lonText = String.format(Locale.US, "%.4f° %s", Math.abs(lon), lon >= 0 ? "E" : "W");
        locationText.setText(latText + ", " + lonText);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
        SensorManager.getOrientation(rotationMatrix, orientation);

        float azimuth = (float) Math.toDegrees(orientation[0]);
        if (azimuth < 0f) azimuth += 360f;

        // Smooth the reading so the dial does not jitter.
        // The shortest-turn difference keeps it correct across 359 -> 0.
        if (!hasReading) {
            smoothed = azimuth;
            hasReading = true;
        } else {
            float delta = ((azimuth - smoothed + 540f) % 360f) - 180f;
            smoothed = (smoothed + 0.15f * delta + 360f) % 360f;
        }

        compassView.setAzimuth(smoothed);

        int degrees = Math.round(smoothed) % 360;
        degreeText.setText(degrees + "°");
        directionText.setText(directions[((int) ((smoothed + 22.5f) / 45f)) % 8]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed for this simple app.
    }
}