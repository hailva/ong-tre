package com.example.ongtre;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Screen {
    private final String[] titles = {"Tổng quan","Sổ giao dịch","Báo cáo","Ví của tôi"};
    private int tab, filter, limit = 40;
    private boolean hidden, reportIncome;
    private YearMonth month = YearMonth.now();
    private String search = "";
    private LinearLayout content;
    private List<Entry> entries;
    private List<Ledger.Wallet> wallets;
    private Summary summary;
    private long balance;
    private ScrollView scroll;
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { select(0); }
    };

    @Override void onReady(Bundle state) {
        tab=getIntent().getIntExtra("tab",0);
        if(state==null) Cloud.schedule(db);
        getOnBackPressedDispatcher().addCallback(this,back);
        hidden = getPreferences(MODE_PRIVATE).getBoolean("hidden",false);
        if (state != null) {
            tab = state.getInt("tab");
            month = YearMonth.parse(state.getString("month"));
            filter = state.getInt("filter");
            search = state.getString("search","");
            reportIncome = state.getBoolean("reportIncome");
        }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab",tab);
        state.putString("month",month.toString());
        state.putInt("filter",filter);
        state.putString("search",search);
        state.putBoolean("reportIncome",reportIncome);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume() { super.onResume(); if (!isFinishing()) showPage(false); }

    private void select(int next) {
        tab = next;
        limit = 40;
        search = "";
        filter = 0;
        showPage(true);
    }
    private void showPage(boolean top) {
        int y = top || scroll == null ? 0 : scroll.getScrollY();
        root.removeAllViews();
        back.setEnabled(tab != 0);
        wallets = db.wallets();
        balance = 0;
        for (Ledger.Wallet w : wallets) balance += w.balance;
        entries = db.month(month);
        summary = new Summary(entries);
        header();
        content = column();
        scroll = scroller(content);
        content.setPadding(dp(16),dp(4),dp(16),dp(24));
        switch (tab) {
            case 0: overview(); break;
            case 1: ledger(); break;
            case 2: report(); break;
            case 3: walletsPage(); break;
        }
        navigation();
        if (y > 0) scroll.post(()->scroll.scrollTo(0,y));
    }

    private void header() {
        LinearLayout header = add(root,row(),FILL,66);
        pad(header,16,0);
        if (tab == 0) {
            Glyph account=add(header,disk("leaf",WHITE,GREEN,23),40,40);
            account.setContentDescription("Tài khoản đăng nhập");
            click(account,()->open(AccountActivity.class));
            gap(header,9);
        }
        TextView title = expand(header,fit(text(tab==0 ? "Ống Tre" : titles[tab],23,INK,true),23));
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        if (tab == 3) {
            add(header,button("＋ Thêm ví",MINT,GREEN,()->walletDialog(null)),WRAP,WRAP);
            return;
        }
        LinearLayout when = add(header,row(),WRAP,44);
        when.setBackground(rounded(WHITE,14));
        pad(when,10,0);
        add(when,icon("calendar",GREEN,18),22,30);
        gap(when,4);
        add(when,text("Tháng " + month.getMonthValue() + "/" + month.getYear(),14,INK,true),WRAP,WRAP);
        add(when,icon("down",MUTED,16),20,30);
        click(when,this::selectMonth);
    }

    private void selectMonth() {
        LinearLayout box = column();
        pad(box,18,12);
        int[] year = {month.getYear()};
        LinearLayout head = add(box,row(),FILL,48);
        TextView value = text(String.valueOf(year[0]),19,INK,true);
        value.setGravity(Gravity.CENTER);
        LinearLayout grid = column();
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("Tháng này",(d,i)->{ month=YearMonth.now(); showPage(true); })
                .setNegativeButton("Đóng",null).create();
        Runnable bind = ()->{
            value.setText(String.valueOf(year[0]));
            grid.removeAllViews();
            for (int r=0;r<4;r++) {
                LinearLayout cells = add(grid,row(),FILL,56);
                for (int i=1;i<=3;i++) {
                    YearMonth option = YearMonth.of(year[0],r*3+i);
                    TextView v = expand(cells,button("Thg " + option.getMonthValue(),month.equals(option)?MINT:WHITE,GREEN,()->{
                        month=option;
                        dialog.dismiss();
                        showPage(true);
                    }));
                    if (option.isAfter(YearMonth.now())) { v.setEnabled(false); v.setTextColor(0xffbcc8cb); }
                }
            }
        };
        add(head,action("prev","Năm trước",()->{if(year[0]>1900)year[0]--; bind.run();}),48,48);
        expand(head,value);
        add(head,action("next","Năm sau",()->{if(year[0]<YearMonth.now().getYear())year[0]++; bind.run();}),48,48);
        add(box,grid,FILL,WRAP);
        bind.run();
        dialog.show();
    }

    private void navigation() {
        LinearLayout nav = add(root,row(),FILL,76);
        int accent=theme==0?0xff245ee8:theme==2?0xff087356:0xff203954;
        nav.setBackground(rounded(accent,34));
        LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)nav.getLayoutParams();
        params.setMargins(dp(10),dp(3),dp(10),dp(7));
        String[] labels = {"Tổng quan","Ví tiền","Báo cáo","Khác"};
        String[] icons = {"home","wallet","chart","grid"};
        int[] pages={0,3,2,4};
        for (int i=0;i<4;i++) {
            if (i==2) {
                Glyph plus = add(nav,disk("plus",accent,0xffffffff,30),54,54);
                plus.setElevation(dp(4));
                plus.setContentDescription("Thêm giao dịch");
                click(plus,()->{
                    Entry e = new Entry();
                    if (!month.equals(YearMonth.now()) && tab != 3) e.date = month.atEndOfMonth();
                    edit(e);
                });
            }
            int index=pages[i], color = index==tab ? 0xffffffff : 0xffd6e4ff;
            LinearLayout item = expand(nav,column());
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(64));
            add(item,icon(icons[i],color,24),38,30);
            gap(item,3);
            TextView label = add(item,fit(text(labels[i],12,color,index==tab),12),FILL,18);
            label.setGravity(Gravity.CENTER);
            click(item,()->{ if(index==4) open(FeaturesActivity.class); else select(index); });
        }
    }

    private void balancePanel() {
        LinearLayout panel = add(content,new BalanceArt(this),FILL,WRAP);
        panel.setPadding(dp(20),dp(13),dp(20),dp(19));
        LinearLayout first = add(panel,row(),FILL,42);
        add(first,text("Tổng số dư",15,0xffd7faf1,true),WRAP,WRAP);
        Glyph eye = add(first,icon(hidden ? "hide" : "eye",0xffffffff,20),44,42);
        eye.setContentDescription(hidden ? "Hiện số dư" : "Ẩn số dư");
        click(eye,()->{
            hidden = !hidden;
            getPreferences(MODE_PRIVATE).edit().putBoolean("hidden",hidden).apply();
            showPage(false);
        });
        TextView total = add(panel,fit(text(hidden ? "•••••• ₫" : Money.format(balance),32,0xffffffff,true),32),FILL,44);
        total.setPadding(0,0,dp(76),0);
        total.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        gap(panel,13);
        LinearLayout more = add(panel,row(),WRAP,32);
        more.setBackground(rounded(0x26ffffff,12));
        pad(more,10,0);
        add(more,icon("wallet",0xffffffff,16),18,24);
        gap(more,6);
        add(more,text(wallets.size() + " ví" + (tab==0 ? "  ·  Xem chi tiết" : " đang quản lý"),13,0xffffffff,true),WRAP,WRAP);
        if (tab==0) {
            add(more,icon("next",0xffffffff,15),18,24);
            click(more,()->select(3));
        }
    }

    private void overview() {
        balancePanel();
        gap(content,14);
        FeaturesActivity.home(this,content);
        gap(content,14);
        overviewTotals();
        gap(content,14);
        budget();
        gap(content,14);
        LinearLayout recent = card(content);
        section(recent,"Giao dịch gần đây","Xem tất cả",()->select(1));
        if (entries.isEmpty()) {
            gap(recent,16);
            LinearLayout empty = add(recent,row(),FILL,WRAP);
            add(empty,disk("receipt",GREEN,MINT,23),46,46);
            gap(empty,12);
            LinearLayout info = expand(empty,column());
            add(info,text("Chưa có giao dịch",15,INK,true),FILL,WRAP);
            gap(info,4);
            label(info,"Nhấn + hoặc nhắn tin để ghi khoản đầu tiên.");
        }
        for (int i=0; i<Math.min(entries.size(),4); i++) entryRow(recent,entries.get(i),true);
    }

    private void section(LinearLayout parent,String title,String link,Runnable callback) {
        LinearLayout head = add(parent,row(),FILL,32);
        TextView t = expand(head,fit(text(title,18,INK,true),18));
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        TextView more = add(head,text(link,14,GREEN,true),WRAP,32);
        click(more,callback);
    }

    private void overviewTotals() {
        LinearLayout card = card(content);
        if (tab == 0) section(card,"Tình hình thu chi","Báo cáo",()->select(2));
        else heading(card,"Tình hình thu chi");
        gap(card,14);
        LinearLayout cols = add(card,row(),FILL,WRAP);
        totalColumn(expand(cols,column()),true,summary.income);
        gap(cols,14);
        add(cols,new android.view.View(this),1,48).setBackgroundColor(LINE);
        gap(cols,16);
        totalColumn(expand(cols,column()),false,summary.spending);
        gap(card,15);
        line(card);
        gap(card,10);
        LinearLayout diff = add(card,row(),FILL,26);
        add(diff,text("Chênh lệch",14,MUTED,false),WRAP,WRAP);
        gap(diff,12);
        TextView amount = expand(diff,fit(text(Money.format(summary.income-summary.spending),16,INK,true),16));
        amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
    }
    private void totalColumn(LinearLayout column,boolean income,long amount) {
        int color = income ? GREEN : RED;
        LinearLayout line = add(column,row(),FILL,28);
        add(line,disk(income ? "in":"out",color,income ? MINT:PINK,16),26,26);
        gap(line,7);
        add(line,text(income ? "Tổng thu":"Tổng chi",14,MUTED,false),WRAP,WRAP);
        gap(column,5);
        add(column,fit(text(Money.format(amount),19,color,true),19),FILL,28);
    }

    private void budget() {
        long maximum = db.budget(month);
        LinearLayout panel = card(content);
        LinearLayout header = add(panel,row(),FILL,WRAP);
        add(header,disk("target",0xff7051d9,LILAC,23),42,42);
        gap(header,11);
        LinearLayout info = expand(header,column());
        add(info,fit(text("Ngân sách tháng",16,INK,true),16),FILL,24);
        if (maximum == 0) label(info,"Chưa đặt hạn mức");
        add(header,text(maximum == 0 ? "Thiết lập" : "Sửa",14,GREEN,true),WRAP,38);
        gap(header,4);
        add(header,icon("next",GREEN,16),16,30);
        click(panel,()->budgetDialog(maximum));
        if (maximum > 0) {
            gap(panel,12);
            long left = maximum - summary.spending;
            LinearLayout track = add(panel,row(),FILL,8);
            track.setBackground(rounded(LINE,6));
            float used = Math.min(1f, (float) summary.spending / maximum);
            android.view.View fill = new android.view.View(this);
            fill.setBackground(rounded(left < 0 ? RED : GREEN,6));
            track.setWeightSum(1f);
            track.addView(fill, new LinearLayout.LayoutParams(0,FILL,used));
            gap(panel,10);
            TextView progress = label(panel,(left>=0?"Còn ":"Vượt ") + Money.format(Math.abs(left)) + "  /  " + Money.format(maximum));
            if (left < 0) progress.setTextColor(RED);
        }
    }

    private void entryRow(LinearLayout parent,Entry e,boolean date) {
        LinearLayout row = add(parent,row(),FILL,WRAP);
        pad(row,0,12);
        add(row,categoryIcon(e.category),42,42);
        gap(row,10);
        LinearLayout body = expand(row,column());
        TextView title = add(body,text(e.title(),15,INK,true),FILL,WRAP);
        title.setSingleLine();
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        gap(body,4);
        TextView detail = add(body,text((date?dateLabel(e.date):db.path(e.category)) + " · " + Ledger.name(wallets,e.wallet),12,MUTED,false),FILL,WRAP);
        detail.setMaxLines(2);
        gap(row,6);
        boolean income = e.category.income();
        TextView value = add(row,fit(text((income?"+":"−") + Money.format(e.amount),15,income?GREEN:RED,true),15),WRAP,32);
        value.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*.36));
        click(row,()->edit(e));
    }

    private void ledger() {
        LinearLayout actions = add(content,row(),FILL,WRAP);
        String[] options = {"Tất cả","Thu","Chi"};
        for (int i=0;i<3;i++) {
            int selected = i;
            expand(actions,button(options[i],filter==i?GREEN:WHITE,filter==i?WHITE:MUTED,()->{
                filter=selected; showPage(true);
            }));
            gap(actions,7);
        }
        Glyph searchButton = add(actions,disk("search",GREEN,WHITE,21),48,48);
        searchButton.setContentDescription("Tìm giao dịch");
        click(searchButton,this::searchDialog);
        if (!search.isEmpty()) {
            gap(content,12);
            add(content,button("Tìm “" + search + "”  ×",MINT,GREEN,()->{ search=""; showPage(true); }),FILL,WRAP);
        }
        List<Entry> matches = new ArrayList<>();
        for (Entry e : entries) {
            if (filter != 0 && e.category.income() != (filter == 1)) continue;
            String fields = e.note + " " + db.path(e.category) + " " + Ledger.name(wallets,e.wallet) + " " + e.amount;
            if (Interpreter.normalize(fields).contains(Interpreter.normalize(search))) matches.add(e);
        }
        gap(content,16);
        if (matches.isEmpty()) {
            LinearLayout empty=card(content);
            heading(empty,entries.isEmpty() ? "Chưa có giao dịch" : "Không tìm thấy giao dịch");
            gap(empty,8);
            label(empty,entries.isEmpty()?"Chọn tháng khác hoặc nhấn + để ghi thu chi.":"Thử đổi bộ lọc hoặc từ khóa tìm kiếm.");
            return;
        }
        LocalDate day = null;
        LinearLayout group = null;
        for (int i=0;i<Math.min(matches.size(),limit);i++) {
            Entry e = matches.get(i);
            if (!e.date.equals(day)) {
                day = e.date;
                if (group != null) gap(content,12);
                group = card(content);
                pad(group,14,10);
                label(group,dateLabel(day));
            } else line(group);
            entryRow(group,e,false);
        }
        if (matches.size()>limit) add(content,button("Xem thêm",MINT,GREEN,()->{ limit+=40; showPage(false); }),FILL,WRAP);
    }

    private void report() {
        overviewTotals();
        gap(content,14);
        LinearLayout box = card(content);
        heading(box,"Theo hạng mục");
        gap(box,12);
        LinearLayout actions = add(box,row(),FILL,WRAP);
        expand(actions,button("Chi tiêu",reportIncome ? BG:PINK,reportIncome?MUTED:RED,()->{reportIncome=false; showPage(false);}));
        gap(actions,10);
        expand(actions,button("Thu nhập",reportIncome ? MINT:BG,reportIncome?GREEN:MUTED,()->{reportIncome=true; showPage(false);}));
        long total = reportIncome ? summary.income : summary.spending;
        gap(box,16);
        add(box,new Donut(this,summary,reportIncome),FILL,164);
        gap(box,14);
        if (total == 0) {
            TextView empty = label(box,"Chưa có khoản " + (reportIncome?"thu":"chi") + " trong tháng.");
            empty.setGravity(Gravity.CENTER);
        }
        List<Category> sorted = new ArrayList<>(summary.totals.keySet());
        sorted.sort((a,b)->Long.compare(summary.totals.get(b),summary.totals.get(a)));
        for (Category cat : sorted) {
            if (cat.income() != reportIncome) continue;
            long amount = summary.totals.get(cat);
            LinearLayout row = add(box,row(),FILL,WRAP);
            row.setMinimumHeight(dp(60));
            pad(row,0,6);
            add(row,categoryIcon(cat),40,40);
            gap(row,10);
            LinearLayout detail = expand(row,column());
            add(detail,text(db.path(cat),15,INK,true),FILL,WRAP);
            add(detail,text(String.format(VI,"%.1f%%",100.0*amount/total),13,MUTED,false),FILL,WRAP);
            add(row,text(Money.format(amount),15,INK,true),WRAP,WRAP);
            click(row,()->{tab=1; limit=40; search=db.path(cat); filter=cat.income()?1:2; showPage(true);});
        }
        gap(content,14);
        budget();
    }

    private void walletsPage() {
        balancePanel();
        gap(content,14);
        LinearLayout box=card(content);
        heading(box,"Danh sách ví");
        gap(box,12);
        for (Ledger.Wallet w : wallets) {
            LinearLayout row=add(box,row(),FILL,72);
            add(row,disk(w.icon(),GREEN,MINT,22),42,42);
            gap(row,12);
            LinearLayout detail=expand(row,column());
            add(detail,fit(text(w.name,16,INK,true),16),FILL,26);
            add(detail,text(hidden ? "•••••• ₫" : Money.format(w.balance),15,MUTED,false),FILL,WRAP);
            add(row,icon("edit",MUTED,19),34,42);
            click(row,()->walletDialog(w));
        }
        label(box,"Chạm vào ví để sửa tên hoặc số dư ban đầu.");
    }

    private void searchDialog() {
        EditText term = input("Ghi chú, ví, hạng mục, số tiền",80);
        term.setText(search);
        new AlertDialog.Builder(this).setTitle("Tìm trong tháng").setView(term)
                .setNegativeButton("Hủy",null).setPositiveButton("Tìm",(dialog,i)->{
                    search=term.getText().toString().trim(); showPage(true);
                }).show();
    }

    private EditText moneyField(LinearLayout box,long number) {
        EditText input = add(box,input("0",18),FILL,WRAP);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (number>0) input.setText(String.valueOf(number));
        return input;
    }
    private void budgetDialog(long current) {
        LinearLayout box=column();
        pad(box,22,14);
        label(box,"Hạn mức chi tháng " + month.getMonthValue() + "/" + month.getYear() + " (VND)");
        gap(box,8);
        EditText value=moneyField(box,current);
        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle("Ngân sách tháng").setView(box)
                .setPositiveButton("Lưu",null).setNegativeButton("Hủy",null);
        if (current>0) builder.setNeutralButton("Bỏ hạn mức",(d,i)->{db.setBudget(month,0); showPage(false);});
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            long amount = Money.read(value.getText().toString());
            if (amount == 0) { value.setError("Hạn mức không hợp lệ"); return; }
            db.setBudget(month,amount);
            dialog.dismiss();
            showPage(false);
        });
    }
    private void walletDialog(Ledger.Wallet w) {
        LinearLayout box=column();
        pad(box,22,14);
        EditText name=add(box,input("Tên ví",35),FILL,WRAP);
        if (w!=null) name.setText(w.name);
        gap(box,14);
        label(box,"Số dư ban đầu (VND)");
        gap(box,8);
        EditText opening=moneyField(box,w==null?0:w.opening);
        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle(w==null ? "Thêm ví" : "Chỉnh sửa ví")
                .setView(box).setPositiveButton("Lưu",null).setNegativeButton("Hủy",null);
        if (w!=null && w.id>3) builder.setNeutralButton("Xóa ví",(d,i)->new AlertDialog.Builder(this)
                .setTitle("Xóa ví " + w.name + "?").setNegativeButton("Hủy",null).setPositiveButton("Xóa",(confirm,j)->{
                    if (!db.removeWallet(w.id)) toast("Không thể xóa ví đang có giao dịch");
                    showPage(false);
                }).show());
        AlertDialog dialog=builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title = name.getText().toString().trim();
            if (title.isEmpty()) { name.setError("Nhập tên ví"); return; }
            String raw=opening.getText().toString().trim();
            long start=Money.read(raw);
            if (start==0 && !raw.isEmpty() && !raw.equals("0")) { opening.setError("Số dư không hợp lệ"); return; }
            if (!db.saveWallet(w==null ? 0:w.id,title,start)) { name.setError("Tên ví đã tồn tại"); return; }
            dialog.dismiss();
            showPage(false);
        });
    }
}
