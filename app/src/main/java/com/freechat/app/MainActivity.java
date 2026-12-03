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

        // अगर यूज़र पहले से लॉगिन है, तो सीधे ChatList में भेज दें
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
                Toast.makeText(this, "कृपया नाम और पासवर्ड दोनों भरें!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Unique ID जनरेट करें (जैसे: raju#4821)
            String cleanName = name.replaceAll("[^a-zA-Z0-9]", "");
            if (cleanName.isEmpty()) cleanName = "user";
            int randomNum = new Random().nextInt(9000) + 1000; // 1000 से 9999
            String uuid = cleanName.toLowerCase() + "#" + randomNum;

            // SharedPreferences में सेव करें
            prefs.edit()
                .putString("user_name", name)
                .putString("user_password", password) // सुरक्षा के लिए बाद में इसे Hash करेंगे
                .putString("user_uuid", uuid)
                .apply();

            Toast.makeText(this, "अकाउंट बन गया!\nआपकी ID है: " + uuid, Toast.LENGTH_LONG).show();

            // Chat List में जाएँ
            startActivity(new Intent(this, ChatListActivity.class));
            finish();
        });
    }
}
