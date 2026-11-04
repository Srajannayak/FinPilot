package com.finpilot.app.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * Room database singleton for FinPilot Android.
 */
@Database(entities = {
        TransactionEntity.class,
        MerchantLearningEntity.class,
        CounterpartyProfileEntity.class,
        DebtTrackerEntity.class,
        SavingsPlanEntity.class,
        PlanContributionEntity.class,
        ChatConversationEntity.class,
        ChatMessageEntity.class,
        AccountEntity.class,
        ScheduledPaymentEntity.class,
        SubscriptionEntity.class
}, version = 8, exportSchema = false)
public abstract class LocalTransactionDatabase extends RoomDatabase {

    private static LocalTransactionDatabase instance;
    private static final String DB_NAME = "finpilot_local.db";

    public abstract TransactionDao transactionDao();
    public abstract MerchantLearningDao merchantLearningDao();
    public abstract CounterpartyProfileDao counterpartyProfileDao();
    public abstract DebtTrackerDao debtTrackerDao();
    public abstract SavingsPlanDao savingsPlanDao();
    public abstract ChatHistoryDao chatHistoryDao();
    public abstract AccountDao accountDao();
    public abstract ScheduledPaymentDao scheduledPaymentDao();
    public abstract SubscriptionDao subscriptionDao();

