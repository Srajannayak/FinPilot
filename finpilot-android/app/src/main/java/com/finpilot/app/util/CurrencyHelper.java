package com.finpilot.app.util;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Utility for formatting currency in standard Indian numbering system (e.g. ₹1,25,000.50, ₹520.00).
 */
public class CurrencyHelper {

    /**
     * Formats an amount into standard Indian Rupee notation (e.g. "₹520.00", "₹1,25,000.50").
     */
    public static String formatRupee(double amount) {
        return formatRupee(amount, true);
    }

    /**
     * Formats an amount into standard Indian Rupee notation with or without decimals.
     */
    public static String formatRupee(double amount, boolean showDecimals) {
        boolean isNegative = amount < 0;
        double absVal = Math.abs(amount);

        long integerPart = (long) absVal;
        long decimalPart = Math.round((absVal - integerPart) * 100);

        String formattedInt = formatIndianInteger(integerPart);
        StringBuilder sb = new StringBuilder();

        if (isNegative) {
            sb.append("-");
        }
        sb.append("₹").append(formattedInt);

        if (showDecimals) {
            sb.append(".").append(String.format(Locale.ENGLISH, "%02d", decimalPart));
        }

        return sb.toString();
    }

    /**
     * Formats large integers according to Indian numbering grouping (e.g. 125000 -> "1,25,000").
     */
    public static String formatIndianInteger(long number) {
        if (number < 1000) {
            return String.valueOf(number);
        }

        String numStr = String.valueOf(number);
        int len = numStr.length();

        // Last 3 digits (hundreds)
        String lastThree = numStr.substring(len - 3);
        String remaining = numStr.substring(0, len - 3);

        StringBuilder sb = new StringBuilder();
        int remLen = remaining.length();

        // Group remaining digits in pairs of 2 from right to left
        for (int i = 0; i < remLen; i++) {
            if (i > 0 && (remLen - i) % 2 == 0) {
                sb.append(",");
            }
            sb.append(remaining.charAt(i));
        }

        sb.append(",").append(lastThree);
        return sb.toString();
    }
}
