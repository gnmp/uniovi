package com.waterreminder;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface WaterIntakeDao {
    @Insert
    void insert(WaterIntake waterIntake);

    @Query("SELECT * FROM water_intake_history ORDER BY timestamp DESC")
    List<WaterIntake> getAll();

    @Query("SELECT SUM(amount) FROM water_intake_history WHERE timestamp >= :dayStart AND timestamp < :dayEnd")
    int getIntakeForDay(long dayStart, long dayEnd);

    @Query("SELECT * FROM water_intake_history WHERE timestamp >= :startTime AND timestamp < :endTime ORDER BY timestamp ASC")
    List<WaterIntake> getIntakeBetween(long startTime, long endTime);
}
