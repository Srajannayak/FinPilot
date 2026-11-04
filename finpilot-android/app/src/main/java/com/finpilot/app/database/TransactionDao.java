package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Room Data Access Object for TransactionEntity (v3). */
@Dao
public interface TransactionDao {

    @Insert
    long insert(TransactionEntity entity);

    @Update
    void update(TransactionEntity entity);

    @Delete
    void delete(TransactionEntity entity);

    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    List<TransactionEntity> getAll();

    @Query("SELECT * FROM transactions WHERE status = 'PENDING' ORDER BY createdAt DESC")
    List<TransactionEntity> getPending();

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    TransactionEntity findById(long id);

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    TransactionEntity getById(long id);

    @Query("SELECT * FROM transactions WHERE sourceReference = :ref LIMIT 1")
    TransactionEntity findBySourceReference(String ref);

    @Query("SELECT * FROM transactions WHERE createdAt >= :minTimestamp ORDER BY createdAt DESC")
    List<TransactionEntity> getRecentTransactions(long minTimestamp);

    @Query("SELECT * FROM transactions WHERE date = :date ORDER BY createdAt DESC")
    List<TransactionEntity> getTransactionsByDate(String date);

    @Query("UPDATE transactions SET status = :status, remoteId = :remoteId WHERE id = :id")
    void updateStatus(long id, String status, String remoteId);

    @Query("UPDATE transactions SET title = :title, amount = :amount, category = :category, type = :type WHERE id = :id")
    void updateTransactionDetails(long id, String title, double amount, String category, String type);

    @Query("UPDATE transactions SET counterpartyName = :name, counterpartyType = :type, transactionIntent = :intent, category = :category, isReimbursement = :isReimb, userConfirmed = 1, needsReview = 0, classificationSource = 'USER_CONFIRMED' WHERE id = :id")
    void updateSemanticDetails(long id, String name, String type, String intent, String category, boolean isReimb);

    @Query("UPDATE transactions SET relatedTransactionId = :relatedId WHERE id = :id")
    void linkRelatedTransaction(long id, Long relatedId);

    @Query("SELECT * FROM transactions WHERE needsReview = 1 ORDER BY createdAt DESC")
    List<TransactionEntity> getNeedsReviewTransactions();

    @Query("SELECT COUNT(*) FROM transactions WHERE needsReview = 1")
    int countNeedsReview();

    @Query("DELETE FROM transactions WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM transactions")
    void deleteAll();

    @Query("SELECT COUNT(*) FROM transactions WHERE status = 'SYNCED'")
    int countSynced();

    @Query("SELECT COUNT(*) FROM transactions WHERE status = 'PENDING'")
    int countPending();

    @Query("SELECT COUNT(*) FROM transactions")
    int countTotal();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'expense' AND (eventType IS NULL OR eventType NOT IN ('SAVINGS_CONTRIBUTION', 'RD_CONTRIBUTION', 'SIP_CONTRIBUTION', 'INVESTMENT_CONTRIBUTION', 'SAVINGS_TRANSFER', 'INTERNAL_TRANSFER', 'REFUND', 'REVERSAL'))")
    double getTotalExpense();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'income' AND (eventType IS NULL OR eventType NOT IN ('REFUND', 'REVERSAL'))")
    double getTotalIncome();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE eventType IN ('SAVINGS_CONTRIBUTION', 'RD_CONTRIBUTION', 'SAVINGS_TRANSFER')")
    double getTotalSavings();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE eventType IN ('SIP_CONTRIBUTION', 'INVESTMENT_CONTRIBUTION')")
    double getTotalInvestments();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE eventType IN ('SAVINGS_CONTRIBUTION', 'RD_CONTRIBUTION', 'SIP_CONTRIBUTION', 'INVESTMENT_CONTRIBUTION', 'SAVINGS_TRANSFER')")
    double getTotalSavingsAndInvestments();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE eventType = 'REFUND' OR eventType = 'REVERSAL'")
    double getTotalRefunds();

    @Query("SELECT * FROM transactions WHERE eventType = :eventType ORDER BY createdAt DESC")
    List<TransactionEntity> getTransactionsByEventType(String eventType);

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = 'expense' AND (eventType IS NULL OR eventType NOT IN ('SAVINGS_CONTRIBUTION', 'RD_CONTRIBUTION', 'SIP_CONTRIBUTION', 'INVESTMENT_CONTRIBUTION', 'SAVINGS_TRANSFER', 'INTERNAL_TRANSFER', 'REFUND', 'REVERSAL')) GROUP BY category ORDER BY total DESC")
    List<CategoryTotal> getCategorySpending();

    @Query("SELECT * FROM transactions WHERE title LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR sourceReference LIKE '%' || :query || '%' OR counterpartyName LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    List<TransactionEntity> search(String query);
}
