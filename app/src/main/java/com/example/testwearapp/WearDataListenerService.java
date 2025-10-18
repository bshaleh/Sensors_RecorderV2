package com.example.testwearapp;

import static android.content.Intent.getIntent;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.WearableListenerService;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WearDataListenerService extends WearableListenerService {
    private static final String SENSOR_PATH_ACCEL = "/wear_accel_data";
    private static final String SENSOR_PATH_GYRO = "/wear_gyro_data";
    private static final String SENSOR_PATH_GRAVITY = "/wear_gravity_data";
    private static final String SENSOR_PATH_MAGNETOMETER = "/wear_magnetometer_data";
    private static final String SENSOR_PATH_ORIENTATION = "/wear_orientation_data";
    private static final String CONTROL_START = "/wear_start";
    private static final String CONTROL_STOP = "/wear_stop";
    private FileWriter accelCsvWriter;
    private FileWriter gyroCsvWriter;
    private FileWriter gravityCsvWriter;
    private FileWriter magnetoCsvWriter;
    private FileWriter orientationCsvWriter;
    private FileWriter combinedCsvWriter;
    private long startAccelTimestamp = 0;
    private long startGyroTimestamp = 0;
    private long startGravityTimestamp = 0;
    private long startMagnetoTimestamp = 0;
    private long startOrientationTimestamp = 0;
    // Variables to store the latest data received from each sensor
    private String latestAccelData = "";
    private String latestGyroData = "";
    private String latestGravityData = "";
    private String latestMagnetoData = "";
    private String latestOrientationData = "";
    private static String profile_message;

    public static void setSavedText(String text) {
        profile_message = text;
    }
    public static String getSavedText() {
        return profile_message;
    }

    @Override
    public void onMessageReceived(@NonNull MessageEvent messageEvent) {
        String path = messageEvent.getPath();
        String data = new String(messageEvent.getData());


        if (path.equals(CONTROL_START)) {
            // Received start signal, create new CSV files
            //createNewWatchCsv();
            createIndividualWatchCsvFiles();
        } else if (path.equals(CONTROL_STOP)) {
            // Received stop signal, close all CSV files
            //closeWatchCsv();
            closeIndividualWatchCsvFiles();
        }
        else {
            // Write sensor data to its respective file immediately
            writeSensorDataToCsv(path, data);
        }

//        else if (combinedCsvWriter != null) {
//            // Update the latest data for each sensor
//            if (path.equals(SENSOR_PATH_ACCEL)) {
//                latestAccelData = data;
//                writeCombinedDataToCsv();
//            } else if (path.equals(SENSOR_PATH_GYRO)) {
//                latestGyroData = data;
//            } else if (path.equals(SENSOR_PATH_GRAVITY)) {
//                latestGravityData = data;
//            } else if (path.equals(SENSOR_PATH_MAGNETOMETER)) {
//                latestMagnetoData = data;
//            } else if (path.equals(SENSOR_PATH_ORIENTATION)) {
//                latestOrientationData = data;
//            }
//        }

    }

    private void createIndividualWatchCsvFiles() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String currentDateAndTime = sdf.format(new Date());
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        String dir = downloadsDir + "/WearSensorData";
        File f = new File(dir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                Log.e("WearDataListenerService", "Directory not created.");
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
            accelCsvWriter = new FileWriter(dir + "/Watch_Accelerometer_" + currentDateAndTime + ".csv");
            accelCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            accelCsvWriter.append(profileData).append("\n");
            accelCsvWriter.append("Timestamp,Timeline,X,Y,Z\n");

            // Create Gyroscope file
            gyroCsvWriter = new FileWriter(dir + "/Watch_Gyroscope_" + currentDateAndTime + ".csv");
            gyroCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            gyroCsvWriter.append(profileData).append("\n");
            gyroCsvWriter.append("Timestamp,Timeline,X,Y,Z\n");

            // Create Gravity file
            gravityCsvWriter = new FileWriter(dir + "/Watch_Gravity_" + currentDateAndTime + ".csv");
            gravityCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            gravityCsvWriter.append(profileData).append("\n");
            gravityCsvWriter.append("Timestamp,Timeline,X,Y,Z\n");

            // Create Magnetometer file
            magnetoCsvWriter = new FileWriter(dir + "/Watch_Magnetometer_" + currentDateAndTime + ".csv");
            magnetoCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            magnetoCsvWriter.append(profileData).append("\n");
            magnetoCsvWriter.append("Timestamp,Timeline,X,Y,Z\n");

            // Create Orientation file
            orientationCsvWriter = new FileWriter(dir + "/Watch_Orientation_" + currentDateAndTime + ".csv");
            orientationCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            orientationCsvWriter.append(profileData).append("\n");
            orientationCsvWriter.append("Timestamp,Timeline,X,Y,Z,W\n");

            Log.d("WearDataListenerService", "Individual watch CSV files created.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void writeSensorDataToCsv(String path, String data) {
        try {
            switch (path) {
                case SENSOR_PATH_ACCEL:
                    if (accelCsvWriter != null) {
                        // Extract timestamp from data to initialize timeline
                        if (startAccelTimestamp == 0 && !data.isEmpty()) {
                            String[] parts = data.split(",");
                            if (parts.length > 0) {
                                try {
                                    startAccelTimestamp = Long.parseLong(parts[0]) * 1000; // Convert to milliseconds
                                } catch (NumberFormatException e) {
                                    Log.e("WearDataListenerService", "Invalid timestamp in accel data");
                                }
                            }
                        }
                        accelCsvWriter.append(data).append("\n");
                        accelCsvWriter.flush(); // Ensure data is written immediately
                    }
                    break;

                case SENSOR_PATH_GYRO:
                    if (gyroCsvWriter != null) {
                        if (startGyroTimestamp == 0 && !data.isEmpty()) {
                            String[] parts = data.split(",");
                            if (parts.length > 0) {
                                try {
                                    startGyroTimestamp = Long.parseLong(parts[0]) * 1000;
                                } catch (NumberFormatException e) {
                                    Log.e("WearDataListenerService", "Invalid timestamp in gyro data");
                                }
                            }
                        }
                        gyroCsvWriter.append(data).append("\n");
                        gyroCsvWriter.flush();
                    }
                    break;

                case SENSOR_PATH_GRAVITY:
                    if (gravityCsvWriter != null) {
                        if (startGravityTimestamp == 0 && !data.isEmpty()) {
                            String[] parts = data.split(",");
                            if (parts.length > 0) {
                                try {
                                    startGravityTimestamp = Long.parseLong(parts[0]) * 1000;
                                } catch (NumberFormatException e) {
                                    Log.e("WearDataListenerService", "Invalid timestamp in gravity data");
                                }
                            }
                        }
                        gravityCsvWriter.append(data).append("\n");
                        gravityCsvWriter.flush();
                    }
                    break;

                case SENSOR_PATH_MAGNETOMETER:
                    if (magnetoCsvWriter != null) {
                        if (startMagnetoTimestamp == 0 && !data.isEmpty()) {
                            String[] parts = data.split(",");
                            if (parts.length > 0) {
                                try {
                                    startMagnetoTimestamp = Long.parseLong(parts[0]) * 1000;
                                } catch (NumberFormatException e) {
                                    Log.e("WearDataListenerService", "Invalid timestamp in magneto data");
                                }
                            }
                        }
                        magnetoCsvWriter.append(data).append("\n");
                        magnetoCsvWriter.flush();
                    }
                    break;

                case SENSOR_PATH_ORIENTATION:
                    if (orientationCsvWriter != null) {
                        if (startOrientationTimestamp == 0 && !data.isEmpty()) {
                            String[] parts = data.split(",");
                            if (parts.length > 0) {
                                try {
                                    startOrientationTimestamp = Long.parseLong(parts[0]) * 1000;
                                } catch (NumberFormatException e) {
                                    Log.e("WearDataListenerService", "Invalid timestamp in orientation data");
                                }
                            }
                        }
                        orientationCsvWriter.append(data).append("\n");
                        orientationCsvWriter.flush();
                    }
                    break;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void closeIndividualWatchCsvFiles() {
        closeWriter(accelCsvWriter);
        closeWriter(gyroCsvWriter);
        closeWriter(gravityCsvWriter);
        closeWriter(magnetoCsvWriter);
        closeWriter(orientationCsvWriter);

        // Reset writers and timestamps
        accelCsvWriter = null;
        gyroCsvWriter = null;
        gravityCsvWriter = null;
        magnetoCsvWriter = null;
        orientationCsvWriter = null;
        startAccelTimestamp = 0;
        startGyroTimestamp = 0;
        startGravityTimestamp = 0;
        startMagnetoTimestamp = 0;
        startOrientationTimestamp = 0;

        Log.d("WearDataListenerService", "Watch recording stopped. Individual CSV files closed.");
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


    long now = System.currentTimeMillis();
    long timestampSeconds = now / 1000;
    double timeline = (timestampSeconds - startAccelTimestamp) / 1000.0; // relative in seconds

    private void createNewWatchCsv() {
        // Create new files and writers with unique names
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String currentDateAndTime = sdf.format(new Date());

        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        String dir = downloadsDir + "/WearSensorData";
        File f = new File(dir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                Log.e("WearDataListenerService", "Directory not created.");
                return;
            }
        }
        try {
            combinedCsvWriter = new FileWriter(dir + "/Watch_Combined_Sensors_" + currentDateAndTime + ".csv");

            combinedCsvWriter.append("Name,Age,Height(cm),Weight(kg)\n");
            // Instead of using the static variable, read directly from SharedPreferences
            SharedPreferences sharedPref = getSharedPreferences("user_profile", Context.MODE_PRIVATE);
            String name = sharedPref.getString("name", "N/A");
            String age = sharedPref.getString("age", "N/A");
            String height = sharedPref.getString("height", "N/A");
            String weight = sharedPref.getString("weight", "N/A");
            String profileData = name + "," + age + "," + height + "," + weight;
            combinedCsvWriter.append(profileData).append("\n");
            // --- END OF CHANGE ---

            //combinedCsvWriter.append(profile_message).append("\n");
            combinedCsvWriter.append("Timestamp,Accel_Timeline,Accel_X,Accel_Y,Accel_Z,Gyro_Timeline,Gyro_X,Gyro_Y,Gyro_Z,Gravity_Timeline,Gravity_X,Gravity_Y,Gravity_Z,Magneto_Timeline,Magneto_X,Magneto_Y,Magneto_Z,Orientation_Timeline,Orientation_X,Orientation_Y,Orientation_Z,Orientation_W\n");
            Log.d("WearDataListenerService", "New combined watch CSV file created.");
        } catch (IOException e) {
            e.printStackTrace();
        }


    }

    private void writeCombinedDataToCsv() {
        if (combinedCsvWriter == null) return;
        try {
            // We use the timestamp and timeline from the accelerometer as the primary row identifier
            String[] accelParts = latestAccelData.split(",");
            String[] gyroParts = latestGyroData.split(",");
            String[] gravityParts = latestGravityData.split(",");
            String[] magnetoParts = latestMagnetoData.split(",");
            String[] orientationParts = latestOrientationData.split(",");

            StringBuilder lineBuilder = new StringBuilder();

            // Append timestamp from accelerometer
            if (accelParts.length > 1) {
                lineBuilder.append(accelParts[0]); // Timestamp
            } else {
                lineBuilder.append("");
            }

            // Append data from each sensor
            lineBuilder.append(",");
            if (accelParts.length > 3) {
                lineBuilder.append(accelParts[1]).append(",").append(accelParts[2]).append(",").append(accelParts[3]).append(",").append(accelParts[4]);
            } else {
                lineBuilder.append(",,,");
            }

            lineBuilder.append(",");
            if (gyroParts.length > 3) {
                lineBuilder.append(gyroParts[1]).append(",").append(gyroParts[2]).append(",").append(gyroParts[3]).append(",").append(gyroParts[4]);
            } else {
                lineBuilder.append(",,,");
            }

            lineBuilder.append(",");
            if (gravityParts.length > 3) {
                lineBuilder.append(gravityParts[1]).append(",").append(gravityParts[2]).append(",").append(gravityParts[3]).append(",").append(gravityParts[4]);
            } else {
                lineBuilder.append(",,,");
            }

            lineBuilder.append(",");
            if (magnetoParts.length > 3) {
                lineBuilder.append(magnetoParts[1]).append(",").append(magnetoParts[2]).append(",").append(magnetoParts[3]).append(",").append(magnetoParts[4]);
            } else {
                lineBuilder.append(",,,");
            }

            lineBuilder.append(",");
            if (orientationParts.length > 4) { // Orientation has 4 data points (x,y,z,w)
                lineBuilder.append(orientationParts[1]).append(",").append(orientationParts[2]).append(",").append(orientationParts[3]).append(",").append(orientationParts[4]).append(",").append(orientationParts[5]);
            } else {
                lineBuilder.append(",,,,");
            }

            combinedCsvWriter.append(lineBuilder.toString()).append("\n");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }



    private void closeWatchCsv() {

        try {
            if (combinedCsvWriter != null) {
                combinedCsvWriter.flush();
                combinedCsvWriter.close();
                combinedCsvWriter = null;
            }
            Log.d("WearDataListenerService", "Watch recording stopped. Combined CSV file closed.");
        } catch (IOException e) {
            e.printStackTrace();
        }

    }


}
