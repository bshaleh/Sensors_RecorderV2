package com.example.testwearapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;

import java.util.List;
import java.util.Locale;

public class RecordingActivity extends AppCompatActivity {

    private TextView textViewTimer, textViewStatus;
    private Button btnStop;
    private Handler handler = new Handler();
    private long startTime;
    private boolean isRecording = true;
    private String connectedNodeId;
    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRecording) {
                long elapsed = System.currentTimeMillis() - startTime;
                long seconds = elapsed / 1000;
                textViewTimer.setText(String.format(Locale.getDefault(), "Recording: %02d:%02d", seconds / 60, seconds % 60));
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_recording);
        // Keep screen on
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        );


        setContentView(R.layout.activity_recording);
        hideSystemUi();

        textViewTimer = findViewById(R.id.textViewTimer);
        textViewStatus = findViewById(R.id.textViewStatus);
        btnStop = findViewById(R.id.btnStop);

        startTime = System.currentTimeMillis();
        handler.post(timerRunnable);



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

        btnStop.setOnClickListener(v -> stopRecording());

    }
    private void hideSystemUi() {
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), null);
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    private void stopRecording() {
        isRecording = false;
        handler.removeCallbacksAndMessages(null);

        // Notify phone to stop saving watch data
        if (connectedNodeId != null) {
            Wearable.getMessageClient(this).sendMessage(connectedNodeId, "/wear_stop", new byte[0]);
        }

        // Stop foreground service on watch
        Intent serviceIntent = new Intent(this, WearSensorService.class);
        stopService(serviceIntent);

        finish(); // Close this activity
    }

    @Override
    protected void onDestroy() {
        if (isRecording) {
            stopRecording();
        }
        super.onDestroy();
    }
}