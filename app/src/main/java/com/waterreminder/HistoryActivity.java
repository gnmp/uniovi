package com.waterreminder;

import android.graphics.Color;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.tabs.TabLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryActivity extends AppCompatActivity {

    private BarChart barChart;
    private TabLayout tabLayout;
    private WaterReminderDatabase db;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        Toolbar toolbar = findViewById(R.id.toolbarHistory);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        db = WaterReminderDatabase.getDatabase(this);
        barChart = findViewById(R.id.barChart);
        tabLayout = findViewById(R.id.tabLayoutHistory);

        setupChart();

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    loadWeeklyChartData();
                } else {
                    loadMonthlyChartData();
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        loadWeeklyChartData();
    }

    private void setupChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getLegend().setEnabled(false);

        barChart.setNoDataText("No data yet. Start logging your water intake!");
        barChart.setNoDataTextColor(ContextCompat.getColor(this, R.color.text_color_secondary));

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
    }

    private void loadWeeklyChartData() {
        databaseExecutor.execute(() -> {
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
            long startTime = calendar.getTimeInMillis();

            List<WaterIntake> weeklyIntake = db.waterIntakeDao().getIntakeBetween(startTime, System.currentTimeMillis() + 1000);

            Map<String, Integer> dailyMap = new LinkedHashMap<>();
            SimpleDateFormat sdf = new SimpleDateFormat("EEE", Locale.US);
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
            for (int i = 0; i < 7; i++) {
                dailyMap.put(sdf.format(cal.getTime()), 0);
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }

            for (WaterIntake intake : weeklyIntake) {
                String dayKey = sdf.format(new Date(intake.timestamp));
                if (dailyMap.containsKey(dayKey)) {
                    dailyMap.put(dayKey, dailyMap.get(dayKey) + intake.amount);
                }
            }

            updateChart(dailyMap, "Weekly Intake");
        });
    }

    private void loadMonthlyChartData() {
        databaseExecutor.execute(() -> {
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            long startTime = calendar.getTimeInMillis();

            List<WaterIntake> monthlyIntake = db.waterIntakeDao().getIntakeBetween(startTime, System.currentTimeMillis() + 1000);

            Map<String, Integer> dailyMap = new LinkedHashMap<>();
            int daysInMonth = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int i = 1; i <= daysInMonth; i++) {
                dailyMap.put(String.valueOf(i), 0);
            }

            SimpleDateFormat sdf = new SimpleDateFormat("d", Locale.US);
            for (WaterIntake intake : monthlyIntake) {
                String dayKey = sdf.format(new Date(intake.timestamp));
                dailyMap.put(dayKey, dailyMap.get(dayKey) + intake.amount);
            }

            updateChart(dailyMap, "Monthly Intake");
        });
    }

    private void updateChart(Map<String, Integer> dataMap, String label) {
        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>(dataMap.keySet());
        int index = 0;
        for (Integer value : dataMap.values()) {
            entries.add(new BarEntry(index, value));
            index++;
        }

        BarDataSet dataSet = new BarDataSet(entries, label);
        dataSet.setColor(ContextCompat.getColor(this, R.color.button_color));
        dataSet.setValueTextColor(ContextCompat.getColor(this, R.color.text_color_primary));
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        runOnUiThread(() -> {
            barChart.setData(barData);
            barChart.animateY(800);
            barChart.invalidate();
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
