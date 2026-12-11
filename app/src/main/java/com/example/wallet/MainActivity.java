package com.example.wallet;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

// الشاشة الوحيدة في التطبيق: بتقرا الرصيد من ملف balance.json وتوريه.
public class MainActivity extends Activity {

    private TextView balanceText;
    private TextView statusText;
    private int refreshes = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        balanceText = findViewById(R.id.balanceText);
        statusText = findViewById(R.id.statusText);
        Button refreshButton = findViewById(R.id.refreshButton);

        showBalance(); // أول قراءة أول ما التطبيق يفتح

        refreshButton.setOnClickListener(v -> showBalance());
    }

    // نفتح ملف الرصيد من assets، نقراه، ونطلع منه الرقم والعملة.
    private void showBalance() {
        try {
            InputStream in = getAssets().open("balance.json");
            byte[] bytes = new byte[in.available()];
            in.read(bytes);
            in.close();

            JSONObject json = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
            double balance = json.getDouble("balance");
            String currency = json.getString("currency");

            balanceText.setText(String.format(Locale.US, "%.2f %s", balance, currency));

            refreshes = refreshes + 1;
            statusText.setText("تحديث رقم " + refreshes);
        } catch (Exception e) {
            balanceText.setText("--");
            statusText.setText("مشكلة في قراءة الملف: " + e.getMessage());
        }
    }
}
