package com.finpilot.app.util;

import com.finpilot.app.R;

public class IconHelper {

    public static int getCategoryIconRes(String category) {
        if (category == null) return R.drawable.ic_cat_other;
        String lower = category.toLowerCase();

        if (lower.contains("food") || lower.contains("dining") || lower.contains("swiggy") || lower.contains("zomato")) {
            return R.drawable.ic_cat_food;
        }
        if (lower.contains("shop") || lower.contains("amazon") || lower.contains("flipkart") || lower.contains("mart")) {
            return R.drawable.ic_cat_shopping;
        }
        if (lower.contains("transport") || lower.contains("travel") || lower.contains("uber") || lower.contains("ola") || lower.contains("fuel") || lower.contains("petrol")) {
            return R.drawable.ic_cat_transport;
        }
        if (lower.contains("bill") || lower.contains("utility") || lower.contains("recharge") || lower.contains("electricity") || lower.contains("power")) {
            return R.drawable.ic_cat_bills;
        }
        if (lower.contains("salary") || lower.contains("payroll")) {
            return R.drawable.ic_cat_salary;
        }
        if (lower.contains("refund")) {
            return R.drawable.ic_cat_refund;
        }
        if (lower.contains("cashback") || lower.contains("reward")) {
            return R.drawable.ic_cat_cashback;
        }

        return R.drawable.ic_cat_other;
    }
}
