package com.example.testwearapp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity  {
    //watch activity

    private static final String CONTROL_START = "/wear_start";
    private static final String CONTROL_STOP = "/wear_stop";
    private static final String PATH = "/send_text";


    private TextView textViewConnection,textViewCounter;
    private Button btnStart, btnStop,btnEditProfile;

    private boolean isRecording = false;
    private String connectedNodeId = null;
    private Runnable timerRunnable;
    private long startTime = 0;
    private Handler handler = new Handler();

    String name,age,height,weight;
    static String profileData;

    private Spinner spinner;
    private Button saveRate;
    private TextView selectedRate;
    public static final String PREFS_NAME = "MyPrefsFile";
    public static final String KEY_SELECTED_VALUE  = "selected_value";

    @SuppressLint({"MissingInflatedId", "SetTextI18n"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Check for saved user data on app start
        SharedPreferences sharedPref = getSharedPreferences("user_profile_watch", Context.MODE_PRIVATE);
        boolean isRegistered = sharedPref.getBoolean("is_registered", false);
        if (!isRegistered) {
            // User has not entered data, go to ProfileActivity
            Intent intent = new Intent(MainActivity.this, ProfileActivity_watch.class);
            startActivity(intent);
            finish();
        }

        // Read user data from SharedPreferences
        name = sharedPref.getString("name", "N/A");
        age = sharedPref.getString("age", "N/A");
        height = sharedPref.getString("height", "N/A");
        weight = sharedPref.getString("weight", "N/A");
        profileData = name + "," + age + "," + height + "," + weight;


        textViewConnection = findViewById(R.id.textViewConnection);
        textViewCounter = findViewById(R.id.textViewCounter);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);
        btnEditProfile = findViewById(R.id.buttonEditProfile);
        spinner = findViewById(R.id.spinner);
        saveRate = findViewById(R.id.saveRateButton);
        selectedRate = findViewById(R.id.textSelectedRAte);

        String[] items = {"SENSOR_DELAY_FASTEST","SENSOR_DELAY_GAME","SENSOR_DELAY_UI","SENSOR_DELAY_NORMAL"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        btnStart.setOnClickListener(v -> startRecording());
        btnStop.setOnClickListener(v -> stopRecording());
        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity_watch.class);
            startActivity(intent);
        });

        checkMobileConnection();

        // Load the previously saved rate and set the Spinner and TextView
        loadAndDisplaySavedRate();

        saveRate.setOnClickListener(v -> {
            String selectedDelayString = spinner.getSelectedItem().toString();
            // Save the selection to SharedPreferences
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_SELECTED_VALUE, selectedDelayString);
            editor.apply(); // Use apply() for asynchronous save

            // Update the TextView to show the saved value
            selectedRate.setText("Saved Rate: " + selectedDelayString);
            // Toast.makeText(MainActivity.this, "Sensor rate saved: " + selectedDelayString, Toast.LENGTH_SHORT).show();
        });

        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRecording) {
                    long elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000;
                    textViewCounter.setText("Recording Time: " + elapsedSeconds + "s");
                    textViewCounter.setTextColor(Color.GREEN);
                    handler.postDelayed(this, 1000); // update every 1 sec
                }

            }
        };
    }

    private void loadAndDisplaySavedRate() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedRate = prefs.getString(KEY_SELECTED_VALUE, "SENSOR_DELAY_GAME"); // Default to GAME if not set

        // Set the Spinner selection
        String[] items = {"SENSOR_DELAY_FASTEST","SENSOR_DELAY_GAME","SENSOR_DELAY_UI","SENSOR_DELAY_NORMAL"};
        int position = Arrays.asList(items).indexOf(savedRate);
        if (position >= 0) {
            spinner.setSelection(position);
        }

        // Update the TextView
        selectedRate.setText("Saved Rate: " + savedRate);
    }
    @Override
    protected void onResume() {
        super.onResume();
        checkMobileConnection();
    }

    private void checkMobileConnection() {
        Wearable.getNodeClient(this).getConnectedNodes()
                .addOnSuccessListener(nodes -> {
                    if (!nodes.isEmpty()) {
                        connectedNodeId = nodes.get(0).getId();
                        textViewConnection.setText("Mobile Connection: Connected");
                        textViewConnection.setTextColor(Color.GREEN);
                    } else {
                        connectedNodeId = null;
                        textViewConnection.setText("Mobile Connection: Not Connected");
                        textViewConnection.setTextColor(Color.RED);
                    }
                });
    }

    private void startRecording() {
        if (connectedNodeId == null) {
            Toast.makeText(this, "No phone connected", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isRecording) return;

        isRecording = true;
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);

        textViewCounter.setText("Starting in 5s...");
        textViewCounter.setTextColor(Color.rgb(255,165,0));
        Toast.makeText(this, "Recording will start in 5 seconds", Toast.LENGTH_SHORT).show();

        // Delay the start of the service by 10 seconds
        handler.postDelayed(() -> {
            isRecording = true;




            // Notify phone to start recording
            Wearable.getMessageClient(this).sendMessage(connectedNodeId, CONTROL_START, new byte[0]);



            handler.postDelayed(() -> {
                isRecording = true;
                // Start the background service
                Intent serviceIntent = new Intent(this, WearSensorService.class);
                startService(serviceIntent);

                startTime = System.currentTimeMillis();
                handler.post(timerRunnable);

                // Start the recording screen (keeps screen on)
                Intent intent = new Intent(this, RecordingActivity.class);
                startActivity(intent);

                Wearable.getNodeClient(getApplicationContext()).getConnectedNodes()
                        .addOnSuccessListener(nodes -> {
                            for (com.google.android.gms.wearable.Node node : nodes) {
                                Wearable.getMessageClient(getApplicationContext())
                                        .sendMessage(node.getId(), PATH, profileData.getBytes());
                            }
                        });

                Toast.makeText(this, "Recording started in background", Toast.LENGTH_SHORT).show();
            }, 1000);

        }, 5000);


    }
    private void stopRecording() {
        if (!isRecording) return;

        isRecording = false;
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);



        // notify phone to close CSV
        Wearable.getMessageClient(this).sendMessage(
                connectedNodeId,
                CONTROL_STOP,
                new byte[0]
        );

        Intent serviceIntent = new Intent(this, WearSensorService.class);
        stopService(serviceIntent);

        handler.removeCallbacks(timerRunnable);
        textViewCounter.setText("Recording Time: 0s");
        Toast.makeText(this, "Recording stopped", Toast.LENGTH_SHORT).show();
    }



}