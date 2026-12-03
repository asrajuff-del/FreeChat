package com.freechat.app;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        SharedPreferences prefs = getSharedPreferences("freechat", MODE_PRIVATE);
        String name = prefs.getString("user_name", "User");
        String uuid = prefs.getString("user_uuid", "0000");

        TextView tvName = findViewById(R.id.tvName);
        TextView tvUuid = findViewById(R.id.tvUuid);
        tvName.setText(name);
        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        tvUuid.setText("ID: " + uuid);
    }
}
