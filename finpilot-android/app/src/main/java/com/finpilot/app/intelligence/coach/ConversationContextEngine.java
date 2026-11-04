package com.finpilot.app.intelligence.coach;

import android.text.TextUtils;

import com.finpilot.app.database.ChatMessageEntity;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ConversationContextEngine: Maintains continuous multi-turn conversational memory,
 * tracks active purchase items, hypothetical savings rates, down payments, referenced counterparties,
 * and resolves anaphora/follow-up questions ("what if I save ₹15,000", "what if I put ₹10,000 down payment", "how long will it take").
 */
public class ConversationContextEngine {

    public static class ConversationState {
        public String conversationId;
        public String activeTargetItem = "";
        public double activeTargetPrice = 0.0;
        public double hypotheticalMonthlySavings = 0.0;
        public double hypotheticalDownPayment = 0.0;
        public String activeCategory = "";
        public String activeCounterparty = "";
        public String lastBotIntent = "";
        public long lastUpdated = 0;

        public boolean hasActiveTarget() {
            return activeTargetPrice > 0 || !activeTargetItem.isEmpty();
        }

        public void resetTarget() {
            activeTargetItem = "";
            activeTargetPrice = 0.0;
            hypotheticalMonthlySavings = 0.0;
            hypotheticalDownPayment = 0.0;
        }
    }

    private static final Map<String, ConversationState> stateCache = new ConcurrentHashMap<>();

    public static ConversationState getOrCreateState(String conversationId) {
        if (conversationId == null) conversationId = "default_session";
        ConversationState state = stateCache.get(conversationId);
        if (state == null) {
            state = new ConversationState();
            state.conversationId = conversationId;
            state.lastUpdated = System.currentTimeMillis();
            stateCache.put(conversationId, state);
        }
        return state;
    }

    /**
     * Initializes or hydrates conversation state from historical Room messages.
     */
    public static ConversationState hydrateFromHistory(String conversationId, List<ChatMessageEntity> history) {
        ConversationState state = getOrCreateState(conversationId);
        if (history != null && !history.isEmpty()) {
            for (ChatMessageEntity msg : history) {
                if ("USER".equalsIgnoreCase(msg.sender)) {
                    updateStateFromUserMessage(state, msg.content);
                }
            }
        }
        return state;
    }

    /**
     * Analyzes incoming user prompt in context of prior turns, updates state,
     * and returns an enriched ContextualQuery describing the fully resolved intent.
     */
    public static ContextualQuery resolveQuery(String conversationId, String rawUserQuery, FinancialContextData ctx) {
        ConversationState state = getOrCreateState(conversationId);
        String query = rawUserQuery != null ? rawUserQuery.trim() : "";
        String lower = query.toLowerCase(Locale.ROOT);

        // 1. Check if user is introducing a brand new benchmark item or price
        String detectedItem = CoachIntentDetector.extractItem(query, lower);
        double detectedAmount = CoachIntentDetector.extractAmount(query, lower);

        if (!detectedItem.isEmpty() || (detectedAmount > 0 && isNewPurchaseIntent(lower))) {
            state.activeTargetItem = !detectedItem.isEmpty() ? detectedItem : "target purchase";
            state.activeTargetPrice = detectedAmount > 0 ? detectedAmount : getDefaultItemPrice(detectedItem);
            state.hypotheticalMonthlySavings = 0.0;
            state.hypotheticalDownPayment = 0.0;
            state.lastUpdated = System.currentTimeMillis();
        }

        // 2. Check for hypothetical savings rate ("what if I save ₹15,000", "save 10k monthly")
        if (lower.contains("what if i save") || lower.contains("what if i put aside") ||
                lower.contains("saving 15000") || (lower.contains("save") && lower.contains("every month")) ||
                (lower.contains("save") && lower.contains("per month"))) {
            double savingsRate = CoachIntentDetector.extractAmount(query, lower);
            if (savingsRate > 0) {
                state.hypotheticalMonthlySavings = savingsRate;
            }
        }

        // 3. Check for down payment / upfront payment ("what if I put ₹10,000 as down payment", "down payment of 20000")
        if (lower.contains("down payment") || lower.contains("downpayment") || lower.contains("upfront") || lower.contains("pay half")) {
            double down = CoachIntentDetector.extractAmount(query, lower);
            if (down > 0) {
                state.hypotheticalDownPayment = down;
            } else if (lower.contains("half") && state.activeTargetPrice > 0) {
                state.hypotheticalDownPayment = state.activeTargetPrice / 2.0;
            }
        }

        // 4. Resolve follow-up anaphora references
        boolean isFollowUp = isFollowUpPhrase(lower);
        String enrichedPrompt = query;

        if (state.hasActiveTarget() && (isFollowUp || state.hypotheticalMonthlySavings > 0 || state.hypotheticalDownPayment > 0)) {
            enrichedPrompt = buildEnrichedFollowUpPrompt(state, query, lower);
        }

        state.lastUpdated = System.currentTimeMillis();

        return new ContextualQuery(
                rawUserQuery,
                enrichedPrompt,
                state.activeTargetItem,
                state.activeTargetPrice,
                state.hypotheticalMonthlySavings,
                state.hypotheticalDownPayment,
                isFollowUp
        );
    }

