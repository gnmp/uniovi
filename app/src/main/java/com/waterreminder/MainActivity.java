package com.waterreminder;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView textViewIntake;
    private Button buttonAddGlass;
    private Button buttonAddBottle;
    private Button buttonSettings;
    private Button buttonHistory;

    private int currentIntake = 0;
    private WaterReminderDatabase db;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = WaterReminderDatabase.getDatabase(this);

        textViewIntake = findViewById(R.id.textViewIntake);
        buttonAddGlass = findViewById(R.id.buttonAddGlass);
        buttonAddBottle = findViewById(R.id.buttonAddBottle);
        buttonSettings = findViewById(R.id.buttonSettings);
        buttonHistory = findViewById(R.id.buttonHistory);

        buttonAddGlass.setOnClickListener(v -> addWater(250));
        buttonAddBottle.setOnClickListener(v -> addWater(500));

        buttonSettings.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        buttonHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTodaysIntake();
    }

    private void loadTodaysIntake() {
        databaseExecutor.execute(() -> {
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            long dayStart = calendar.getTimeInMillis();

            calendar.add(Calendar.DAY_OF_YEAR, 1);
            long dayEnd = calendar.getTimeInMillis();

            final int todaysIntake = db.waterIntakeDao().getIntakeForDay(dayStart, dayEnd);

            runOnUiThread(() -> {
                currentIntake = todaysIntake;
                updateIntakeDisplay();
            });
        });
    }

    private void addWater(int amount) {
        currentIntake += amount;
        updateIntakeDisplay();

        WaterIntake newIntake = new WaterIntake();
        newIntake.amount = amount;
        newIntake.timestamp = System.currentTimeMillis();

        databaseExecutor.execute(() -> db.waterIntakeDao().insert(newIntake));
    }

    private void updateIntakeDisplay() {
        textViewIntake.setText(currentIntake + " ml");
    }
}
