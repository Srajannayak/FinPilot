package com.finpilot.app.database;

import androidx.room.Ignore;

/**
 * POJO for category spending aggregation queries.
 */
public class CategoryTotal {
    public String category;
    public double total;

    public CategoryTotal() {}

    @Ignore
    public CategoryTotal(String category, double total) {
        this.category = category;
        this.total = total;
    }
}
