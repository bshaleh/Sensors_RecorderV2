package com.example.testwearapp;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WearSensorService extends Service implements SensorEventListener {
    private static final String SENSOR_PATH_ACCEL = "/wear_accel_data";
    private static final String SENSOR_PATH_GYRO = "/wear_gyro_data";
    private static final String SENSOR_PATH_GRAVITY = "/wear_gravity_data";
    private static final String SENSOR_PATH_MAGNETOMETER = "/wear_magnetometer_data";
    private static final String SENSOR_PATH_ORIENTATION = "/wear_orientation_data";
    private SensorManager sensorManager;
    private Sensor accelerometer, gyroscope, gravity, magnetometer,orientationSensor;
    private String connectedNodeId = null;
    private long startEventTimestamp = 0, startGyroTimestamp = 0, startGravityTimestamp = 0, startMagnetoTimestamp = 0, startOrientationTimestamp = 0;


    @Override
    public void onCreate() {
        super.onCreate();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        gravity = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        orientationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        Log.d("WearSensorService", "Service created.");
        checkMobileConnection();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        // Read the saved sensor delay rate from SharedPreferences
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String savedRateString = prefs.getString(MainActivity.KEY_SELECTED_VALUE, "SENSOR_DELAY_GAME");
        // Convert the string to the corresponding SensorManager constant
        int sensorDelay = getSensorDelayFromString(savedRateString);

        Task<List<Node>> nodeListTask = Wearable.getNodeClient(this).getConnectedNodes();
        nodeListTask.addOnSuccessListener(nodes -> {
            if(nodes.size() > 0){
                connectedNodeId = nodes.get(0).getId();
                Log.d("WearSensorService", "Connected to mobile node: " + connectedNodeId);
                // Register listeners for all sensors
                if (accelerometer != null) {
                    sensorManager.registerListener(this, accelerometer, sensorDelay);
                }
                if (gyroscope != null) {
                    sensorManager.registerListener(this, gyroscope, sensorDelay);
                }
                if (gravity != null) {
                    sensorManager.registerListener(this, gravity, sensorDelay);
                }
                if (magnetometer != null) {
                    sensorManager.registerListener(this, magnetometer, sensorDelay);
                }
                if (orientationSensor != null) {
                    sensorManager.registerListener(this, orientationSensor, sensorDelay); // Register orientation sensor listener
                }

            }else {
                Log.d("WearSensorService", "No connected mobile node found");
            }
        });


        Log.d("WearSensorService", "Sensor listeners registered.");
        return START_STICKY; // Service will be restarted if terminated
    }

    private int getSensorDelayFromString(String delayString) {
        switch (delayString) {
            case "SENSOR_DELAY_FASTEST":
                return SensorManager.SENSOR_DELAY_FASTEST;
            case "SENSOR_DELAY_GAME":
                return SensorManager.SENSOR_DELAY_GAME;
            case "SENSOR_DELAY_UI":
                return SensorManager.SENSOR_DELAY_UI;
            case "SENSOR_DELAY_NORMAL":
            default:
                return SensorManager.SENSOR_DELAY_NORMAL;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if(sensorManager != null){
            sensorManager.unregisterListener(this);
            Log.d("WearSensorService", "Sensor listeners unregistered.");
        }

    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    private void checkMobileConnection() {
        Task<List<Node>> nodeListTask = Wearable.getNodeClient(this).getConnectedNodes();
        nodeListTask.addOnSuccessListener(nodes -> {
            if (!nodes.isEmpty()) {
                connectedNodeId = nodes.get(0).getId();
                Log.d("WearSensorService", "Connected to mobile: " + connectedNodeId);
            } else {
                connectedNodeId = null;
                Log.d("WearSensorService", "Not connected to a mobile.");
            }
        });
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {

    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (connectedNodeId == null) {
            checkMobileConnection(); // Try to reconnect
            return;
        }

        // Logic for sending data to mobile, same as in your original MainActivity_watch.txt
        String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        long timestampSeconds = System.currentTimeMillis() / 1000;
        String data;
        double timeline;

        switch (event.sensor.getType())
        {
            case Sensor.TYPE_ACCELEROMETER:
                if (startEventTimestamp == 0) startEventTimestamp = event.timestamp;
                timeline = (event.timestamp - startEventTimestamp) / 1_000_000_000.0;
                data = timestampSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
                Wearable.getMessageClient(this).sendMessage(connectedNodeId, SENSOR_PATH_ACCEL, data.getBytes(StandardCharsets.UTF_8));
                break;
            case Sensor.TYPE_GYROSCOPE:
                if (startGyroTimestamp == 0) startGyroTimestamp = event.timestamp;
                timeline = (event.timestamp - startGyroTimestamp) / 1_000_000_000.0;
                data = timestampSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
                Wearable.getMessageClient(this).sendMessage(connectedNodeId, SENSOR_PATH_GYRO, data.getBytes(StandardCharsets.UTF_8));
                break;

            case Sensor.TYPE_GRAVITY:
                if (startGravityTimestamp == 0) startGravityTimestamp = event.timestamp;
                timeline = (event.timestamp - startGravityTimestamp) / 1_000_000_000.0;
                data = timestampSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
                Wearable.getMessageClient(this).sendMessage(connectedNodeId, SENSOR_PATH_GRAVITY, data.getBytes(StandardCharsets.UTF_8));
                break;

            case Sensor.TYPE_MAGNETIC_FIELD:
                if (startMagnetoTimestamp == 0) startMagnetoTimestamp = event.timestamp;
                timeline = (event.timestamp - startMagnetoTimestamp) / 1_000_000_000.0;
                data = timestampSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
                Wearable.getMessageClient(this).sendMessage(connectedNodeId, SENSOR_PATH_MAGNETOMETER, data.getBytes(StandardCharsets.UTF_8));
                break;
            // --- HANDLE ORIENTATION/QUATERNION SENSOR ---
            case Sensor.TYPE_ROTATION_VECTOR:
                if (startOrientationTimestamp == 0) startOrientationTimestamp = event.timestamp;
                timeline = (event.timestamp - startOrientationTimestamp) / 1_000_000_000.0;

                float qx = event.values[0];
                float qy = event.values[1];
                float qz = event.values[2];
                // Calculate qw if it's not provided
                float qw = (event.values.length > 3) ? event.values[3] :
                        (float) Math.sqrt(1 - (qx*qx + qy*qy + qz*qz));

                data = timestampSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + qx + "," + qy + "," + qz + "," + qw;
                Wearable.getMessageClient(this).sendMessage(connectedNodeId, SENSOR_PATH_ORIENTATION, data.getBytes(StandardCharsets.UTF_8));
                break;
        }




    }
}
