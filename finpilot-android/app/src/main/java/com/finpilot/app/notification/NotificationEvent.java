package com.finpilot.app.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Encapsulates all extracted fields from an incoming Android notification
 * for robust, multi-field semantic evaluation.
 */
public class NotificationEvent {

    private final String packageName;
    private final String title;
    private final String text;
    private final String bigText;
    private final String subText;
    private final String titleBig;
    private final String summaryText;
    private final String ticker;
    private final List<String> textLines;
    private final String channelId;
    private final String category;
    private final long postTime;
    private final String notificationKey;

    public NotificationEvent(
            String packageName,
            String title,
            String text,
            String bigText,
            String subText,
            String titleBig,
            String summaryText,
            String ticker,
            List<String> textLines,
            String channelId,
            String category,
            long postTime,
            String notificationKey) {
        this.packageName     = packageName != null ? packageName : "";
        this.title           = title != null ? title.trim() : "";
        this.text            = text != null ? text.trim() : "";
        this.bigText         = bigText != null ? bigText.trim() : "";
        this.subText         = subText != null ? subText.trim() : "";
        this.titleBig        = titleBig != null ? titleBig.trim() : "";
        this.summaryText     = summaryText != null ? summaryText.trim() : "";
        this.ticker          = ticker != null ? ticker.trim() : "";
        this.textLines       = textLines != null ? new ArrayList<>(textLines) : Collections.emptyList();
        this.channelId       = channelId != null ? channelId : "";
        this.category        = category != null ? category : "";
        this.postTime        = postTime > 0 ? postTime : System.currentTimeMillis();
        this.notificationKey = notificationKey != null ? notificationKey : "";
    }

    public String getPackageName() { return packageName; }
    public String getTitle() { return title; }
    public String getText() { return text; }
    public String getBigText() { return bigText; }
    public String getSubText() { return subText; }
    public String getTitleBig() { return titleBig; }
    public String getSummaryText() { return summaryText; }
    public String getTicker() { return ticker; }
    public List<String> getTextLines() { return textLines; }
    public String getChannelId() { return channelId; }
    public String getCategory() { return category; }
    public long getPostTime() { return postTime; }
    public String getNotificationKey() { return notificationKey; }

    /**
     * Builds a normalized, deduplicated string combining all available notification fields.
     */
    public String getCombinedContent() {
        Set<String> uniqueParts = new LinkedHashSet<>();

        if (!title.isEmpty()) uniqueParts.add(title);
        if (!titleBig.isEmpty()) uniqueParts.add(titleBig);
        if (!text.isEmpty()) uniqueParts.add(text);
        if (!bigText.isEmpty()) uniqueParts.add(bigText);
        if (!subText.isEmpty()) uniqueParts.add(subText);
        if (!summaryText.isEmpty()) uniqueParts.add(summaryText);
        if (!ticker.isEmpty()) uniqueParts.add(ticker);

        for (String line : textLines) {
            if (line != null && !line.trim().isEmpty()) {
                uniqueParts.add(line.trim());
            }
        }

        StringBuilder sb = new StringBuilder();
        for (String part : uniqueParts) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(part);
        }
        return sb.toString().trim();
    }

    /**
     * Returns a privacy-sanitized string for diagnostic debugging.
     */
    public String getSanitizedDiagnosticString() {
        return "NotificationEvent{" +
                "pkg='" + packageName + '\'' +
                ", channel='" + channelId + '\'' +
                ", title='" + title + '\'' +
                ", text='" + maskSensitive(text) + '\'' +
                ", bigText='" + maskSensitive(bigText) + '\'' +
                ", ticker='" + maskSensitive(ticker) + '\'' +
                ", postTime=" + postTime +
                '}';
    }

    private static String maskSensitive(String s) {
        if (s == null || s.isEmpty()) return "";
        // Mask 8+ digit numbers (phone, ref, account)
        return s.replaceAll("\\b\\d{4,}\\b", "****");
    }
}
