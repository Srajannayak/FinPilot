package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room Data Access Object for SubscriptionEntity.
 */
@Dao
public interface SubscriptionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SubscriptionEntity sub);

    @Update
    void update(SubscriptionEntity sub);

    @Delete
    void delete(SubscriptionEntity sub);

    @Query("DELETE FROM subscriptions WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM subscriptions ORDER BY nextBillingDate ASC")
    List<SubscriptionEntity> getAll();

    @Query("SELECT * FROM subscriptions WHERE isActive = 1 ORDER BY nextBillingDate ASC")
    List<SubscriptionEntity> getActive();

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    SubscriptionEntity getById(long id);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM subscriptions WHERE isActive = 1")
    double getTotalMonthlySubscriptions();

    @Query("SELECT COUNT(*) FROM subscriptions WHERE isActive = 1")
    int countActive();
}
