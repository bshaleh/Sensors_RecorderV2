package com.example.testwearapp;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Environment;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SensorDataService extends Service implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer, gyroSensor, gravitySensor, magnetometerSensor ,orientationSensor;
    private FileWriter combinedCsvWriter;
    private FileWriter csvWriter, gyroWriter, gravityWriter, magnetoWriter, orientationWriter;
    private long startEventTimestamp = 0, startGyroTimestamp = 0, startGravityTimestamp = 0, startMagnetoTimestamp = 0, startOrientationTimestamp = 0;
    private boolean recordAccel, recordGyro, recordGravity, recordMagneto, recordOrientation;
    // Variables to store the latest data received from each sensor
    private String latestAccelData = "";
    private String latestGyroData = "";
    private String latestGravityData = "";
    private String latestMagnetoData = "";
    private String latestOrientationData = "";


    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize sensors here
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        orientationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

       // if (intent != null) {
            recordAccel = intent.getBooleanExtra("RECORD_ACCEL", false);
            recordGyro = intent.getBooleanExtra("RECORD_GYRO", false);
            recordGravity = intent.getBooleanExtra("RECORD_GRAVITY", false);
            recordMagneto = intent.getBooleanExtra("RECORD_MAGNETO", false);
            recordOrientation = intent.getBooleanExtra("RECORD_ORIENTATION", false);

        // Read the saved sensor delay rate from SharedPreferences
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String savedRateString = prefs.getString(MainActivity.KEY_SELECTED_VALUE, "SENSOR_DELAY_GAME");
        // Convert the string to the corresponding SensorManager constant
        int sensorDelay = getSensorDelayFromString(savedRateString);

        // Register listeners only for the selected sensors
        if (recordAccel && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, sensorDelay);
        }
        if (recordGyro && gyroSensor != null) {
            sensorManager.registerListener(this, gyroSensor, sensorDelay);
        }
        if (recordGravity && gravitySensor != null) {
            sensorManager.registerListener(this, gravitySensor, sensorDelay);
        }
        if (recordMagneto && magnetometerSensor != null) {
            sensorManager.registerListener(this, magnetometerSensor, sensorDelay);
        }
        if (recordOrientation && orientationSensor != null) {
            sensorManager.registerListener(this, orientationSensor, sensorDelay);
        }

        // Create the combined CSV file with a dynamic header
        //createNewCombinedCsv();

        // Create individual CSV files for each enabled sensor
        createIndividualCsvFiles();

        return START_STICKY;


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
    private void createIndividualCsvFiles(){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String currentDateAndTime = sdf.format(new Date());
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        String dir = downloadsDir + "/MobileSensorData";
        File f = new File(dir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                Log.e("SensorDataService", "Directory not created.");
                return;
            }
        }
        // Read user profile data once for all files
        SharedPreferences sharedPref = getSharedPreferences("user_profile", Context.MODE_PRIVATE);
        String name = sharedPref.getString("name", "N/A");
        String age = sharedPref.getString("age", "N/A");
        String height = sharedPref.getString("height", "N/A");
        String weight = sharedPref.getString("weight", "N/A");
        String profileData = name + "," + age + "," + height + "," + weight;

        try {
            // Create Accelerometer file
            if (recordAccel) {
                csvWriter = new FileWriter(dir + "/Mobile_Accelerometer_" + currentDateAndTime + ".csv");
                csvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
                csvWriter.append(profileData).append("\n");
                csvWriter.append("Timestamp,Timeline,X,Y,Z\n");
            }

            // Create Gyroscope file
            if (recordGyro) {
                gyroWriter = new FileWriter(dir + "/Mobile_Gyroscope_" + currentDateAndTime + ".csv");
                gyroWriter.append("Name,Age,Height(cm),Weight(kg)\n");
                gyroWriter.append(profileData).append("\n");
                gyroWriter.append("Timestamp,Timeline,X,Y,Z\n");
            }

            // Create Gravity file
            if (recordGravity) {
                gravityWriter = new FileWriter(dir + "/Mobile_Gravity_" + currentDateAndTime + ".csv");
                gravityWriter.append("Name,Age,Height(cm),Weight(kg)\n");
                gravityWriter.append(profileData).append("\n");
                gravityWriter.append("Timestamp,Timeline,X,Y,Z\n");
            }

            // Create Magnetometer file
            if (recordMagneto) {
                magnetoWriter = new FileWriter(dir + "/Mobile_Magnetometer_" + currentDateAndTime + ".csv");
                magnetoWriter.append("Name,Age,Height(cm),Weight(kg)\n");
                magnetoWriter.append(profileData).append("\n");
                magnetoWriter.append("Timestamp,Timeline,X,Y,Z\n");
            }

            // Create Orientation file
            if (recordOrientation) {
                orientationWriter = new FileWriter(dir + "/Mobile_Orientation_" + currentDateAndTime + ".csv");
                orientationWriter.append("Name,Age,Height(cm),Weight(kg)\n");
                orientationWriter.append(profileData).append("\n");
                orientationWriter.append("Timestamp,Timeline,X,Y,Z,W\n");
            }

            Log.d("SensorDataService", "Individual CSV files created.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void createNewCombinedCsv() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String currentDateAndTime = sdf.format(new Date());

        //String baseDir = Environment.getExternalStorageDirectory().getAbsolutePath();
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        String dir = downloadsDir + "/MobileSensorData";
        File f = new File(dir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                Log.e("SensorDataService", "Directory not created.");
                return;
            }
        }

        try {
            combinedCsvWriter = new FileWriter(dir + "/Mobile_Combined_Sensors_" + currentDateAndTime + ".csv");

            // Read user data from SharedPreferences
            SharedPreferences sharedPref = getSharedPreferences("user_profile", Context.MODE_PRIVATE);
            String name = sharedPref.getString("name", "N/A");
            String age = sharedPref.getString("age", "N/A");
            String height = sharedPref.getString("height", "N/A");
            String weight = sharedPref.getString("weight", "N/A");

            // Write the personal data header and data row
            combinedCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            combinedCsvWriter.append(name).append(",").append(age).append(",").append(height).append(",").append(weight).append("\n");

            // Build the dynamic header
            StringBuilder headerBuilder = new StringBuilder();
            headerBuilder.append("Timestamp");

            if (recordAccel) headerBuilder.append(",Accel_Timeline,Accel_X,Accel_Y,Accel_Z");
            if (recordGyro) headerBuilder.append(",Gyro_Timeline,Gyro_X,Gyro_Y,Gyro_Z");
            if (recordGravity) headerBuilder.append(",Gravity_Timeline,Gravity_X,Gravity_Y,Gravity_Z");
            if (recordMagneto) headerBuilder.append(",Magneto_Timeline,Magneto_X,Magneto_Y,Magneto_Z");
            if (recordOrientation) headerBuilder.append(",Orientation_Timeline,Orientation_X,Orientation_Y,Orientation_Z,Orientation_W");

            combinedCsvWriter.append(headerBuilder.toString()).append("\n");

            Log.d("SensorDataService", "New combined CSV file created.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Unregister all listeners and close the file
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        // Close all individual writers
        closeWriter(csvWriter);
        closeWriter(gyroWriter);
        closeWriter(gravityWriter);
        closeWriter(magnetoWriter);
        closeWriter(orientationWriter);
//        if (combinedCsvWriter != null) {
//            try {
//                combinedCsvWriter.flush();
//                combinedCsvWriter.close();
//            } catch (IOException e) {
//                e.printStackTrace();
//            }
//        }

    }
    private void closeWriter(FileWriter writer) {
        if (writer != null) {
            try {
                writer.flush();
                writer.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {

    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        long unixSeconds = System.currentTimeMillis() / 1000;

        try {
            // Handle Accelerometer
            if (recordAccel && event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                if (startEventTimestamp == 0) startEventTimestamp = event.timestamp;
                double timeline = (event.timestamp - startEventTimestamp) / 1_000_000_000.0;
                String dataLine = unixSeconds + "," +
                        String.format(Locale.US, "%.3f", timeline) + "," +
                        event.values[0] + "," +
                        event.values[1] + "," +
                        event.values[2] + "\n";
                if (csvWriter != null) {
                    csvWriter.append(dataLine);
                }
            }
            // Handle Gyroscope
            else if (recordGyro && event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
                if (startGyroTimestamp == 0) startGyroTimestamp = event.timestamp;
                double timeline = (event.timestamp - startGyroTimestamp) / 1_000_000_000.0;
                String dataLine = unixSeconds + "," +
                        String.format(Locale.US, "%.3f", timeline) + "," +
                        event.values[0] + "," +
                        event.values[1] + "," +
                        event.values[2] + "\n";
                if (gyroWriter != null) {
                    gyroWriter.append(dataLine);
                }
            }
            // Handle Gravity
            else if (recordGravity && event.sensor.getType() == Sensor.TYPE_GRAVITY) {
                if (startGravityTimestamp == 0) startGravityTimestamp = event.timestamp;
                double timeline = (event.timestamp - startGravityTimestamp) / 1_000_000_000.0;
                String dataLine = unixSeconds + "," +
                        String.format(Locale.US, "%.3f", timeline) + "," +
                        event.values[0] + "," +
                        event.values[1] + "," +
                        event.values[2] + "\n";
                if (gravityWriter != null) {
                    gravityWriter.append(dataLine);
                }
            }
            // Handle Magnetometer
            else if (recordMagneto && event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
                if (startMagnetoTimestamp == 0) startMagnetoTimestamp = event.timestamp;
                double timeline = (event.timestamp - startMagnetoTimestamp) / 1_000_000_000.0;
                String dataLine = unixSeconds + "," +
                        String.format(Locale.US, "%.3f", timeline) + "," +
                        event.values[0] + "," +
                        event.values[1] + "," +
                        event.values[2] + "\n";
                if (magnetoWriter != null) {
                    magnetoWriter.append(dataLine);
                }
            }
            // Handle Orientation
            else if (recordOrientation && event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                if (startOrientationTimestamp == 0) startOrientationTimestamp = event.timestamp;
                double timeline = (event.timestamp - startOrientationTimestamp) / 1_000_000_000.0;
                float qx = event.values[0];
                float qy = event.values[1];
                float qz = event.values[2];
                float qw = (event.values.length > 3) ? event.values[3] : (float) Math.sqrt(1 - (qx * qx + qy * qy + qz * qz));
                String dataLine = unixSeconds + "," +
                        String.format(Locale.US, "%.3f", timeline) + "," +
                        qx + "," +
                        qy + "," +
                        qz + "," +
                        qw + "\n";
                if (orientationWriter != null) {
                    orientationWriter.append(dataLine);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
//        if (combinedCsvWriter == null) return;
//
//        long unixSeconds = System.currentTimeMillis() / 1000;
//
//        // Update the latest data for each sensor and trigger write on accelerometer change
//        if (recordAccel && event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
//            if (startEventTimestamp == 0) startEventTimestamp = event.timestamp;
//            double timeline = (event.timestamp - startEventTimestamp) / 1_000_000_000.0;
//            latestAccelData = unixSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
//            //writeCombinedDataToCsv();
//        } else if (recordGyro && event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
//            if (startGyroTimestamp == 0) startGyroTimestamp = event.timestamp;
//            double timeline = (event.timestamp - startGyroTimestamp) / 1_000_000_000.0;
//            latestGyroData = unixSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
//        } else if (recordGravity && event.sensor.getType() == Sensor.TYPE_GRAVITY) {
//            if (startGravityTimestamp == 0) startGravityTimestamp = event.timestamp;
//            double timeline = (event.timestamp - startGravityTimestamp) / 1_000_000_000.0;
//            latestGravityData = unixSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
//        } else if (recordMagneto && event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
//            if (startMagnetoTimestamp == 0) startMagnetoTimestamp = event.timestamp;
//            double timeline = (event.timestamp - startMagnetoTimestamp) / 1_000_000_000.0;
//            latestMagnetoData = unixSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + event.values[0] + "," + event.values[1] + "," + event.values[2];
//        } else if (recordOrientation && event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
//            if (startOrientationTimestamp == 0) startOrientationTimestamp = event.timestamp;
//            double timeline = (event.timestamp - startOrientationTimestamp) / 1_000_000_000.0;
//            float qx = event.values[0];
//            float qy = event.values[1];
//            float qz = event.values[2];
//            float qw = (event.values.length > 3) ? event.values[3] : (float) Math.sqrt(1 - (qx * qx + qy * qy + qz * qz));
//            latestOrientationData = unixSeconds + "," + String.format(Locale.US, "%.3f", timeline) + "," + qx + "," + qy + "," + qz + "," + qw;
//        }
//        writeCombinedDataToCsv();



    }
    private void writeCombinedDataToCsv() {
        if (combinedCsvWriter == null) return;
        try {
            StringBuilder lineBuilder = new StringBuilder();

            // Find a timestamp from the first available sensor's data
            String timestamp = "";
            if (recordAccel && !latestAccelData.isEmpty()) {
                timestamp = latestAccelData.split(",")[0];
            } else if (recordGyro && !latestGyroData.isEmpty()) {
                timestamp = latestGyroData.split(",")[0];
            } else if (recordGravity && !latestGravityData.isEmpty()) {
                timestamp = latestGravityData.split(",")[0];
            } else if (recordMagneto && !latestMagnetoData.isEmpty()) {
                timestamp = latestMagnetoData.split(",")[0];
            } else if (recordOrientation && !latestOrientationData.isEmpty()) {
                timestamp = latestOrientationData.split(",")[0];
            }
            lineBuilder.append(timestamp);

            // Append data for each enabled sensor
            if (recordAccel) {
                lineBuilder.append(",");
                String[] accelParts = latestAccelData.split(",");
                if (accelParts.length > 1) {
                    lineBuilder.append(accelParts[1]).append(",").append(accelParts[2]).append(",").append(accelParts[3]).append(",").append(accelParts[4]);
                } else {
                    lineBuilder.append(",,,");
                }
            }

            if (recordGyro) {
                lineBuilder.append(",");
                String[] gyroParts = latestGyroData.split(",");
                if (gyroParts.length > 1) {
                    lineBuilder.append(gyroParts[1]).append(",").append(gyroParts[2]).append(",").append(gyroParts[3]).append(",").append(gyroParts[4]);
                } else {
                    lineBuilder.append(",,,");
                }
            }

            if (recordGravity) {
                lineBuilder.append(",");
                String[] gravityParts = latestGravityData.split(",");
                if (gravityParts.length > 1) {
                    lineBuilder.append(gravityParts[1]).append(",").append(gravityParts[2]).append(",").append(gravityParts[3]).append(",").append(gravityParts[4]);
                } else {
                    lineBuilder.append(",,,");
                }
            }

            if (recordMagneto) {
                lineBuilder.append(",");
                String[] magnetoParts = latestMagnetoData.split(",");
                if (magnetoParts.length > 1) {
                    lineBuilder.append(magnetoParts[1]).append(",").append(magnetoParts[2]).append(",").append(magnetoParts[3]).append(",").append(magnetoParts[4]);
                } else {
                    lineBuilder.append(",,,");
                }
            }

            if (recordOrientation) {
                lineBuilder.append(",");
                String[] orientationParts = latestOrientationData.split(",");
                if (orientationParts.length > 1) {
                    lineBuilder.append(orientationParts[1]).append(",").append(orientationParts[2]).append(",").append(orientationParts[3]).append(",").append(orientationParts[4]).append(",").append(orientationParts[5]);
                } else {
                    lineBuilder.append(",,,,");
                }
            }

            combinedCsvWriter.append(lineBuilder.toString()).append("\n");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
