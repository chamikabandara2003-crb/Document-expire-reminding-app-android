package com.example.documentexpiryreminder;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SettingsActivity extends AppCompatActivity {

    private static final int[] DAY_OPTIONS = {1, 3, 7, 14, 30};

    private DbHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        db = new DbHelper(this);
        ReminderScheduler.createChannel(this);

        SwitchCompat switchEnabled = findViewById(R.id.switchEnabled);
        Spinner spinnerDays = findViewById(R.id.spinnerDays);
        Button buttonTest = findViewById(R.id.buttonTest);

        String[] labels = new String[DAY_OPTIONS.length];
        for (int i = 0; i < DAY_OPTIONS.length; i++) {
            labels[i] = DAY_OPTIONS[i] + (DAY_OPTIONS[i] == 1 ? " day before" : " days before");
        }
        spinnerDays.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, labels));

        switchEnabled.setChecked(ReminderScheduler.isEnabled(this));

        int saved = ReminderScheduler.getDaysBefore(this);
        for (int i = 0; i < DAY_OPTIONS.length; i++) {
            if (DAY_OPTIONS[i] == saved) {
                spinnerDays.setSelection(i);
            }
        }

        switchEnabled.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                askNotificationPermission();
            }
            db.setSetting(ReminderScheduler.KEY_ENABLED, String.valueOf(checked));
            ReminderScheduler.rescheduleAll(this);
        });

        spinnerDays.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                db.setSetting(ReminderScheduler.KEY_DAYS, String.valueOf(DAY_OPTIONS[position]));
                ReminderScheduler.rescheduleAll(SettingsActivity.this);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        buttonTest.setOnClickListener(view -> {
            askNotificationPermission();
            ReminderScheduler.sendTest(this);
            Toast.makeText(this,
                    "A test reminder will appear in about 5 seconds. You can lock your phone to test.",
                    Toast.LENGTH_LONG).show();
        });
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }
}