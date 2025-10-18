package com.example.testwearapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ProfileActivity_watch extends AppCompatActivity {
    private EditText editTextName, editTextAge, editTextHeight, editTextWeight;
    private Button buttonSave;
    private SharedPreferences sharedPref;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile_watch);
        // Initialize UI components
        editTextName = findViewById(R.id.editTextName);
        editTextAge = findViewById(R.id.editTextAge);
        editTextHeight = findViewById(R.id.editTextHeight);
        editTextWeight = findViewById(R.id.editTextWeight);
        buttonSave = findViewById(R.id.buttonSaveProfile);

        // Initialize SharedPreferences
        sharedPref = getSharedPreferences("user_profile_watch", Context.MODE_PRIVATE);

        // Check if data already exists to pre-populate the fields for editing
        loadUserProfile();

        // Set click listener for the save button
        buttonSave.setOnClickListener(v -> saveAndNavigate());

    }

    private void loadUserProfile() {
        String name = sharedPref.getString("name", "");
        String age = sharedPref.getString("age", "");
        String height = sharedPref.getString("height", "");
        String weight = sharedPref.getString("weight", "");

        if (!name.isEmpty()) {
            editTextName.setText(name);
            editTextAge.setText(age);
            editTextHeight.setText(height);
            editTextWeight.setText(weight);
        }
    }

    private void saveAndNavigate() {
        // Get data from EditText fields
        String name = editTextName.getText().toString().trim();
        String age = editTextAge.getText().toString().trim();
        String height = editTextHeight.getText().toString().trim();
        String weight = editTextWeight.getText().toString().trim();

        // Basic validation
        if (name.isEmpty() || age.isEmpty() || height.isEmpty() || weight.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save data to SharedPreferences
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putString("name", name);
        editor.putString("age", age);
        editor.putString("height", height);
        editor.putString("weight", weight);
        editor.putBoolean("is_registered", true); // Flag to mark that user data has been saved
        editor.apply();

        Toast.makeText(this, "Profile saved successfully.", Toast.LENGTH_SHORT).show();

        // Navigate to MainActivity
        Intent intent = new Intent(ProfileActivity_watch.this, MainActivity.class);
        startActivity(intent);
        finish(); // Close this activity so it's not on the back stack
    }
}