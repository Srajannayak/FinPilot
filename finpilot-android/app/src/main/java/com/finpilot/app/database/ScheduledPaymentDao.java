package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room Data Access Object for ScheduledPaymentEntity.
 */
@Dao
public interface ScheduledPaymentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(ScheduledPaymentEntity payment);

    @Update
    void update(ScheduledPaymentEntity payment);

    @Delete
    void delete(ScheduledPaymentEntity payment);

    @Query("DELETE FROM scheduled_payments WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM scheduled_payments ORDER BY nextDueDate ASC")
    List<ScheduledPaymentEntity> getAll();

    @Query("SELECT * FROM scheduled_payments WHERE isActive = 1 ORDER BY nextDueDate ASC")
    List<ScheduledPaymentEntity> getActive();

    @Query("SELECT * FROM scheduled_payments WHERE id = :id LIMIT 1")
    ScheduledPaymentEntity getById(long id);

    @Query("SELECT * FROM scheduled_payments WHERE isActive = 1 AND nextDueDate <= :maxDate ORDER BY nextDueDate ASC")
    List<ScheduledPaymentEntity> getUpcomingDue(String maxDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM scheduled_payments WHERE isActive = 1")
    double getTotalMonthlyCommitments();

    @Query("SELECT COUNT(*) FROM scheduled_payments WHERE isActive = 1")
    int countActive();
}
