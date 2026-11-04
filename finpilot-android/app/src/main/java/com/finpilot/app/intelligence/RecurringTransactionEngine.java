package com.finpilot.app.intelligence;

import com.finpilot.app.database.TransactionEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * RecurringTransactionEngine: Detects repeated monthly subscriptions, EMIs, and utility payments.
 */
public class RecurringTransactionEngine {

    private static final Set<String> KNOWN_SUBSCRIPTIONS = new HashSet<>(Arrays.asList(
            "netflix", "spotify", "hotstar", "amazon prime", "youtube", "apple music",
            "icloud", "google one", "airtel", "jio", "vi", "tataplay", "broadband",
            "electricity", "bescom", "rent", "emi", "insurance", "lic"
    ));

    public static class RecurringItem {
        public final String merchantName;
        public final double averageAmount;
        public final int occurrenceCount;
        public final String category;
        public final boolean isSubscription;

        public RecurringItem(String merchantName, double averageAmount, int occurrenceCount, String category, boolean isSubscription) {
            this.merchantName = merchantName;
            this.averageAmount = averageAmount;
            this.occurrenceCount = occurrenceCount;
            this.category = category;
            this.isSubscription = isSubscription;
        }
    }

    public static List<RecurringItem> detectRecurring(List<TransactionEntity> transactions) {
        List<RecurringItem> results = new ArrayList<>();
        if (transactions == null || transactions.isEmpty()) return results;

        Map<String, List<TransactionEntity>> grouped = new HashMap<>();

        for (TransactionEntity t : transactions) {
            if (!"expense".equalsIgnoreCase(t.type)) continue;
            String key = normalizeMerchantKey(t.counterpartyName != null ? t.counterpartyName : t.title);
            if (key.isEmpty()) continue;

            if (!grouped.containsKey(key)) {
                grouped.put(key, new ArrayList<>());
            }
            grouped.get(key).add(t);
        }

        for (Map.Entry<String, List<TransactionEntity>> entry : grouped.entrySet()) {
            List<TransactionEntity> list = entry.getValue();
            String merchant = entry.getKey();

            boolean isKnown = isKnownSubscriptionMerchant(merchant);

            if (list.size() >= 2 || (isKnown && !list.isEmpty())) {
                double total = 0;
                for (TransactionEntity t : list) {
                    total += t.amount;
                }
                double avg = total / list.size();
                String category = list.get(0).category != null ? list.get(0).category : "Bills & Utilities";
                results.add(new RecurringItem(capitalize(merchant), avg, list.size(), category, isKnown));
            }
        }

        return results;
    }

    private static boolean isKnownSubscriptionMerchant(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String sub : KNOWN_SUBSCRIPTIONS) {
            if (lower.contains(sub)) return true;
        }
        return false;
    }

    private static String normalizeMerchantKey(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    private static String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }
}
