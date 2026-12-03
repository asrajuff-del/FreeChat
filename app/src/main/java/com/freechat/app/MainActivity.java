package com.freechat.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private EditText etName, etPassword;
    private TextView btnCreate;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        prefs = getSharedPreferences("freechat", MODE_PRIVATE);
        String savedName = prefs.getString("user_name", null);

        // If user is already logged in, go straight to ChatList
        if (savedName != null) {
            startActivity(new Intent(this, ChatListActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        etName = findViewById(R.id.etName);
        etPassword = findViewById(R.id.etPassword);
        btnCreate = findViewById(R.id.btnCreate);

        btnCreate.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(password)) {
                Toast.makeText(this, "Please enter both Name and Password!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Generate Unique ID (e.g., raju#4821)
            String cleanName = name.replaceAll("[^a-zA-Z0-9]", "");
            if (cleanName.isEmpty()) cleanName = "user";
            int randomNum = new Random().nextInt(9000) + 1000; // 1000 to 9999
            String uuid = cleanName.toLowerCase() + "#" + randomNum;

            // Save to SharedPreferences
            prefs.edit()
                .putString("user_name", name)
                .putString("user_password", password)
                .putString("user_uuid", uuid)
                .apply();

            Toast.makeText(this, "Account Created!\nYour ID: " + uuid, Toast.LENGTH_LONG).show();

            // Navigate to Chat List
            startActivity(new Intent(this, ChatListActivity.class));
            finish();
        });
    }
}
