package com.finpilot.app.intelligence;

import android.util.Log;

import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;

import java.util.List;
import java.util.Locale;

/**
 * Intelligent reconciliation engine that merges duplicate signals across Bank SMS
 * and UPI notifications into a single canonical transaction.
 *
 * Preserves high-quality person/merchant identity from UPI notifications
 * over generic bank SMS credit boilerplate.
 */
public class TransactionReconciliationEngine {

    private static final String TAG = "FinPilot_Reconcile";

    public static class ReconciliationResult {
        private final boolean isMatch;
        private final TransactionEntity matchedEntity;
        private final int matchScore;
        private final String matchReason;

        public ReconciliationResult(boolean isMatch, TransactionEntity matchedEntity, int matchScore, String matchReason) {
            this.isMatch = isMatch;
            this.matchedEntity = matchedEntity;
            this.matchScore = matchScore;
            this.matchReason = matchReason;
        }

        public boolean isMatch() { return isMatch; }
        public TransactionEntity getMatchedEntity() { return matchedEntity; }
        public int getMatchScore() { return matchScore; }
        public String getMatchReason() { return matchReason; }
    }

    /**
     * Attempts to find a matching existing transaction in Room for the incoming candidate.
     */
    public static ReconciliationResult reconcile(
            TransactionCandidate candidate,
            List<TransactionEntity> recentTransactions) {

        if (candidate == null || recentTransactions == null || recentTransactions.isEmpty()) {
            return new ReconciliationResult(false, null, 0, "No candidate or history");
        }

        TransactionEntity bestMatch = null;
        int bestScore = 0;
        String bestReason = "No match";

        for (TransactionEntity existing : recentTransactions) {
            int score = calculateMatchScore(candidate, existing);
            if (score > bestScore && score >= 75) {
                bestScore = score;
                bestMatch = existing;
                bestReason = describeMatchReason(candidate, existing, score);
            }
        }

        if (bestMatch != null) {
            return new ReconciliationResult(true, bestMatch, bestScore, bestReason);
        }

        return new ReconciliationResult(false, null, bestScore, "Score " + bestScore + " below threshold 75");
    }

