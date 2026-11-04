package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Data Access Object for local offline merchant-category learning rules.
 */
@Dao
public interface MerchantLearningDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveLearnedPreference(MerchantLearningEntity entity);

    @Query("SELECT * FROM merchant_learning WHERE merchantKey = :key LIMIT 1")
    MerchantLearningEntity findByKey(String key);

    @Query("SELECT * FROM merchant_learning ORDER BY updatedAt DESC")
    List<MerchantLearningEntity> getAll();

    @Query("DELETE FROM merchant_learning WHERE merchantKey = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM merchant_learning")
    void deleteAll();
}
