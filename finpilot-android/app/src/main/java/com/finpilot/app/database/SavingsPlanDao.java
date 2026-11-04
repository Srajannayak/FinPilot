package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * DAO for Savings Plans, Recurring Commitments & Goal Allocations.
 */
@Dao
public interface SavingsPlanDao {

    @Query("SELECT * FROM savings_plans ORDER BY createdAt DESC")
    List<SavingsPlanEntity> getAll();

    @Query("SELECT * FROM savings_plans WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    List<SavingsPlanEntity> getActive();

    @Query("SELECT * FROM savings_plans WHERE status = 'ACTIVE' AND planType = :type ORDER BY createdAt DESC")
    List<SavingsPlanEntity> getPlansByType(String type);

    @Query("SELECT * FROM savings_plans WHERE status = 'ACTIVE' AND nextContributionDate IS NOT NULL ORDER BY nextContributionDate ASC")
    List<SavingsPlanEntity> getUpcomingPlans();

    @Query("SELECT COALESCE(SUM(currentAmount), 0.0) FROM savings_plans WHERE status = 'ACTIVE'")
    double getTotalAllocated();

    @Query("SELECT * FROM savings_plans WHERE id = :id LIMIT 1")
    SavingsPlanEntity getById(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SavingsPlanEntity entity);

    @Update
    void update(SavingsPlanEntity entity);

    @Delete
    void delete(SavingsPlanEntity entity);

    @Query("DELETE FROM savings_plans WHERE id = :id")
    void deleteById(long id);

    // Contribution history
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertContribution(PlanContributionEntity contribution);

    @Query("SELECT * FROM plan_contributions WHERE planId = :planId ORDER BY createdAt DESC")
    List<PlanContributionEntity> getContributionsForPlan(long planId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM plan_contributions WHERE planId = :planId")
    double getTotalContributedForPlan(long planId);
}
