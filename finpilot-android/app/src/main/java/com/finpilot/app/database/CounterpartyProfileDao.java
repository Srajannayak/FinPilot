package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CounterpartyProfileDao {

    @Query("SELECT * FROM counterparty_profiles WHERE counterpartyKey = :key LIMIT 1")
    CounterpartyProfileEntity getByKey(String key);

    @Query("SELECT * FROM counterparty_profiles ORDER BY updatedAt DESC")
    List<CounterpartyProfileEntity> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveProfile(CounterpartyProfileEntity profile);

    @Query("DELETE FROM counterparty_profiles WHERE counterpartyKey = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM counterparty_profiles")
    void deleteAll();
}