    /**
     * Calculate multi-signal weighted match score between candidate and existing transaction.
     */
    public static int calculateMatchScore(TransactionCandidate candidate, TransactionEntity existing) {
        if (candidate == null || existing == null) return 0;

        // ── Rule 0: Hard Non-Merge Rules (Strict Financial Ledger Integrity) ──
        String cEventType = candidate.getEventType() != null ? candidate.getEventType() : "";
        String eEventType = existing.eventType != null ? existing.eventType : (existing.transactionIntent != null ? existing.transactionIntent : "");

        boolean cIsRefund = "REFUND".equalsIgnoreCase(cEventType) || "REVERSAL".equalsIgnoreCase(cEventType);
        boolean eIsRefund = "REFUND".equalsIgnoreCase(eEventType) || "REVERSAL".equalsIgnoreCase(eEventType) || "REFUND".equalsIgnoreCase(existing.transactionIntent);

        // HARD RULE: EXPENSE vs REFUND / REFUND vs EXPENSE MUST NEVER MERGE
        if (cIsRefund != eIsRefund) {
            return 0;
        }

        // HARD RULE: Payment Status compatibility (FAILED or PENDING cannot merge with COMPLETED)
        if ("FAILED".equalsIgnoreCase(candidate.getPaymentStatus()) || "FAILED".equalsIgnoreCase(existing.paymentStatus) ||
                "DECLINED".equalsIgnoreCase(candidate.getPaymentStatus()) || "DECLINED".equalsIgnoreCase(existing.paymentStatus)) {
            return 0;
        }

        // ── Rule 1: Incompatible Direction / Type Check ───────────────────────
        if (candidate.getType() != null && existing.type != null &&
                !candidate.getType().equalsIgnoreCase(existing.type)) {
            return 0; // Income and Expense can never match
        }

        // ── Rule 2: Amount Match ──────────────────────────────────────────────
        double diffAmount = Math.abs(candidate.getAmount() - existing.amount);
        if (diffAmount > 0.01) {
            return 0; // Different amounts cannot be merged
        }

        // ── Rule 3: Reference Comparison ──────────────────────────────────────
        String cRef = candidate.getReference();
        String eRef = existing.sourceReference;
        if (cRef != null && !cRef.isEmpty() && eRef != null && !eRef.isEmpty()) {
            if (cRef.equalsIgnoreCase(eRef)) {
                return 100; // Perfect match via UTR / UPI Ref ID
            } else if (cRef.length() >= 8 && eRef.length() >= 8 && !cRef.contains("_") && !eRef.contains("_")) {
                // Different explicit strong bank references -> separate transactions
                return 0;
            }
        }

        // ── Rule 4: Timestamp Proximity ───────────────────────────────────────
        // Without an explicit reference match, transaction reconciliation REQUIRES close temporal proximity.
        long timeDiffMs = Math.abs(candidate.getTimestamp() - existing.createdAt);
        if (timeDiffMs > 300_000) {
            // More than 5 minutes apart with no reference match -> separate transactions
            return 0;
        }

        int score = 40; // Base amount match score

        // Type match bonus
        if (candidate.getType() != null && existing.type != null &&
                candidate.getType().equalsIgnoreCase(existing.type)) {
            score += 20;
        }

        // Proximity bonus
        if (timeDiffMs <= 30_000) {
            score += 25; // Within 30 seconds
        } else if (timeDiffMs <= 120_000) {
            score += 15; // Within 2 minutes
        } else if (timeDiffMs <= 300_000) {
            score += 8;  // Within 5 minutes
        }

        // ── Rule 5: Identity Evaluation & Quality Comparison ──────────────────
        String cTitle = candidate.getNormalizedMerchant() != null ? candidate.getNormalizedMerchant().trim() : "";
        String eTitle = existing.title != null ? existing.title.trim() : "";

        TransactionCandidate.IdentityQuality cQuality = evaluateIdentityQuality(cTitle, candidate.getSource());
        TransactionCandidate.IdentityQuality eQuality = evaluateIdentityQuality(eTitle, existing.detectionSource);

        boolean cIsGeneric = (cQuality == TransactionCandidate.IdentityQuality.LOW);
        boolean eIsGeneric = (eQuality == TransactionCandidate.IdentityQuality.LOW);

        if (cIsGeneric && eIsGeneric) {
            // Both are generic (e.g. "Bank Transaction" & "UPI Transaction")
            if (timeDiffMs <= 60_000) {
                score += 15;
            }
        } else if (!cIsGeneric && eIsGeneric) {
            // Candidate has specific person/merchant (e.g. "Trisha R Prabhu"), existing is generic bank boilerplate
            score += 25;
        } else if (cIsGeneric && !eIsGeneric) {
            // Existing has specific person/merchant (e.g. "Trisha R Prabhu"), candidate is generic bank credit SMS
            score += 25;
        } else {
            // Both have specific identities: Check if same or different
            String cLower = cTitle.toLowerCase(Locale.ENGLISH);
            String eLower = eTitle.toLowerCase(Locale.ENGLISH);

            if (cLower.equals(eLower)) {
                score += 25; // Exact same merchant/person
            } else if (cLower.contains(eLower) || eLower.contains(cLower)) {
                score += 15; // Partial / substring match
            } else {
                // EXPLICITLY DIFFERENT SPECIFIC IDENTITIES (e.g. Trisha vs Shalini, Swiggy vs Amazon)
                // MUST NOT merge even if amount and time are close!
                return 0;
            }
        }

        return score;
    }

