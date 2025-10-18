package com.example.testwearapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.wearable.MessageClient;
import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.Wearable;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements MessageClient.OnMessageReceivedListener {
    //Mobile Activity
    private static final int REQUEST_PERMISSION_CODE = 123;
    private TextView  textViewConnection, textViewCounter,textProfile;
    private CheckBox checkBoxAccelerometer, checkBoxGyroscope, checkBoxGravity, checkBoxMagnetometer ,checkBoxOrientation;
    private Button btnStart, btnStop, btnEditProfile;
    private boolean isRecording = false;
    private long startTime = 0;
    private final Handler handler = new Handler();
    private Runnable timerRunnable;
    private static final String PATH = "/send_text";
    String profile_message;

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
        SharedPreferences sharedPref = getSharedPreferences("user_profile", Context.MODE_PRIVATE);
        boolean isRegistered = sharedPref.getBoolean("is_registered", false);
        if (!isRegistered) {
            // User has not entered data, go to ProfileActivity
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        }


        textViewConnection = findViewById(R.id.textViewConnection);
        textViewCounter = findViewById(R.id.textViewCounter);
        checkBoxAccelerometer = findViewById(R.id.checkBoxAccelerometer);
        checkBoxGyroscope = findViewById(R.id.checkBoxGyroscope);
        checkBoxGravity = findViewById(R.id.checkBoxGravity);
        checkBoxMagnetometer = findViewById(R.id.checkBoxMagnetometer);
        checkBoxOrientation = findViewById(R.id.checkBoxOrientation);
        spinner = findViewById(R.id.spinner);
        saveRate = findViewById(R.id.saveRateButton);
        selectedRate = findViewById(R.id.textSelectedRAte);

        String[] items = {"SENSOR_DELAY_FASTEST","SENSOR_DELAY_GAME","SENSOR_DELAY_UI","SENSOR_DELAY_NORMAL"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

       // textProfile = findViewById(R.id.textProfile);

        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);

        btnEditProfile = findViewById(R.id.buttonEditProfile);

        btnStart.setOnClickListener(v -> startRecording());
        btnStop.setOnClickListener(v -> stopRecording());

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });


        btnStart.setEnabled(true);
        btnStop.setEnabled(false);

        // ask permissions for storage
        checkPermissions();
        // check connection with watch
        checkWearConnection();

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
            @SuppressLint("SetTextI18n")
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
    @SuppressLint("SetTextI18n")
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
    protected void onPause() {
        super.onPause();
        Wearable.getMessageClient(this).removeListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Wearable.getMessageClient(this).addListener(this);
    }


    //  WEAR MESSAGE RECEIVING ----------------------
    @Override
    public void onMessageReceived(@NonNull MessageEvent messageEvent) {
        if (messageEvent.getPath().equals(PATH)) {
          //  profile_message = new String(messageEvent.getData());
            profile_message = Arrays.toString(messageEvent.getData());

           // textProfile.setText(profile_message);

            //String textInMain = profile_message;
         
            WearDataListenerService.setSavedText(profile_message);


        }

    }



    //CONNECTION CHECK ----------------------
    @SuppressLint("SetTextI18n")
    private void checkWearConnection() {
        Wearable.getNodeClient(this).getConnectedNodes()
                .addOnSuccessListener(nodes -> {
                    if (!nodes.isEmpty()) {
                        textViewConnection.setText("Watch Connection: Connected");
                        textViewConnection.setTextColor(Color.GREEN);

                    } else {
                        textViewConnection.setText("Watch Connection: Not Connected");
                        textViewConnection.setTextColor(Color.RED);
                    }
                });
    }

    //  RECORDING ----------------------
    @SuppressLint("SetTextI18n")
    private void startRecording() {
        if (!checkBoxAccelerometer.isChecked() && !checkBoxGyroscope.isChecked() && !checkBoxGravity.isChecked() && !checkBoxMagnetometer.isChecked() && !checkBoxOrientation.isChecked()) {
            Toast.makeText(this, "Enable at least One Sensor first!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isRecording) return;

        btnStart.setEnabled(false);
        btnStop.setEnabled(true);
        textViewCounter.setText("Starting in 5s...");
        textViewCounter.setTextColor(Color.rgb(255,165,0));
        Toast.makeText(this, "Recording will start in 5 seconds", Toast.LENGTH_SHORT).show();

        handler.postDelayed(() -> {
            isRecording = true;
            Intent serviceIntent = new Intent(this, SensorDataService.class);
            serviceIntent.putExtra("RECORD_ACCEL", checkBoxAccelerometer.isChecked());
            serviceIntent.putExtra("RECORD_GYRO", checkBoxGyroscope.isChecked());
            serviceIntent.putExtra("RECORD_GRAVITY", checkBoxGravity.isChecked());
            serviceIntent.putExtra("RECORD_MAGNETO", checkBoxMagnetometer.isChecked());
            serviceIntent.putExtra("RECORD_ORIENTATION", checkBoxOrientation.isChecked());
            startService(serviceIntent);

            startTime = System.currentTimeMillis();
            handler.post(timerRunnable);
            Toast.makeText(this, "Recording started in background.", Toast.LENGTH_LONG).show();
        }, 5000);

    }

    @SuppressLint("SetTextI18n")
    private void stopRecording() {
        if (!isRecording) return;

        isRecording = false;
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
        handler.removeCallbacks(timerRunnable);
        textViewCounter.setText("Recording Time: 0s");

        Intent serviceIntent = new Intent(this, SensorDataService.class);
        stopService(serviceIntent);

        Toast.makeText(this, "Recording stopped. File saved.", Toast.LENGTH_LONG).show();


    }


    // PERMISSIONS ----------------------
    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_PERMISSION_CODE);
        }
    }
}