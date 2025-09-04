package com.waterreminder;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {WaterIntake.class}, version = 1, exportSchema = false)
public abstract class WaterReminderDatabase extends RoomDatabase {

    public abstract WaterIntakeDao waterIntakeDao();

    private static volatile WaterReminderDatabase INSTANCE;

    public static WaterReminderDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (WaterReminderDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            WaterReminderDatabase.class, "water_reminder_database")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