    /**
     * Merges and enriches an existing transaction entity with new candidate information.
     * Always preserves the highest-quality person/merchant identity.
     */
    public static void enrichAndMerge(TransactionEntity existing, TransactionCandidate candidate) {
        if (existing == null || candidate == null) return;

        // 1. Detection Source update
        existing.detectionSource = TransactionCandidate.SOURCE_SMS_AND_UPI;
        existing.source          = "sms_and_upi";

        // Combine app display names cleanly
        String currentApp = existing.appDisplayName != null ? existing.appDisplayName : "Bank SMS";
        String candidateApp = candidate.getAppDisplayName() != null ? candidate.getAppDisplayName() : "UPI App";

        if (!currentApp.contains(candidateApp)) {
            if (currentApp.equals("Bank SMS")) {
                existing.appDisplayName = "Bank SMS + " + candidateApp;
            } else {
                existing.appDisplayName = currentApp + " + " + candidateApp;
            }
        }

        // 2. Identity Quality Preservation: NEVER overwrite specific identity with generic boilerplate
        String existingTitle = existing.title != null ? existing.title.trim() : "";
        String candidateTitle = candidate.getNormalizedMerchant() != null ? candidate.getNormalizedMerchant().trim() : "";

        TransactionCandidate.IdentityQuality eQuality = evaluateIdentityQuality(existingTitle, existing.detectionSource);
        TransactionCandidate.IdentityQuality cQuality = evaluateIdentityQuality(candidateTitle, candidate.getSource());

        if (cQuality.ordinal() < eQuality.ordinal()) {
            // Candidate has higher quality (e.g. HIGH vs LOW): adopt candidate's title and category
            existing.title = candidateTitle;
            if (candidate.getCategory() != null && !candidate.getCategory().isEmpty()) {
                existing.category = candidate.getCategory();
            }
        } else if (eQuality == TransactionCandidate.IdentityQuality.LOW && cQuality == TransactionCandidate.IdentityQuality.LOW) {
            // Both generic: clean title
            if (isGenericOrBoilerplate(existing.title)) {
                existing.title = "Bank Transaction";
            }
        } else if (eQuality == TransactionCandidate.IdentityQuality.HIGH && cQuality == TransactionCandidate.IdentityQuality.LOW) {
            // Existing is already high-quality (e.g. "Trisha R Prabhu"): PRESERVE IT!
            Log.d(TAG, "Preserving existing high-quality identity: " + existing.title);
        }

        // 3. Category Enrichment
        if (("Other".equalsIgnoreCase(existing.category) || existing.category == null) &&
                candidate.getCategory() != null && !"Other".equalsIgnoreCase(candidate.getCategory())) {
            existing.category = candidate.getCategory();
        }

        // 4. Reference Enrichment
        if ((existing.sourceReference == null || existing.sourceReference.contains("_") ||
                existing.sourceReference.startsWith("expense_") || existing.sourceReference.startsWith("income_")) &&
                candidate.getReference() != null && !candidate.getReference().isEmpty()) {
            existing.sourceReference = candidate.getReference();
        }

        // 5. Semantic Dimensions Enrichment
        if (candidate.getCounterpartyName() != null && !candidate.getCounterpartyName().isEmpty()) {
            if (existing.counterpartyName == null || existing.counterpartyName.isEmpty() || "Unknown".equalsIgnoreCase(existing.counterpartyName) || cQuality.ordinal() < eQuality.ordinal()) {
                existing.counterpartyName = candidate.getCounterpartyName();
                existing.counterpartyType = candidate.getCounterpartyType();
                existing.counterpartyConfidence = candidate.getCounterpartyConfidence();
            }
        }
        if (candidate.getTransactionIntent() != null && !"OTHER".equalsIgnoreCase(candidate.getTransactionIntent())) {
            existing.transactionIntent = candidate.getTransactionIntent();
            existing.intentConfidence = candidate.getIntentConfidence();
        }
        if (candidate.isReimbursement()) {
            existing.isReimbursement = true;
        }

        // 6. Classification & Evidence Enrichment (v5)
        if (candidate.getEventType() != null && !candidate.getEventType().isEmpty() &&
                ("EXPENSE".equalsIgnoreCase(existing.eventType) || existing.eventType == null)) {
            existing.eventType = candidate.getEventType();
        }
        if (candidate.getPaymentStatus() != null) {
            existing.paymentStatus = candidate.getPaymentStatus();
        }
        existing.financialEvidenceScore = Math.max(existing.financialEvidenceScore, candidate.getFinancialEvidenceScore());

        // 7. Confidence Boost (merging 2 independent signals increases certainty)
        int mergedConfidence = Math.min(100, Math.max(existing.confidence, candidate.getConfidence()) + 15);
        existing.confidence = mergedConfidence;
    }

    /**
     * Evaluates the identity quality of a person/merchant name.
     */
    public static TransactionCandidate.IdentityQuality evaluateIdentityQuality(String name, String source) {
        if (name == null || isGenericOrBoilerplate(name)) {
            return TransactionCandidate.IdentityQuality.LOW;
        }

        if (TransactionCandidate.SOURCE_UPI_NOTIFICATION.equals(source)) {
            return TransactionCandidate.IdentityQuality.HIGH;
        }

        if (MerchantAliasRegistry.findMatch(name) != null) {
            return TransactionCandidate.IdentityQuality.HIGH;
        }

        return TransactionCandidate.IdentityQuality.MEDIUM;
    }

