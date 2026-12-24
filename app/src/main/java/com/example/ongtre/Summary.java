package com.example.ongtre;

import java.util.LinkedHashMap;
import java.util.List;

final class Summary {
    final LinkedHashMap<Category, Long> totals = new LinkedHashMap<>();
    // Only consumption and earnings contribute to the donut and the monthly spending cap.
    final LinkedHashMap<Category, Long> debt = new LinkedHashMap<>();
    long income, spending;

    long direct(Category c) {
        Long value=totals.get(c);
        return value==null?0L:value;
    }

    void include(Entry e) {
        if(e.transfer()) return;
        if(e.category.tab()==Category.DEBT) {
            debt.put(e.category,debt.getOrDefault(e.category,0L)+e.amount);
            return;
        }
        if(e.category.income()) income+=e.amount; else spending+=e.amount;
        totals.put(e.category,direct(e.category)+e.amount);
    }

    long usedBy(Category category) {
        java.util.Map<Category,Long> amounts=category.tab()==Category.DEBT?debt:totals;
        long total = amounts.getOrDefault(category, 0L);
        if (!category.child()) {
            for (java.util.Map.Entry<Category,Long> item : amounts.entrySet())
                if (item.getKey().parentId.equals(category.name())) total+=item.getValue();
        }
        return total;
    }

    Summary(List<Entry> entries) {
        for (Entry e : entries) include(e);
    }
}
