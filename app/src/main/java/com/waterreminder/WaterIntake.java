package com.waterreminder;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "water_intake_history")
public class WaterIntake {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int amount; // in milliliters

    public long timestamp; // epoch milliseconds
}
