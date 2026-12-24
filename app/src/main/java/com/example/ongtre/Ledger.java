package com.example.ongtre;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.google.gson.Gson;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

final class Ledger extends SQLiteOpenHelper {
    private static Ledger instance;
    final String owner;
    private final Gson gson = new Gson();
    private CategoryCatalog catalogue;
    // No active Firebase account means no ledger, including after a sign-out.
    static synchronized Ledger current(Context context) {
        String uid = Cloud.uid();
        if (uid.isEmpty()) {
            instance = null;
            return null;
        }
        if (instance == null || !instance.owner.equals(uid)) instance = new Ledger(context.getApplicationContext(),uid);
        return instance;
    }

    Ledger(Context context, String uid) {
        super(context, uid.isEmpty() ? "ongtre.db" : "account_" + android.util.Base64.encodeToString(
                uid.getBytes(java.nio.charset.StandardCharsets.UTF_8), android.util.Base64.NO_WRAP | android.util.Base64.URL_SAFE) + ".db", null, 3);
        owner=uid;
    }

    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE wallets(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE COLLATE NOCASE NOT NULL, opening INTEGER NOT NULL)");
        db.execSQL("INSERT INTO wallets(name,opening) VALUES('Tiền mặt',0),('Ngân hàng',0),('Ví điện tử',0)");
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, wallet INTEGER NOT NULL REFERENCES wallets(id), " +
                "amount INTEGER NOT NULL CHECK(amount<>0), category TEXT NOT NULL, day TEXT NOT NULL, note TEXT NOT NULL, source TEXT NOT NULL)");
        db.execSQL("CREATE INDEX entries_day ON entries(day,id)");
        db.execSQL("CREATE INDEX entries_wallet ON entries(wallet)");
        db.execSQL("CREATE TABLE budgets(month TEXT PRIMARY KEY, amount INTEGER NOT NULL)");
        createV2(db);
        createV3(db);
    }
    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from < 2) createV2(db);
        if (from < 3) createV3(db);
    }

    private void createV3(SQLiteDatabase db) {
        // A transfer has a single id. Its credit and debit can never be edited separately.
        db.execSQL("ALTER TABLE entries ADD COLUMN destination INTEGER REFERENCES wallets(id) CHECK(destination<>wallet)");
        db.execSQL("ALTER TABLE entries ADD COLUMN merchant TEXT");
        db.execSQL("CREATE INDEX entries_destination ON entries(destination)");
    }

    private void createV2(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE books(id TEXT PRIMARY KEY, kind TEXT NOT NULL, data TEXT NOT NULL)");
        db.execSQL("CREATE TABLE history(id INTEGER PRIMARY KEY AUTOINCREMENT, event TEXT, time INTEGER, label TEXT, amount INTEGER, source TEXT)");
        db.execSQL("CREATE TABLE state(base INTEGER, generation INTEGER, saved INTEGER)");
        db.execSQL("INSERT INTO state VALUES (0,0,0)");
        db.execSQL("INSERT INTO history(event,time,label,amount,source) SELECT 'Đã ghi',strftime('%s',day)*1000,CASE WHEN note='' THEN category ELSE note END,amount,source FROM entries ORDER BY day,id");
        String[] actions={"INSERT","UPDATE","DELETE"};
        String[] labels={"Thêm","Sửa","Xóa"};
        for (int i=0;i<actions.length;i++) {
            String row=i==2?"OLD.":"NEW.";
            db.execSQL("CREATE TRIGGER log_"+i+" AFTER "+actions[i]+" ON entries BEGIN INSERT INTO history(event,time,label,amount,source) VALUES ('"+
                    labels[i]+"',strftime('%s','now')*1000,CASE WHEN "+row+"note='' THEN "+row+"category ELSE "+row+"note END,"+row+"amount,"+row+"source); END");
            for (String table : new String[]{"wallets","entries","budgets","books"}) {
                db.execSQL("CREATE TRIGGER change_"+table+i+" AFTER "+actions[i]+" ON "+table+
                        " BEGIN UPDATE state SET generation=generation+1; END");
            }
        }
    }

    private void changed() { if (!owner.isEmpty()) Cloud.schedule(this); }

    List<Book> books(String kind) {
        List<Book> all=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT data FROM books WHERE kind=? ORDER BY rowid DESC",new String[]{kind})) {
            while(c.moveToNext()) all.add(gson.fromJson(c.getString(0),Book.class));
        }
        return all;
    }

    void put(Book b) {
        ContentValues row=new ContentValues();
        row.put("id",b.id);
        row.put("kind",b.kind);
        row.put("data",gson.toJson(b));
        getWritableDatabase().replaceOrThrow("books",null,row);
        if (Book.CATEGORY.equals(b.kind)) catalogue=null;
        changed();
    }
    void remove(Book b) {
        getWritableDatabase().delete("books","id=?",new String[]{b.id});
        if (Book.CATEGORY.equals(b.kind)) catalogue=null;
        changed();
    }
    void reload() { catalogue=null; }
    CategoryCatalog catalog() {
        if (catalogue == null) catalogue = new CategoryCatalog(this);
        return catalogue;
    }
    Category resolve(String key) { return Category.TRANSFER.name().equals(key) ? Category.TRANSFER : catalog().byId(key); }
    List<Category> categories() { return catalog().active(); }
    String path(Category c) { return c.child() ? resolve(c.parentId).title+" › "+c.title : c.title; }
    long[] outstanding(LocalDate through) {
        long borrowed=0,lent=0;
        try(Cursor rows=getReadableDatabase().rawQuery(
                "SELECT category,SUM(amount) FROM entries WHERE day<=? GROUP BY category",
                new String[]{through.toString()})) {
            while(rows.moveToNext()) {
                Category c=resolve(rows.getString(0));
                if(c==null || c.tab()!=Category.DEBT) continue;
                if(c.groupId().equals(Category.BORROW.name()) || c.groupId().equals(Category.REPAY.name()))
                    borrowed+=rows.getLong(1);
                else lent-=rows.getLong(1);
            }
        }
        return new long[]{Math.max(0,borrowed),Math.max(0,lent)};
    }

    Map<String,Long> debtTotals() {
        Map<String,Long> amounts = new HashMap<>();
        try (Cursor rows = getReadableDatabase().rawQuery(
                "SELECT category, SUM(amount) FROM entries GROUP BY category",null)) {
            while (rows.moveToNext()) {
                Category c = resolve(rows.getString(0));
                if (c != null && c.child() && c.tab()==Category.DEBT)
                    amounts.put(c.name(),Math.abs(rows.getLong(1)));
            }
        }
        return amounts;
    }

    boolean inUse(Category category) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT 1 FROM entries WHERE category=? LIMIT 1",new String[]{category.name()})) {
            if(c.moveToFirst()) return true;
        }
        for (String kind:new String[]{Book.TEMPLATE,Book.LIMIT}) for(Book b:books(kind))
            if(category.name().equals(b.category)) return true;
        return false;
    }
    List<String[]> history(int limit) {
        List<String[]> out=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT event,time,label,amount,source FROM history ORDER BY id DESC LIMIT ?",args(limit))) {
            while(c.moveToNext()) {
                String label=c.getString(2);
                Category cat=resolve(label);
                out.add(new String[]{c.getString(0),c.getString(1),cat==null?label:cat.title,c.getString(3),c.getString(4)});
            }
        }
        return out;
    }

    static class Wallet {
        long id, opening, balance;
        String name;
        String icon() { return id == 2 ? "bank" : id == 3 ? "phone" : "wallet"; }
    }

    List<Wallet> wallets() {
        List<Wallet> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT w.id,w.name,w.opening,w.opening+COALESCE(SUM(e.amount),0) " +
                "FROM wallets w LEFT JOIN (SELECT wallet,amount FROM entries UNION ALL "+
                "SELECT destination,-amount FROM entries WHERE destination IS NOT NULL) e "+
                "ON e.wallet=w.id GROUP BY w.id ORDER BY w.id",null)) {
            while (c.moveToNext()) {
                Wallet w = new Wallet();
                w.id = c.getLong(0);
                w.name = c.getString(1);
                w.opening = c.getLong(2);
                w.balance = c.getLong(3);
                result.add(w);
            }
        }
        return result;
    }

    static String name(List<Wallet> wallets, long id) {
        for (Wallet w : wallets) if (w.id == id) return w.name;
        return "Chọn ví";
    }

    boolean saveWallet(long id, String name, long opening) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("opening", opening);
        SQLiteDatabase db = getWritableDatabase();
        try {
            boolean done = id==0 ? db.insertOrThrow("wallets",null,values)>0 : db.update("wallets",values,"id=?",args(id))==1;
            if(done) changed();
            return done;
        } catch (android.database.sqlite.SQLiteConstraintException duplicate) {
            return false;
        }
    }

    boolean removeWallet(long id) {
        for (Book b:books(Book.TEMPLATE)) if (b.wallet==id) return false;
        boolean removed=id > 3 && getWritableDatabase().delete("wallets",
                "id=? AND NOT EXISTS (SELECT 1 FROM entries WHERE wallet=wallets.id OR destination=wallets.id)", args(id)) == 1;
        if(removed) changed();
        return removed;
    }

    private static String[] args(long id) { return new String[]{Long.toString(id)}; }

    void save(Entry e) {
        if (e.amount <= 0 || e.amount > Money.MAX || e.date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Giao dịch không hợp lệ");
        }
        ContentValues values = new ContentValues();
        if (e.transfer() != Category.TRANSFER.equals(e.category) || e.destination == e.wallet)
            throw new IllegalArgumentException("Ví chuyển và ví nhận phải khác nhau");
        if (e.transfer()) values.put("destination",e.destination);
        else values.putNull("destination");
        values.put("merchant",e.merchant);
        values.put("wallet", e.wallet);
        values.put("amount", e.signed());
        values.put("category", e.category.name());
        values.put("day", e.date.toString());
        values.put("note", e.note);
        values.put("source", e.source);
        SQLiteDatabase db = getWritableDatabase();
        if (e.id == 0) e.id = db.insertOrThrow("entries", null, values);
        else if (db.update("entries", values, "id=?", args(e.id)) != 1) {
            throw new IllegalArgumentException("Giao dịch đã bị xóa");
        }
        changed();
    }

    void delete(long id) { getWritableDatabase().delete("entries", "id=?", args(id)); changed(); }

    Entry find(long id) {
        try (Cursor c = getReadableDatabase().query("entries", null, "id=?", args(id), null, null, null)) {
            return c.moveToFirst() ? read(c) : null;
        }
    }

    List<Entry> month(YearMonth month) {
        List<Entry> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("entries", null, "day BETWEEN ? AND ?",
                new String[]{month.atDay(1).toString(), month.atEndOfMonth().toString()},
                null, null, "day DESC,id DESC")) {
            while (c.moveToNext()) result.add(read(c));
        }
        return result;
    }

    Entry duplicateReceipt(Entry draft) {
        if (!"Hóa đơn".equals(draft.source)) return null;
        String shop = Receipt.shopKey(draft.merchant.isEmpty() ? draft.note : draft.merchant);
        try (Cursor c=getReadableDatabase().query("entries",null,
                "id<>? AND day=? AND amount=? AND destination IS NULL",
                new String[]{Long.toString(draft.id),draft.date.toString(),Long.toString(draft.signed())},
                null,null,"id DESC")) {
            while (c.moveToNext()) {
                Entry saved=read(c);
                String other=Receipt.shopKey(saved.merchant.isEmpty() ? saved.note : saved.merchant);
                if (!shop.isEmpty() && shop.equals(other)) return saved;
                if ("Hóa đơn".equals(saved.source) && (shop.isEmpty() || other.isEmpty())) return saved;
            }
        }
        return null;
    }

    Entry read(Cursor c) {
        Entry e = new Entry();
        e.id = c.getLong(0);
        e.wallet = c.getLong(1);
        e.amount = Math.abs(c.getLong(2));
        e.category = resolve(c.getString(3));
        e.date = LocalDate.parse(c.getString(4));
        e.note = c.getString(5);
        e.source = c.getString(6);
        e.destination = c.isNull(7) ? 0 : c.getLong(7);
        e.merchant = c.isNull(8) ? "" : c.getString(8);
        return e;
    }

    long budget(YearMonth month) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT amount FROM budgets WHERE month=?",
                new String[]{month.toString()})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }
    void setBudget(YearMonth month, long amount) {
        ContentValues values = new ContentValues();
        values.put("month", month.toString());
        values.put("amount", amount);
        getWritableDatabase().replaceOrThrow("budgets", null, values);
        changed();
    }
}