    /**
     * Returns true if a title represents generic fallback text or bank boilerplate.
     */
    public static boolean isGenericOrBoilerplate(String title) {
        if (title == null || title.trim().isEmpty()) return true;
        String lower = title.toLowerCase(Locale.ENGLISH).trim();

        if (lower.equals("bank transaction") || lower.equals("upi transaction") ||
                lower.equals("card pos purchase") || lower.equals("neft transfer") ||
                lower.equals("imps transfer") || lower.equals("atm cash withdrawal") ||
                lower.equals("transaction") || lower.equals("other") || lower.equals("personal transfer")) {
            return true;
        }

        if (MerchantNormalizer.isBankBoilerplate(lower)) {
            return true;
        }

        return false;
    }

    /**
     * Scans existing recent database transactions and cleans up duplicate pairs
     * (e.g. generic bank credit SMS + specific Trisha R Prabhu GPay notification).
     */
    public static int cleanupDuplicates(LocalTransactionDatabase db) {
        if (db == null) return 0;
        try {
            long window24h = System.currentTimeMillis() - (24 * 60 * 60 * 1000);
            List<TransactionEntity> recents = db.transactionDao().getRecentTransactions(window24h);
            if (recents == null || recents.size() < 2) return 0;

            int cleaned = 0;

            for (int i = 0; i < recents.size(); i++) {
                TransactionEntity t1 = recents.get(i);
                if (t1 == null) continue;

                for (int j = i + 1; j < recents.size(); j++) {
                    TransactionEntity t2 = recents.get(j);
                    if (t2 == null) continue;

                    // Refund protection: never merge a refund with a non-refund
                    boolean t1IsRefund = "REFUND".equalsIgnoreCase(t1.eventType) || "REVERSAL".equalsIgnoreCase(t1.eventType);
                    boolean t2IsRefund = "REFUND".equalsIgnoreCase(t2.eventType) || "REVERSAL".equalsIgnoreCase(t2.eventType);
                    if (t1IsRefund != t2IsRefund) continue;

                    // Match criteria: Same type + Same amount + Close timestamp (<= 5m)
                    if (t1.type != null && t1.type.equalsIgnoreCase(t2.type) &&
                            Math.abs(t1.amount - t2.amount) <= 0.01 &&
                            Math.abs(t1.createdAt - t2.createdAt) <= 300_000) {

                        boolean t1IsGeneric = isGenericOrBoilerplate(t1.title);
                        boolean t2IsGeneric = isGenericOrBoilerplate(t2.title);

                        if (!t1IsGeneric && t2IsGeneric) {
                            // t1 has specific name (e.g. "Trisha R Prabhu"), t2 is generic boilerplate -> merge into t1 and delete t2
                            t1.detectionSource = TransactionCandidate.SOURCE_SMS_AND_UPI;
                            t1.source = "sms_and_upi";
                            if (t2.sourceReference != null && !t2.sourceReference.contains("_") && (t1.sourceReference == null || t1.sourceReference.contains("_"))) {
                                t1.sourceReference = t2.sourceReference;
                            }
                            db.transactionDao().update(t1);
                            db.transactionDao().delete(t2);
                            recents.set(j, null); // mark deleted
                            cleaned++;
                            Log.d(TAG, "Cleaned duplicate: merged generic id=" + t2.id + " into specific id=" + t1.id + " (" + t1.title + ")");
                        } else if (t1IsGeneric && !t2IsGeneric) {
                            // t2 has specific name -> merge into t2 and delete t1
                            t2.detectionSource = TransactionCandidate.SOURCE_SMS_AND_UPI;
                            t2.source = "sms_and_upi";
                            if (t1.sourceReference != null && !t1.sourceReference.contains("_") && (t2.sourceReference == null || t2.sourceReference.contains("_"))) {
                                t2.sourceReference = t1.sourceReference;
                            }
                            db.transactionDao().update(t2);
                            db.transactionDao().delete(t1);
                            recents.set(i, null); // mark deleted
                            cleaned++;
                            Log.d(TAG, "Cleaned duplicate: merged generic id=" + t1.id + " into specific id=" + t2.id + " (" + t2.title + ")");
                            break;
                        }
                    }
                }
            }
            return cleaned;
        } catch (Exception e) {
            Log.e(TAG, "Error during cleanupDuplicates", e);
            return 0;
        }
    }

    private static String describeMatchReason(TransactionCandidate candidate, TransactionEntity existing, int score) {
        String cRef = candidate.getReference();
        String eRef = existing.sourceReference;
        if (cRef != null && eRef != null && cRef.equalsIgnoreCase(eRef)) {
            return "EXACT REFERENCE MATCH (" + cRef + ")";
        }
        return "SAME AMOUNT + SAME DIRECTION + CLOSE TIMESTAMP + RECONCILED IDENTITY (score=" + score + ")";
    }
}
