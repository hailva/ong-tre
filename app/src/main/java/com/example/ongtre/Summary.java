package com.example.ongtre;

import java.util.LinkedHashMap;
import java.util.List;

final class Summary {
    final LinkedHashMap<Category, Long> totals = new LinkedHashMap<>();
    long income, spending;

    Summary(List<Entry> entries) {
        for (Entry e : entries) {
            if (e.category.income()) income += e.amount;
            else spending += e.amount;
            totals.put(e.category, totals.getOrDefault(e.category, 0L) + e.amount);
        }
    }
}