    /**
     * Database migration from version 1 to version 2:
     * Multi-source detection columns & merchant_learning table.
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE transactions ADD COLUMN detectionSource TEXT DEFAULT 'SMS'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN sourcePackage TEXT");
            database.execSQL("ALTER TABLE transactions ADD COLUMN sourceReference TEXT");
            database.execSQL("CREATE TABLE IF NOT EXISTS `merchant_learning` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `senderOrPackage` TEXT, `rawTitle` TEXT, `normalizedMerchant` TEXT, `assignedCategory` TEXT, `userConfirmed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        }
    };

    /**
     * Database migration from version 2 to version 3:
     * Context-Aware Intelligence Engine columns & counterparty_profiles table.
     */
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE transactions ADD COLUMN counterpartyName TEXT");
            database.execSQL("ALTER TABLE transactions ADD COLUMN counterpartyType TEXT DEFAULT 'UNKNOWN'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN transactionIntent TEXT DEFAULT 'OTHER'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN categoryConfidence INTEGER NOT NULL DEFAULT 50");
            database.execSQL("ALTER TABLE transactions ADD COLUMN intentConfidence INTEGER NOT NULL DEFAULT 50");
            database.execSQL("ALTER TABLE transactions ADD COLUMN counterpartyConfidence INTEGER NOT NULL DEFAULT 50");
            database.execSQL("ALTER TABLE transactions ADD COLUMN classificationSource TEXT DEFAULT 'DEFAULT'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN userConfirmed INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE transactions ADD COLUMN needsReview INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE transactions ADD COLUMN isReimbursement INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE transactions ADD COLUMN relatedTransactionId INTEGER");
            database.execSQL("ALTER TABLE transactions ADD COLUMN notes TEXT");
            database.execSQL("CREATE TABLE IF NOT EXISTS `counterparty_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `canonicalName` TEXT, `primaryCategory` TEXT, `profileType` TEXT, `transactionCount` INTEGER NOT NULL, `totalSpent` REAL NOT NULL, `totalReceived` REAL NOT NULL, `confidenceScore` INTEGER NOT NULL, `lastSeenAt` INTEGER NOT NULL, `autoCategorize` INTEGER NOT NULL)");
        }
    };

    /**
     * Database migration from version 3 to version 4:
     * Adds debt_tracker, savings_plans, plan_contributions, chat_conversations, chat_messages.
     */
    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `debt_tracker` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `personName` TEXT, `amount` REAL NOT NULL, `type` TEXT, `date` TEXT, `dueDate` TEXT, `reason` TEXT, `notes` TEXT, `status` TEXT, `reminderCount` INTEGER NOT NULL, `lastRemindedAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `savings_plans` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT, `iconEmoji` TEXT, `targetAmount` REAL NOT NULL, `currentAmount` REAL NOT NULL, `monthlyContribution` REAL NOT NULL, `targetDate` TEXT, `status` TEXT, `createdAt` INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `plan_contributions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `planId` INTEGER NOT NULL, `amount` REAL NOT NULL, `date` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `chat_conversations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT, `startedAt` INTEGER NOT NULL, `lastMessageAt` INTEGER NOT NULL, `messageCount` INTEGER NOT NULL, `summary` TEXT)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `chat_messages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `conversationId` INTEGER NOT NULL, `sender` TEXT, `text` TEXT, `detectedIntent` TEXT, `humorStyle` TEXT, `timestamp` INTEGER NOT NULL, `isSensitive` INTEGER NOT NULL)");
        }
    };

    /**
     * Database migration from version 4 to version 5:
     * Classification & Evidence Hardening fields on transactions.
     */
    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE transactions ADD COLUMN eventType TEXT DEFAULT 'EXPENSE'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN paymentStatus TEXT DEFAULT 'COMPLETED'");
            database.execSQL("ALTER TABLE transactions ADD COLUMN financialEvidenceScore INTEGER NOT NULL DEFAULT 80");
        }
    };

    /**
     * Database migration from version 5 to version 6:
     * Adds originalAmount, paidAmount, and linkedTransactionId columns to debt_tracker.
     */
    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE debt_tracker ADD COLUMN originalAmount REAL NOT NULL DEFAULT 0.0");
            database.execSQL("ALTER TABLE debt_tracker ADD COLUMN paidAmount REAL NOT NULL DEFAULT 0.0");
            database.execSQL("ALTER TABLE debt_tracker ADD COLUMN linkedTransactionId INTEGER");
        }
    };

    /**
     * Database migration from version 6 to version 7:
     * Adds savings plan commitment columns, transaction linking, and plan contribution transactionId.
     */
    public static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN planType TEXT DEFAULT 'GENERAL_SAVINGS'");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN provider TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN accountReference TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN frequency TEXT DEFAULT 'MONTHLY'");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN nextContributionDate TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN startDate TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN maturityDate TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN autoDebitEnabled INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN notes TEXT");
            database.execSQL("ALTER TABLE savings_plans ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE plan_contributions ADD COLUMN transactionId INTEGER");
            database.execSQL("ALTER TABLE transactions ADD COLUMN savingsPlanId INTEGER");
        }
    };

    /**
     * Database migration from version 7 to version 8:
     * Adds accounts, scheduled_payments, subscriptions tables and account linking columns to transactions.
     */
    public static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `type` TEXT, `currentBalance` REAL NOT NULL DEFAULT 0.0, `openingBalance` REAL NOT NULL DEFAULT 0.0, `creditLimit` REAL NOT NULL DEFAULT 0.0, `statementDate` TEXT, `dueDate` TEXT, `minimumDue` REAL NOT NULL DEFAULT 0.0, `iconEmoji` TEXT, `colorHex` TEXT, `accountNumber` TEXT, `isActive` INTEGER NOT NULL DEFAULT 1, `createdAt` INTEGER NOT NULL DEFAULT 0, `updatedAt` INTEGER NOT NULL DEFAULT 0)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `scheduled_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `amount` REAL NOT NULL DEFAULT 0.0, `category` TEXT, `accountId` INTEGER, `frequency` TEXT, `startDate` TEXT, `nextDueDate` TEXT, `endDate` TEXT, `reminderDaysBefore` INTEGER NOT NULL DEFAULT 1, `notes` TEXT, `isActive` INTEGER NOT NULL DEFAULT 1, `lastPaidDate` TEXT, `createdAt` INTEGER NOT NULL DEFAULT 0, `updatedAt` INTEGER NOT NULL DEFAULT 0)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `subscriptions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT, `amount` REAL NOT NULL DEFAULT 0.0, `billingCycle` TEXT, `nextBillingDate` TEXT, `category` TEXT, `paymentAccount` TEXT, `iconEmoji` TEXT, `isActive` INTEGER NOT NULL DEFAULT 1, `notes` TEXT, `createdAt` INTEGER NOT NULL DEFAULT 0, `updatedAt` INTEGER NOT NULL DEFAULT 0)");
            database.execSQL("ALTER TABLE transactions ADD COLUMN accountId INTEGER");
            database.execSQL("ALTER TABLE transactions ADD COLUMN toAccountId INTEGER");
        }
    };

    public static synchronized LocalTransactionDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            LocalTransactionDatabase.class,
                            DB_NAME)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}
