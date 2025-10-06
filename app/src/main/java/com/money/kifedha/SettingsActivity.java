package com.money.kifedha;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class SettingsActivity extends AppCompatActivity {

    private EditText etPhoneNumber; // Removed etUserName since it's missing from XML
    private Switch switchAutoSync, switchNotifications; // Removed switchDarkMode
    private Button btnSaveProfile, btnClearData, btnAbout; // Removed btnExportData
    private TextView tvAppVersion, tvDataStats;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        initializeViews();
        setupPreferences();
        loadUserProfile();
        loadDataStats();
        setupClickListeners();
        setupBottomNavigation();
    }

    private void initializeViews() {
        // Only initialize views that exist in the XML
        etPhoneNumber = findViewById(R.id.et_phone_number);
        switchAutoSync = findViewById(R.id.switch_auto_sync);
        switchNotifications = findViewById(R.id.switch_notifications);
        btnSaveProfile = findViewById(R.id.btn_save_profile);
        btnClearData = findViewById(R.id.btn_clear_data);
        btnAbout = findViewById(R.id.btn_about);
        tvAppVersion = findViewById(R.id.tv_app_version);
        tvDataStats = findViewById(R.id.tv_data_stats);
    }

    private void setupPreferences() {
        prefs = getSharedPreferences("KifedhaPrefs", MODE_PRIVATE);

        // Load saved preferences (removed dark mode)
        switchAutoSync.setChecked(prefs.getBoolean("auto_sync", true));
        switchNotifications.setChecked(prefs.getBoolean("notifications", true));

        // Set app version
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            tvAppVersion.setText("Version " + version);
        } catch (Exception e) {
            tvAppVersion.setText("Version 1.0");
        }
    }

    private void loadUserProfile() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        Cursor cursor = db.rawQuery("SELECT name FROM Profile ORDER BY id DESC LIMIT 1", null);
        if (cursor.moveToFirst()) {
            // Only set phone number since name field is missing from XML
            String name = cursor.getString(0);
            if (name != null) {
                etPhoneNumber.setText(name);
            }
        }
        cursor.close();
        db.close();
    }

    private void loadDataStats() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM Transactions", null);
        int transactionCount = 0;
        if (cursor.moveToFirst()) {
            transactionCount = cursor.getInt(0);
        }
        cursor.close();

        cursor = db.rawQuery("SELECT MIN(date), MAX(date) FROM Transactions", null);
        String dateRange = "No data";
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            String minDate = cursor.getString(0);
            String maxDate = cursor.getString(1);
            dateRange = minDate + " to " + maxDate;
        }
        cursor.close();
        db.close();

        tvDataStats.setText(String.format("%d transactions\n%s", transactionCount, dateRange));
    }

    private void setupClickListeners() {
        btnSaveProfile.setOnClickListener(v -> saveUserProfile());
        btnClearData.setOnClickListener(v -> showClearDataDialog());
        btnAbout.setOnClickListener(v -> showAboutDialog());

        // Save preferences when switches change
        switchAutoSync.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_sync", isChecked).apply();
            Toast.makeText(this, "Auto-sync " + (isChecked ? "enabled" : "disabled"), Toast.LENGTH_SHORT).show();
        });

        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("notifications", isChecked).apply();
            Toast.makeText(this, "Notifications " + (isChecked ? "enabled" : "disabled"), Toast.LENGTH_SHORT).show();
        });

        // Removed dark mode switch listener since it's not in XML
    }

    private void saveUserProfile() {
        String phone = etPhoneNumber.getText().toString().trim();

        // Since name field is missing from XML, we'll use existing name or default
        String name = getSavedName(); // Get existing name
        if (name == null || name.isEmpty()) {
            name = "User"; // Default name
        }

        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        try {
            // Clear existing profile and insert new one
            db.execSQL("DELETE FROM Profile");
            db.execSQL("INSERT INTO Profile (name, phone) VALUES (?, ?)",
                    new String[]{name, phone});

            Toast.makeText(this, "Profile saved successfully!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error saving profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            db.close();
        }
    }

    private String getSavedName() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
        String name = null;
        Cursor cursor = db.rawQuery("SELECT name FROM Profile ORDER BY id DESC LIMIT 1", null);
        if (cursor.moveToFirst()) {
            name = cursor.getString(0);
        }
        cursor.close();
        db.close();
        return name;
    }

    private void showClearDataDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Clear All Data")
                .setMessage("This will permanently delete all your transactions and cannot be undone. Are you sure?")
                .setPositiveButton("Clear All", (dialog, which) -> {
                    clearAllData();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearAllData() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        try {
            int deletedTransactions = db.delete("Transactions", null, null);
            Toast.makeText(this, "Cleared " + deletedTransactions + " transactions", Toast.LENGTH_SHORT).show();
            loadDataStats(); // Refresh stats

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error clearing data: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            db.close();
        }
    }

    // Removed exportData() method since button is missing from XML

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("About Kifedha")
                .setMessage("Kifedha - Your M-Pesa Transaction Manager\n\n" +
                        "Automatically reads and categorizes your M-Pesa SMS messages to help you track your finances.\n\n" +
                        "Features:\n" +
                        "• Automatic SMS parsing\n" +
                        "• Transaction categorization\n" +
                        "• Spending insights\n" +
                        "• Data management\n\n" +
                        "Made with care for Kenyan mobile money users.")
                .setPositiveButton("OK", null)
                .show();
    }


    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // Set Home as selected by default
        bottomNav.setSelectedItemId(R.id.nav_home);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Navigate to transactions activity
                Intent intent = new Intent(SettingsActivity.this, HomeActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_transactions) {
                // Navigate to transactions activity
                Intent intent = new Intent(SettingsActivity.this, TransactionsActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_add) {
                // Navigate to add transaction activity
                Intent intent = new Intent(SettingsActivity.this, AddTransactionActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_categories) {
                // Navigate to categories activity
                Intent intent = new Intent(SettingsActivity.this, CategoriesActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_settings) {
                // Navigate to settings activity
                Intent intent = new Intent(SettingsActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }
}