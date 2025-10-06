package com.money.kifedha;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Delay to show splash screen
        new Handler().postDelayed(() -> {
            String preferredName = getSavedProfileName();
            if (preferredName != null && !preferredName.isEmpty()) {
                Intent intent = new Intent(MainActivity.this, HomeActivity.class);
                startActivity(intent);
            } else {
                Intent intent = new Intent(MainActivity.this, OnboardingActivity.class);
                startActivity(intent);
            }
            finish(); // Close splash screen
        }, 2000); // 2-second delay
    }

    private String getSavedProfileName() {
        try {
            SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
            Cursor cursor = db.rawQuery("SELECT name FROM Profile ORDER BY id DESC LIMIT 1", null);
            String name = null;
            if (cursor.moveToFirst()) {
                name = cursor.getString(0);
            }
            cursor.close();
            db.close();
            return name;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}