package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room Data Access Object for AccountEntity.
 */
@Dao
public interface AccountDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(AccountEntity account);

    @Update
    void update(AccountEntity account);

    @Delete
    void delete(AccountEntity account);

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    List<AccountEntity> getAll();

    @Query("SELECT * FROM accounts WHERE isActive = 1 ORDER BY createdAt ASC")
    List<AccountEntity> getActive();

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    AccountEntity getById(long id);

    @Query("SELECT * FROM accounts WHERE type = 'CASH' AND isActive = 1 LIMIT 1")
    AccountEntity getCashAccount();

    @Query("SELECT * FROM accounts WHERE type = :type AND isActive = 1")
    List<AccountEntity> getByType(String type);

    @Query("SELECT COALESCE(SUM(currentBalance), 0.0) FROM accounts WHERE isActive = 1 AND type != 'CREDIT_CARD'")
    double getTotalLiquidBalance();

    @Query("SELECT COALESCE(SUM(currentBalance), 0.0) FROM accounts WHERE isActive = 1 AND type = 'CASH'")
    double getCashBalance();

    @Query("SELECT COALESCE(SUM(currentBalance), 0.0) FROM accounts WHERE isActive = 1 AND type = 'CREDIT_CARD'")
    double getTotalCreditCardOutstanding();

    @Query("SELECT COUNT(*) FROM accounts")
    int count();
}
