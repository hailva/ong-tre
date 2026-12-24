package com.example.ongtre;

import android.database.Cursor;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** The same predicates drive the chat totals and the transactions behind them. */
final class TransactionFilter implements Serializable {
    static final int ALL=0, INCOME=1, EXPENSE=2, DEBT=3, TRANSFER=4, ORDINARY=5;
    int kind;
    long wallet;
    String category="";
    boolean includeChildren=true;
    LocalDate from, to;

    void month(YearMonth value) {
        from=value==null?null:value.atDay(1);
        to=value==null?null:value.atEndOfMonth();
    }

    String period() {
        if (from==null) return "Tất cả thời gian";
        YearMonth month=YearMonth.from(from);
        if (from.equals(month.atDay(1)) && to.equals(month.atEndOfMonth()))
            return "Tháng "+month.getMonthValue()+"/"+month.getYear();
        if (from.equals(to)) return from.format(Screen.FULL_DATE);
        if (from.getDayOfYear()==1 && to.equals(from.plusYears(1).minusDays(1))) return "Năm "+from.getYear();
        return from.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))+" – "+to.format(Screen.FULL_DATE);
    }

    String scope(Ledger db) {
        Category selected=db.resolve(category);
        String label=selected==null?"":db.path(selected);
        if (wallet!=0) label+=(label.isEmpty()?"":" · ")+Ledger.name(db.wallets(),wallet);
        return label;
    }

    Cursor open(Ledger db) {
        StringBuilder where=new StringBuilder("1");
        List<String> args=new ArrayList<>();
        if (from!=null) {
            where.append(" AND day BETWEEN ? AND ?");
            args.add(from.toString());
            args.add(to.toString());
        }
        if (wallet!=0) {
            where.append(" AND (wallet=? OR destination=?)");
            args.add(Long.toString(wallet));
            args.add(Long.toString(wallet));
        }
        if (kind==TRANSFER) where.append(" AND destination IS NOT NULL");
        if (kind==INCOME) where.append(" AND amount>0");
        if (kind==EXPENSE) where.append(" AND amount<0");
        if (kind!=ALL && kind!=TRANSFER) where.append(" AND destination IS NULL");
        // Include archived subcategories when opening a group in a previous year.
        if (kind==DEBT || kind==INCOME || kind==EXPENSE || kind==ORDINARY || !category.isEmpty()) {
            boolean excludeDebts=category.isEmpty() && kind!=DEBT;
            List<String> keys=new ArrayList<>();
            for (int tab=0;tab<=Category.DEBT;tab++) {
                if (category.isEmpty() && tab!=Category.DEBT) continue;
                for (boolean archived : new boolean[]{false,true}) {
                    for (Category c : db.catalog().list(tab,archived)) {
                        if (!category.isEmpty()) {
                            if (!category.equals(c.name()) && !(includeChildren && category.equals(c.parentId))) continue;
                            if ((kind==DEBT)!=(tab==Category.DEBT) && kind!=ALL) continue;
                        }
                        keys.add(c.name());
                    }
                }
            }
            if (keys.isEmpty()) where.append(" AND 0");
            else {
                where.append(excludeDebts?" AND category NOT IN (":" AND category IN (");
                where.append(String.join(",",java.util.Collections.nCopies(keys.size(),"?"))).append(")");
                args.addAll(keys);
            }
        }
        return db.getReadableDatabase().query("entries",null,where.toString(),args.toArray(new String[0]),
                null,null,"day DESC,id DESC");
    }
}