    private static void updateStateFromUserMessage(ConversationState state, String content) {
        if (content == null || content.trim().isEmpty()) return;
        String lower = content.toLowerCase(Locale.ROOT);
        String item = CoachIntentDetector.extractItem(content, lower);
        double amt = CoachIntentDetector.extractAmount(content, lower);

        if (!item.isEmpty() || (amt > 0 && isNewPurchaseIntent(lower))) {
            state.activeTargetItem = !item.isEmpty() ? item : "purchase";
            state.activeTargetPrice = amt > 0 ? amt : getDefaultItemPrice(item);
        }
        if (lower.contains("what if i save") || lower.contains("save") && lower.contains("month")) {
            double s = CoachIntentDetector.extractAmount(content, lower);
            if (s > 0) state.hypotheticalMonthlySavings = s;
        }
        if (lower.contains("down payment") || lower.contains("downpayment")) {
            double d = CoachIntentDetector.extractAmount(content, lower);
            if (d > 0) state.hypotheticalDownPayment = d;
        }
    }

    private static boolean isNewPurchaseIntent(String lower) {
        return lower.contains("buy") || lower.contains("afford") || lower.contains("purchase") ||
                lower.contains("get a") || lower.contains("kharid") || lower.contains("gt650") ||
                lower.contains("iphone") || lower.contains("macbook") || lower.contains("ps5");
    }

    public static boolean isFollowUpPhrase(String lower) {
        return lower.startsWith("what if") || lower.contains("what about") || lower.contains("how long") ||
                lower.contains("how much time") || lower.contains("when can i") || lower.contains("can i do it") ||
                lower.contains("how much then") || lower.contains("is it possible") || lower.contains("is it realistic") ||
                lower.contains("down payment") || lower.contains("downpayment") || lower.contains("pay half") ||
                lower.contains("save more") || lower.contains("save 15000") || lower.contains("save ₹");
    }

    private static String buildEnrichedFollowUpPrompt(ConversationState state, String rawQuery, String lower) {
        StringBuilder sb = new StringBuilder();
        sb.append(rawQuery).append(" [Context: Target=").append(state.activeTargetItem)
                .append(", Price=").append(state.activeTargetPrice);

        if (state.hypotheticalMonthlySavings > 0) {
            sb.append(", MonthlySavings=").append(state.hypotheticalMonthlySavings);
        }
        if (state.hypotheticalDownPayment > 0) {
            sb.append(", DownPayment=").append(state.hypotheticalDownPayment);
        }
        sb.append("]");
        return sb.toString();
    }

    private static double getDefaultItemPrice(String item) {
        String lower = item.toLowerCase(Locale.ROOT);
        if (lower.contains("gt650") || lower.contains("bike")) return 390000.0;
        if (lower.contains("iphone")) return 79999.0;
        if (lower.contains("macbook")) return 99900.0;
        if (lower.contains("ps5")) return 54990.0;
        return 0.0;
    }

    public static class ContextualQuery {
        public final String originalQuery;
        public final String enrichedQuery;
        public final String targetItem;
        public final double targetPrice;
        public final double hypotheticalMonthlySavings;
        public final double hypotheticalDownPayment;
        public final boolean isFollowUp;

        public ContextualQuery(String originalQuery, String enrichedQuery, String targetItem,
                               double targetPrice, double hypotheticalMonthlySavings,
                               double hypotheticalDownPayment, boolean isFollowUp) {
            this.originalQuery = originalQuery;
            this.enrichedQuery = enrichedQuery;
            this.targetItem = targetItem;
            this.targetPrice = targetPrice;
            this.hypotheticalMonthlySavings = hypotheticalMonthlySavings;
            this.hypotheticalDownPayment = hypotheticalDownPayment;
            this.isFollowUp = isFollowUp;
        }
    }
}
