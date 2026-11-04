package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * DAO for DebtTracker ("Money Out There" — Lent & Owed).
 */
@Dao
public interface DebtTrackerDao {

    @Query("SELECT * FROM debt_tracker ORDER BY createdAt DESC")
    List<DebtTrackerEntity> getAll();

    @Query("SELECT * FROM debt_tracker WHERE type = 'LENT' ORDER BY (status = 'SETTLED') ASC, createdAt DESC")
    List<DebtTrackerEntity> getMoneyOwedToMe();

    @Query("SELECT * FROM debt_tracker WHERE type = 'OWED' ORDER BY (status = 'SETTLED') ASC, createdAt DESC")
    List<DebtTrackerEntity> getMoneyIOwe();

    @Query("SELECT * FROM debt_tracker WHERE type = 'LENT' AND status IN ('PENDING', 'PARTIALLY_PAID') ORDER BY createdAt ASC")
    List<DebtTrackerEntity> getActiveMoneyOwedToMe();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM debt_tracker WHERE type = 'LENT' AND status IN ('PENDING', 'PARTIALLY_PAID')")
    double getTotalOwedToMe();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM debt_tracker WHERE type = 'OWED' AND status IN ('PENDING', 'PARTIALLY_PAID')")
    double getTotalIOwe();

    @Query("SELECT COUNT(*) FROM debt_tracker WHERE type = 'LENT' AND status IN ('PENDING', 'PARTIALLY_PAID') AND dueDate IS NOT NULL AND dueDate <= :currentDate")
    int getOverdueCount(String currentDate);

    @Query("SELECT * FROM debt_tracker WHERE id = :id LIMIT 1")
    DebtTrackerEntity getById(long id);

    @Query("SELECT * FROM debt_tracker WHERE linkedTransactionId = :txId LIMIT 1")
    DebtTrackerEntity getByLinkedTransactionId(long txId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DebtTrackerEntity entity);

    @Update
    void update(DebtTrackerEntity entity);

    @Delete
    void delete(DebtTrackerEntity entity);

    @Query("DELETE FROM debt_tracker WHERE id = :id")
    void deleteById(long id);
}
