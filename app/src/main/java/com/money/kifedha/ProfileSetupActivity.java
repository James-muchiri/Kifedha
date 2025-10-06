package com.money.kifedha;


import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class ProfileSetupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_setup);

        EditText etPreferredName = findViewById(R.id.et_preferred_name);
        Button btnSave = findViewById(R.id.btn_save);

        btnSave.setOnClickListener(v -> {
            String preferredName = etPreferredName.getText().toString();
            if (!preferredName.isEmpty()) {
                saveProfile(preferredName);
                Intent intent = new Intent(ProfileSetupActivity.this, HomeActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Please enter a preferred name", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfile(String preferredName) {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS Profile (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT)");
        db.execSQL("INSERT INTO Profile (name) VALUES (?)", new String[]{preferredName});
        db.close();
        Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show();
    }
}