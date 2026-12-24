package com.example.ongtre;

import android.database.Cursor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One account's category tree, including archived records needed for historical entries. */
final class CategoryCatalog {
    static final int MAX_FAVORITES = 7;
    private static final String[][] STARTERS = {
            {"FOOD_SNACK","FOOD_MEAL","FUN_PLAY","TRAVEL_FUEL","OTHER_FEE","STUDY","BILLS_NET"},
            {"SALARY","BONUS","ALLOWANCE","GIFT","BUSINESS","INTEREST","OTHER_IN"},
            {"LEND","BORROW","COLLECT","REPAY"}
    };
    private final Ledger ledger;
    private final Map<String,Category> all = new LinkedHashMap<>();

    CategoryCatalog(Ledger ledger) {
        this.ledger = ledger;
        for (Category c : Category.values()) all.put(c.name(),c);
        // Overrides can arrive in any order, including before the custom parent.
        List<Book> records = ledger.books(Book.CATEGORY);
        for (Book b : records) {
            Category base = Category.builtin(b.id);
            String parent = base != null ? base.parentId : (b.parentId == null ? "" : b.parentId);
            if (parent.isEmpty()) load(b,base,null);
        }
        for (Book b : records) {
            Category base = Category.builtin(b.id);
            String parent = base != null ? base.parentId : (b.parentId == null ? "" : b.parentId);
            if (!parent.isEmpty()) {
                Category group = all.get(parent);
                if (group == null || group.child()) throw new IllegalArgumentException("Nhóm không hợp lệ");
                load(b,base,group);
            }
        }
    }

    private void load(Book b,Category base,Category parent) {
        Category style = base != null ? base : parent;
        boolean income = style == null ? b.income : style.income();
        String symbol = b.symbol == null || b.symbol.isEmpty() ? (style == null ? "🏷️" : style.symbol) : b.symbol;
        all.put(b.id,new Category(b.id,income,b.name,style == null ? (income?"in":"out") : style.icon,
                style == null ? 0xff5080dd : style.color,"",parent == null ? "" : parent.name(),symbol,b.closed));
    }

    Category byId(String id) { return all.get(id); }

    List<Category> list(int tab,boolean archived) {
        List<Category> result = new ArrayList<>();
        for (Category c : all.values()) if (c.tab() == tab && c.archived == archived) result.add(c);
        return result;
    }

    List<Category> active() {
        List<Category> result = new ArrayList<>();
        for (Category c : all.values()) if (!c.archived) result.add(c);
        return result;
    }

    static String normalize(String value) {
        return Interpreter.normalize(value).trim().replaceAll("\\s+"," ");
    }

    // Never change an existing entry's direction or parent when editing its label.
    Category save(Category original,Category parent,int tab,String name,String symbol) {
        String title = name.trim().replaceAll("\\s+"," ");
        if (title.isEmpty()) throw new IllegalArgumentException("Hãy nhập tên hạng mục");
        if (original != null) {
            tab = original.tab();
            parent = original.child() ? byId(original.parentId) : null;
        }
        if (parent != null && (parent.archived || parent.child() || parent.tab() != tab))
            throw new IllegalArgumentException("Hãy chọn một nhóm đang sử dụng");
        if (parent == null && tab == Category.DEBT && original == null)
            throw new IllegalArgumentException("Chọn một trong bốn nhóm vay nợ");
        String parentId = parent == null ? "" : parent.name();
        String normalized = normalize(title);
        for (Category c : all.values()) {
            if (!c.equals(original) && c.tab() == tab && c.parentId.equals(parentId)
                    && normalize(c.title).equals(normalized))
                throw new IllegalArgumentException(c.archived ? "Tên này đã có trong Đã xóa. Hãy khôi phục mục cũ."
                        : "Tên này đã có trong nhóm");
        }
        Book record = new Book(Book.CATEGORY,title);
        if (original != null) record.id = original.name();
        record.parentId = parentId;
        record.income = original != null ? original.income() : parent != null ? parent.income() : tab == Category.INCOME;
        record.symbol = symbol;
        ledger.put(record);
        return ledger.resolve(record.id);
    }

    void archive(Category c,boolean hide) {
        if (hide && !c.child()) {
            if (Category.builtin(c.name()) != null) throw new IllegalArgumentException("Đây là nhóm mặc định");
            for (Category item : active()) if (item.parentId.equals(c.name()))
                throw new IllegalArgumentException("Hãy xóa các mục con trước");
        }
        if (!hide && c.child() && byId(c.parentId).archived)
            throw new IllegalArgumentException("Hãy khôi phục nhóm "+byId(c.parentId).title+" trước");
        // A tombstone also suppresses a built-in item after a sync or restart.
        Book record = new Book(Book.CATEGORY,c.title);
        record.id = c.name();
        record.income = c.income();
        record.parentId = c.parentId;
        record.symbol = c.symbol;
        record.closed = hide;
        ledger.put(record);
    }

    private Book pins(int tab) {
        for (Book b : ledger.books(Book.FAVORITES)) if (b.id.equals("favorites_"+tab)) return b;
        return null;
    }

    List<Category> favorites(int tab) {
        Set<Category> result = new LinkedHashSet<>();
        Book pins = pins(tab);
        if (pins != null) {
            for (String id : pins.members) offer(result,id,tab);
        } else {
            try (Cursor rows = ledger.getReadableDatabase().rawQuery(
                    "SELECT category FROM entries GROUP BY category ORDER BY COUNT(*) DESC,MAX(id) DESC",null)) {
                while (result.size() < MAX_FAVORITES && rows.moveToNext()) offer(result,rows.getString(0),tab);
            }
            for (String id : STARTERS[tab]) offer(result,id,tab);
        }
        return new ArrayList<>(result);
    }

    private void offer(Set<Category> result,String id,int tab) {
        Category c = byId(id);
        if (c != null && !c.archived && c.tab() == tab && result.size() < MAX_FAVORITES) result.add(c);
    }

    void pin(int tab,Set<String> ids) {
        if (ids.size() > MAX_FAVORITES) throw new IllegalArgumentException("Tối đa 7 hạng mục");
        Book b = new Book(Book.FAVORITES,"Hay dùng");
        b.id = "favorites_"+tab;
        for (String id : ids) {
            Category c = byId(id);
            if (c != null && !c.archived && c.tab() == tab) b.members.add(id);
        }
        ledger.put(b);
    }

    void automatic(int tab) {
        Book pins = pins(tab);
        if (pins != null) ledger.remove(pins);
    }

    List<Category> allRecords() { return new ArrayList<>(all.values()); }

    /** Match complete words so "gas" and "ga" do not collide. */
    Category suggest(Category fallback,String note) {
        String text = FinanceTerms.words(note);
        Category best = byId(fallback.name());
        int score = 0;
        if (fallback.tab()==Category.DEBT) return best;
        for (Category c : active()) {
            if (!c.child() || c.tab() == Category.DEBT || c.income() != fallback.income()) continue;
            int length=FinanceTerms.match(text,c);
            if (length == 0) continue;
            int match=2*length+(c.parentId.equals(fallback.name())?1:0);
            if (match > score) { best = c; score = match; }
            else if (match == score) best = byId(fallback.name());
        }
        return best;
    }
}
