package com.waterreminder;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TimePicker;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.switchmaterial.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class SettingsActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "WaterReminderPrefs";
    public static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    public static final String KEY_REMINDER_TYPE = "reminder_type";
    public static final String KEY_INTERVAL = "reminder_interval";
    public static final String KEY_HOUR = "reminder_hour";
    public static final String KEY_MINUTE = "reminder_minute";
    public static final String KEY_DAYS = "reminder_days";
    private static final int CALENDAR_PERMISSION_REQUEST_CODE = 100;

    private MaterialSwitch switchReminder;
    private RadioGroup radioGroupReminderType;
    private TextInputLayout layoutInterval;
    private EditText editTextInterval;
    private TimePicker timePicker;
    private ChipGroup chipGroupDays;
    private Button buttonSave;
    private Button buttonExportCalendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchReminder = findViewById(R.id.switchReminder);
        radioGroupReminderType = findViewById(R.id.radioGroupReminderType);
        layoutInterval = findViewById(R.id.layoutInterval);
        editTextInterval = findViewById(R.id.editTextInterval);
        timePicker = findViewById(R.id.timePicker);
        chipGroupDays = findViewById(R.id.chipGroupDays);
        buttonSave = findViewById(R.id.buttonSave);
        buttonExportCalendar = findViewById(R.id.buttonExportCalendar);

        radioGroupReminderType.setOnCheckedChangeListener((group, checkedId) -> updateVisibility(checkedId == R.id.radioFixedInterval));
        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> setControlsEnabled(isChecked));
        buttonSave.setOnClickListener(v -> {
            saveSettings();
            setReminderAlarm();
            finish();
        });
        buttonExportCalendar.setOnClickListener(v -> requestCalendarPermissions());
        loadSettings();
    }

    private void setControlsEnabled(boolean isEnabled) {
        radioGroupReminderType.setEnabled(isEnabled);
        for (int i = 0; i < radioGroupReminderType.getChildCount(); i++) {
            radioGroupReminderType.getChildAt(i).setEnabled(isEnabled);
        }
        layoutInterval.setEnabled(isEnabled);
        editTextInterval.setEnabled(isEnabled);
        timePicker.setEnabled(isEnabled);
        buttonExportCalendar.setEnabled(isEnabled);
        for (int i = 0; i < chipGroupDays.getChildCount(); i++) {
            chipGroupDays.getChildAt(i).setEnabled(isEnabled);
        }
    }

    private void updateVisibility(boolean isFixedInterval) {
        layoutInterval.setVisibility(isFixedInterval ? View.VISIBLE : View.GONE);
        timePicker.setVisibility(isFixedInterval ? View.GONE : View.VISIBLE);
    }

    private void loadSettings() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false);
        switchReminder.setChecked(reminderEnabled);
        setControlsEnabled(reminderEnabled);
        int reminderType = prefs.getInt(KEY_REMINDER_TYPE, R.id.radioFixedInterval);
        radioGroupReminderType.check(reminderType);
        updateVisibility(reminderType == R.id.radioFixedInterval);
        editTextInterval.setText(String.valueOf(prefs.getInt(KEY_INTERVAL, 30)));
        timePicker.setHour(prefs.getInt(KEY_HOUR, 12));
        timePicker.setMinute(prefs.getInt(KEY_MINUTE, 0));
        Set<String> selectedDays = prefs.getStringSet(KEY_DAYS, new HashSet<>());
        for (int i = 0; i < chipGroupDays.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupDays.getChildAt(i);
            chip.setChecked(selectedDays.contains(chip.getText().toString()));
        }
    }

    private void saveSettings() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.putBoolean(KEY_REMINDER_ENABLED, switchReminder.isChecked());
        editor.putInt(KEY_REMINDER_TYPE, radioGroupReminderType.getCheckedRadioButtonId());
        try {
            editor.putInt(KEY_INTERVAL, Integer.parseInt(editTextInterval.getText().toString()));
        } catch (NumberFormatException e) {
            editor.putInt(KEY_INTERVAL, 30);
        }
        editor.putInt(KEY_HOUR, timePicker.getHour());
        editor.putInt(KEY_MINUTE, timePicker.getMinute());
        Set<String> selectedDays = new HashSet<>();
        for (int i = 0; i < chipGroupDays.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupDays.getChildAt(i);
            if (chip.isChecked()) {
                selectedDays.add(chip.getText().toString());
            }
        }
        editor.putStringSet(KEY_DAYS, selectedDays);
        editor.apply();
    }

    private void setReminderAlarm() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false);
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderBroadcastReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (reminderEnabled) {
            int reminderType = prefs.getInt(KEY_REMINDER_TYPE, R.id.radioFixedInterval);
            if (reminderType == R.id.radioFixedInterval) {
                int intervalMinutes = prefs.getInt(KEY_INTERVAL, 30);
                long intervalMillis = (long) intervalMinutes * 60 * 1000;
                alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + intervalMillis, intervalMillis, pendingIntent);
            } else {
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, prefs.getInt(KEY_HOUR, 12));
                calendar.set(Calendar.MINUTE, prefs.getInt(KEY_MINUTE, 0));
                calendar.set(Calendar.SECOND, 0);
                if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }
                if (canScheduleExactAlarms()) {
                    alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent);
                } else {
                    Log.e("SettingsActivity", "Cannot schedule exact alarms.");
                }
            }
        } else {
            alarmManager.cancel(pendingIntent);
        }
    }

    private boolean canScheduleExactAlarms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return getSystemService(AlarmManager.class).canScheduleExactAlarms();
        }
        return true;
    }

    private void requestCalendarPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_CALENDAR, Manifest.permission.READ_CALENDAR}, CALENDAR_PERMISSION_REQUEST_CODE);
            } else {
                exportRemindersToCalendar();
            }
        } else {
            exportRemindersToCalendar();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CALENDAR_PERMISSION_REQUEST_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            exportRemindersToCalendar();
        } else {
            Toast.makeText(this, "Calendar permission is required.", Toast.LENGTH_LONG).show();
        }
    }

    private void exportRemindersToCalendar() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (prefs.getInt(KEY_REMINDER_TYPE, R.id.radioFixedInterval) != R.id.radioCustomTime) {
            Toast.makeText(this, "Only custom time reminders can be exported.", Toast.LENGTH_LONG).show();
            return;
        }
        long calID = getPrimaryCalendarId();
        if (calID == -1) {
            Toast.makeText(this, "No writable calendar found.", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> selectedDays = prefs.getStringSet(KEY_DAYS, new HashSet<>());
        if (selectedDays.isEmpty()) {
            Toast.makeText(this, "Please select at least one day to export.", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder bydayRule = new StringBuilder();
        for (String day : selectedDays) {
            bydayRule.append(day.substring(0, 2).toUpperCase(Locale.US)).append(",");
        }
        bydayRule.setLength(bydayRule.length() - 1);

        Calendar startMillis = Calendar.getInstance();
        startMillis.set(Calendar.HOUR_OF_DAY, prefs.getInt(KEY_HOUR, 12));
        startMillis.set(Calendar.MINUTE, prefs.getInt(KEY_MINUTE, 0));

        ContentValues values = new ContentValues();
        values.put(CalendarContract.Events.DTSTART, startMillis.getTimeInMillis());
        values.put(CalendarContract.Events.DTEND, startMillis.getTimeInMillis() + 30 * 60 * 1000); // 30 min duration
        values.put(CalendarContract.Events.TITLE, "💧 Drink Water Reminder");
        values.put(CalendarContract.Events.DESCRIPTION, "A friendly reminder from your Water Reminder App to stay hydrated!");
        values.put(CalendarContract.Events.CALENDAR_ID, calID);
        values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
        values.put(CalendarContract.Events.RRULE, "FREQ=WEEKLY;BYDAY=" + bydayRule.toString());

        ContentResolver cr = getContentResolver();
        if (checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            cr.insert(CalendarContract.Events.CONTENT_URI, values);
            Toast.makeText(this, "Reminders exported successfully!", Toast.LENGTH_SHORT).show();
        }
    }

    private long getPrimaryCalendarId() {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            return -1;
        }

        String[] projection = { CalendarContract.Calendars._ID };
        String selection = CalendarContract.Calendars.VISIBLE + " = 1 AND " + CalendarContract.Calendars.IS_PRIMARY + " = 1";
        Cursor cursor = getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null);

        if (cursor != null && cursor.moveToFirst()) {
            long id = cursor.getLong(0);
            cursor.close();
            return id;
        }

        selection = CalendarContract.Calendars.VISIBLE + " = 1";
        cursor = getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            long id = cursor.getLong(0);
            cursor.close();
            return id;
        }

        return -1;
    }
}
