package com.example.ongtre;

import android.database.Cursor;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.List;

/** ListView recycles a screenful of rows. SQLite windows the results, including years far in the past. */
final class EntryTimeline extends BaseAdapter implements AutoCloseable {
    private final Screen screen;
    private final Cursor cursor;
    private final List<Ledger.Wallet> wallets;
    private final int[] matches;
    private final int count;

    EntryTimeline(Screen screen,List<Ledger.Wallet> wallets,TransactionFilter filter,String search) {
        this.screen=screen;
        this.wallets=wallets;
        cursor=filter.open(screen.db);
        int size=cursor.getCount();
        String term=CategoryCatalog.normalize(search);
        if (term.isEmpty()) {
            matches=null;
            count=size;
        } else {
            matches=new int[size];
            int n=0;
            while (cursor.moveToNext()) {
                Entry e=screen.db.read(cursor);
                String fields=e.note+" "+screen.db.path(e.category)+" "+route(wallets,e)+" "+e.amount+
                        " "+Money.format(e.amount)+" "+e.date.format(Screen.FULL_DATE);
                if (CategoryCatalog.normalize(fields).contains(term)) matches[n++]=cursor.getPosition();
            }
            count=n;
        }
    }

    static String route(List<Ledger.Wallet> wallets,Entry e) {
        String source=Ledger.name(wallets,e.wallet);
        return e.transfer()?source+" → "+Ledger.name(wallets,e.destination):source;
    }
    static String value(Entry e) {
        return (e.transfer()?"":e.category.income()?"+":"−")+Money.format(e.amount);
    }
    static int color(Screen s,Entry e) {
        return e.transfer() || e.category.tab()==Category.DEBT ? s.BLUE : e.category.income()?s.GREEN:s.RED;
    }
    @Override public int getCount() { return cursor.isClosed()?0:count; }
    private void move(int position) { cursor.moveToPosition(matches==null?position:matches[position]); }
    @Override public long getItemId(int position) { move(position); return cursor.getLong(0); }
    @Override public boolean hasStableIds() { return true; }
    @Override public Entry getItem(int position) { move(position); return screen.db.read(cursor); }
    @Override public void close() { cursor.close(); }

    @Override public View getView(int position,View old,ViewGroup parent) {
        Entry entry=getItem(position);
        boolean first=position==0;
        if (!first) {
            move(position-1);
            first=!entry.date.toString().equals(cursor.getString(4));
        }
        Row holder=old==null?new Row(screen):(Row)old.getTag();
        holder.date.setVisibility(first?View.VISIBLE:View.GONE);
        if (first) {
            LocalDate day=entry.date;
            String label=screen.dateLabel(day);
            if (day.equals(LocalDate.now()) || day.equals(LocalDate.now().minusDays(1)))
                label+="   ·   "+day.format(Screen.FULL_DATE);
            holder.date.setText(label);
        }
        holder.icon.setText(entry.category.symbol);
        CategoryViews.setSymbolBackground(screen,holder.icon,entry.category.symbol,false);
        holder.title.setText(entry.title());
        holder.detail.setText((entry.transfer()?"":screen.db.path(entry.category)+" · ")+route(wallets,entry));
        holder.amount.setText(value(entry));
        holder.amount.setTextColor(color(screen,entry));
        return holder.box;
    }

    private static final class Row {
        final LinearLayout box;
        final TextView date, icon, title, detail, amount;
        Row(Screen s) {
            box=s.column();
            box.setTag(this);
            date=s.add(box,s.text("",14,s.MUTED,true),Screen.FILL,Screen.WRAP);
            s.pad(date,4,10);
            LinearLayout row=s.add(box,s.row(),Screen.FILL,Screen.WRAP);
            row.setMinimumHeight(s.dp(72));
            row.setBackground(s.rounded(s.WHITE,15));
            s.pad(row,12,11);
            icon=s.add(row,s.categoryIcon(Category.FOOD),38,38);
            s.gap(row,10);
            LinearLayout body=s.expand(row,s.column());
            title=s.add(body,s.text("",15,s.INK,true),Screen.FILL,Screen.WRAP);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.gap(body,4);
            detail=s.add(body,s.text("",12,s.MUTED,false),Screen.FILL,Screen.WRAP);
            s.gap(row,5);
            amount=s.add(row,s.fit(s.text("",15,s.INK,true),15),Screen.WRAP,32);
            amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            amount.setMaxWidth((int)(s.getResources().getDisplayMetrics().widthPixels*.36));
        }
    }
}
