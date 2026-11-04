package com.finpilot.app.intelligence;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.notification.NotificationDiagnosticStore;
import com.finpilot.app.notification.NotificationHelper;
import com.finpilot.app.sms.SyncReceiver;

import java.util.List;

/**
 * Unified ingestion and processing pipeline for all financial transaction signals
 * (Bank SMS, UPI Notifications, Manual).
 */
public class TransactionIngestionEngine {

    public static final String DEBUG_TAG = "FinPilot_UPI_DEBUG";
    private static final String TAG = "FinPilot_Ingestion";

    /**
     * Ingests a new TransactionCandidate on a background thread.
     * Performs intelligent deduplication, reconciliation, enrichment, and Room persistence.
     */
    public static synchronized long ingest(Context context, TransactionCandidate candidate) {
        if (context == null || candidate == null) {
            logForensic("Ingest called with null context or candidate");
            return -1;
        }

        logForensic("==> Ingesting Candidate: " + candidate.getEventType() + " " + candidate.getType() + " ₹" + candidate.getAmount() + " (" + candidate.getNormalizedMerchant() + ") from [" + candidate.getSource() + "]");

        // Guard: Only actionable completed financial events enter the TransactionEntity ledger
        if ("FAILED".equalsIgnoreCase(candidate.getPaymentStatus()) ||
                "DECLINED".equalsIgnoreCase(candidate.getPaymentStatus()) ||
                "PENDING".equalsIgnoreCase(candidate.getPaymentStatus()) ||
                "REQUESTED".equalsIgnoreCase(candidate.getPaymentStatus()) ||
                "AUTOPAY_MANDATE".equalsIgnoreCase(candidate.getEventType()) ||
                "PROMOTION".equalsIgnoreCase(candidate.getEventType()) ||
                "PAYMENT_REQUEST".equalsIgnoreCase(candidate.getEventType()) ||
                "OTP".equalsIgnoreCase(candidate.getEventType())) {
            logForensic("⛔ IGNORED in Ingestion: Non-ledger event (" + candidate.getEventType() + ", status=" + candidate.getPaymentStatus() + ")");
            NotificationDiagnosticStore.recordNotification(
                    context, null, candidate.getType(), candidate.getAmount(),
                    candidate.getNormalizedMerchant(), candidate.getCategory(), candidate.getReference(),
                    candidate.getConfidence(), "REJECTED", -1,
                    "Non-ledger event: " + candidate.getEventType() + " (" + candidate.getPaymentStatus() + ")",
                    candidate.getEventType(), candidate.getDirection() != null ? candidate.getDirection().name() : null,
                    candidate.getPaymentStatus(), candidate.getFinancialEvidenceScore());
            return -1;
        }

        LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(context);

        // Look for recent candidates in the last 48 hours for reconciliation & refund linking
        long window48h = System.currentTimeMillis() - (48 * 60 * 60 * 1000);
        List<TransactionEntity> recentCandidates = db.transactionDao().getRecentTransactions(window48h);
        logForensic("Found " + recentCandidates.size() + " existing recent transactions to evaluate for reconciliation.");

        boolean isRefundEvent = "REFUND".equalsIgnoreCase(candidate.getEventType()) || "REVERSAL".equalsIgnoreCase(candidate.getEventType());

        if (isRefundEvent) {
            // REFUND RELATIONSHIP LINKING: Find original expense without merging/deleting
            for (TransactionEntity recent : recentCandidates) {
                if ("expense".equalsIgnoreCase(recent.type) && Math.abs(recent.amount - candidate.getAmount()) <= 0.01) {
                    String cMerchant = candidate.getNormalizedMerchant() != null ? candidate.getNormalizedMerchant().toLowerCase() : "";
                    String rTitle = recent.title != null ? recent.title.toLowerCase() : "";
                    if (cMerchant.equals(rTitle) || cMerchant.contains(rTitle) || rTitle.contains(cMerchant) ||
                            (TransactionReconciliationEngine.isGenericOrBoilerplate(cMerchant) || TransactionReconciliationEngine.isGenericOrBoilerplate(rTitle))) {
                        candidate.setRelatedTransactionId(recent.id);
                        logForensic("🔗 Linked Refund of ₹" + candidate.getAmount() + " to original expense id=" + recent.id + " (" + recent.title + ")");
                        break;
                    }
                }
            }
        } else {
            // Standard duplicate check
            TransactionReconciliationEngine.ReconciliationResult reconciliation =
                    TransactionReconciliationEngine.reconcile(candidate, recentCandidates);

            if (reconciliation.isMatch() && reconciliation.getMatchedEntity() != null) {
                // MERGE & ENRICH existing transaction
                TransactionEntity existing = reconciliation.getMatchedEntity();
                logForensic("🎯 RECONCILIATION MATCH: Score=" + reconciliation.getMatchScore() + " (" + reconciliation.getMatchReason() + ") -> Merging with existing id=" + existing.id);

                TransactionReconciliationEngine.enrichAndMerge(existing, candidate);
                db.transactionDao().update(existing);

                logForensic("✅ Updated existing transaction id=" + existing.id + " (detectionSource=" + existing.detectionSource + ", title=" + existing.title + ")");

                NotificationDiagnosticStore.recordNotification(
                        context, null, candidate.getType(), candidate.getAmount(),
                        candidate.getNormalizedMerchant(), candidate.getCategory(), candidate.getReference(),
                        candidate.getConfidence(), "RECONCILED & MERGED", existing.id, null,
                        existing.eventType, candidate.getDirection() != null ? candidate.getDirection().name() : null,
                        existing.paymentStatus, existing.financialEvidenceScore);

                NotificationHelper.showTransactionMergedNotification(
                        context, existing.id, existing.amount, existing.appDisplayName);

                return existing.id;
            }

            // Direct fingerprint / reference collision check (only for non-refunds)
            String refToCheck = (candidate.getReference() != null && !candidate.getReference().isEmpty())
                    ? candidate.getReference()
                    : candidate.getFingerprint();

            if (refToCheck != null && !refToCheck.isEmpty() && !refToCheck.contains("_")) {
                TransactionEntity exactRefMatch = db.transactionDao().findBySourceReference(refToCheck);
                if (exactRefMatch != null) {
                    logForensic("Direct reference collision in database for ref=" + refToCheck + " -> Merging into id=" + exactRefMatch.id);
                    TransactionReconciliationEngine.enrichAndMerge(exactRefMatch, candidate);
                    db.transactionDao().update(exactRefMatch);

                    NotificationDiagnosticStore.recordNotification(
                            context, null, candidate.getType(), candidate.getAmount(),
                            candidate.getNormalizedMerchant(), candidate.getCategory(), candidate.getReference(),
                            candidate.getConfidence(), "RECONCILED (Ref Match)", exactRefMatch.id, null,
                            exactRefMatch.eventType, candidate.getDirection() != null ? candidate.getDirection().name() : null,
                            exactRefMatch.paymentStatus, exactRefMatch.financialEvidenceScore);

                    NotificationHelper.showTransactionMergedNotification(
                            context, exactRefMatch.id, exactRefMatch.amount, exactRefMatch.appDisplayName);

                    return exactRefMatch.id;
                }
            }
        }

        String refToCheck = (candidate.getReference() != null && !candidate.getReference().isEmpty())
                ? candidate.getReference()
                : candidate.getFingerprint();

        // Resolve Counterparty & Contextual Semantics
        CounterpartyIntelligenceEngine.CounterpartyResult cpResult =
                CounterpartyIntelligenceEngine.classifyCounterparty(candidate.getNormalizedMerchant(), context);

        ContextualCategoryEngine.CategoryResult catResult =
                ContextualCategoryEngine.resolveSemantics(cpResult, candidate.getType(), candidate.getNotes(), candidate.getReference());

        // Create new Room transaction entity
        TransactionEntity entity = new TransactionEntity();
        entity.type                   = candidate.getType();
        entity.eventType              = candidate.getEventType() != null ? candidate.getEventType() : (isRefundEvent ? "REFUND" : ("income".equalsIgnoreCase(candidate.getType()) ? "INCOME" : "EXPENSE"));
        entity.paymentStatus          = candidate.getPaymentStatus() != null ? candidate.getPaymentStatus() : "COMPLETED";
        entity.financialEvidenceScore = candidate.getFinancialEvidenceScore();
        entity.title                  = candidate.getNormalizedMerchant() != null ? candidate.getNormalizedMerchant() : "Bank Transaction";
        entity.amount                 = candidate.getAmount();
        entity.category               = isRefundEvent ? "Refund" : ((candidate.getCategory() != null && !"Other".equalsIgnoreCase(candidate.getCategory()))
                                            ? candidate.getCategory() : catResult.category);
        entity.date                   = candidate.getDate();
        entity.source                 = candidate.getSource().toLowerCase();
        entity.sourceReference        = refToCheck != null ? refToCheck : candidate.getFingerprint();
        entity.confidence             = candidate.getConfidence();
        entity.status                 = "PENDING";
        entity.detectionSource        = candidate.getSource();
        entity.sourcePackage          = candidate.getSourcePackage();
        entity.appDisplayName         = candidate.getAppDisplayName();
        entity.createdAt              = candidate.getTimestamp() > 0 ? candidate.getTimestamp() : System.currentTimeMillis();

        // Populate Semantic Dimensions
        entity.counterpartyName       = cpResult.name;
        entity.counterpartyType       = isRefundEvent ? "MERCHANT" : cpResult.type;
        entity.transactionIntent      = isRefundEvent ? entity.eventType : ((candidate.getTransactionIntent() != null && !"OTHER".equalsIgnoreCase(candidate.getTransactionIntent()))
                                            ? candidate.getTransactionIntent() : catResult.transactionIntent);
        entity.subcategory            = isRefundEvent ? "Refund" : catResult.subcategory;
        entity.categoryConfidence     = catResult.categoryConfidence;
        entity.intentConfidence       = catResult.intentConfidence;
        entity.counterpartyConfidence = cpResult.confidence;
        entity.classificationSource   = catResult.classificationSource;
        entity.needsReview           = !isRefundEvent && (candidate.isNeedsReview() || catResult.needsReview);
        entity.isReimbursement       = candidate.isReimbursement() || catResult.isReimbursement;
        entity.relatedTransactionId   = candidate.getRelatedTransactionId();
        entity.notes                  = candidate.getNotes();

        long localId = db.transactionDao().insert(entity);
        entity.id = localId;
        logForensic("💾 INSERTED new transaction in Room (id=" + localId + ", eventType=" + entity.eventType + ", title=" + entity.title + ", counterparty=" + entity.counterpartyName + " [" + entity.counterpartyType + "], intent=" + entity.transactionIntent + ", category=" + entity.category + ", needsReview=" + entity.needsReview + ")");

        // Evaluate automated "They Owe Me" debt settlement
        DebtSettlementEngine.SettlementResult settlement = DebtSettlementEngine.evaluateAndSettleIncoming(context, db, entity);
        if (settlement != null && (settlement.isSettled || settlement.isPartial)) {
            logForensic("🤝 DEBT SETTLEMENT TRIGGERED: " + settlement.notificationMessage);
        }

        // Evaluate automated Savings / RD / SIP plan matching
        SavingsPlanEngine.MatchingResult planMatch = SavingsPlanEngine.evaluateAndMatchPlan(context, db, entity);
        if (planMatch != null && planMatch.isMatched) {
            logForensic("🏦 SAVINGS PLAN MATCHED: " + planMatch.notificationMessage);
        }

        // Clean up any existing duplicate pairs in database
        TransactionReconciliationEngine.cleanupDuplicates(db);

        NotificationDiagnosticStore.recordNotification(
                context, null, entity.type, entity.amount, entity.title, entity.category,
                candidate.getReference(), candidate.getConfidence(), "INSERTED", localId, null,
                entity.eventType, candidate.getDirection() != null ? candidate.getDirection().name() : null,
                entity.paymentStatus, entity.financialEvidenceScore);

        AuthManager authManager = AuthManager.getInstance(context);

        boolean isHandledBySpecialSystem = (settlement != null && (settlement.isSettled || settlement.isPartial)) ||
                (planMatch != null && planMatch.isMatched);

        if (!isHandledBySpecialSystem) {
            if (authManager.isLoggedIn() && authManager.isAutoAddMode() && entity.confidence >= 80) {
                logForensic("Auto-add mode active: scheduling cloud sync for id=" + localId);
                syncToBackend(context, localId);
            } else {
                logForensic("Posting transaction detected notification for id=" + localId);
                NotificationHelper.showTransactionDetectedNotification(
                        context, localId, entity.amount, entity.type, entity.title);
            }
        }

        return localId;
    }

    private static void syncToBackend(Context context, long localId) {
        try {
            Intent syncIntent = new Intent(context, SyncReceiver.class);
            syncIntent.putExtra("local_id", localId);
            context.sendBroadcast(syncIntent);
        } catch (Throwable t) {
            logForensic("Error sending sync intent: " + t.getMessage());
        }
    }

    private static void logForensic(String msg) {
        try { Log.d(DEBUG_TAG, msg); } catch (Throwable ignored) {}
        try { Log.d(TAG, msg); } catch (Throwable ignored) {}
    }
}
