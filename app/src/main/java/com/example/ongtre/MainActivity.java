package com.example.ongtre;

import android.os.Bundle;
import android.content.Intent;
import android.widget.ListView;
import android.widget.HorizontalScrollView;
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
    private int tab;
    private TransactionFilter query=new TransactionFilter();
    private EntryTimeline timeline;
    private ListView list;
    private int savedPosition, savedTop;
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
        @Override public void handleOnBackPressed() { if (getIntent().hasExtra("query")) finish(); else select(0); }
    };

    @Override void onReady(Bundle state) {
        tab=getIntent().getIntExtra("tab",0);
        if(state==null) {
            Cloud.schedule(db);
            if (getIntent().hasExtra("query")) query=(TransactionFilter)getIntent().getSerializableExtra("query");
        }
        getOnBackPressedDispatcher().addCallback(this,back);
        hidden = getPreferences(MODE_PRIVATE).getBoolean("hidden",false);
        if (state != null) {
            tab = state.getInt("tab");
            month = YearMonth.parse(state.getString("month"));
            if (state.getSerializable("query") instanceof TransactionFilter)
                query=(TransactionFilter)state.getSerializable("query");
            savedPosition=state.getInt("first");
            savedTop=state.getInt("offset");
            search = state.getString("search","");
            reportIncome = state.getBoolean("reportIncome");
        }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab",tab);
        state.putString("month",month.toString());
        state.putSerializable("query",query);
        rememberPosition();
        state.putInt("first",savedPosition);
        state.putInt("offset",savedTop);
        state.putString("search",search);
        state.putBoolean("reportIncome",reportIncome);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume() { super.onResume(); if (!isFinishing()) showPage(false); }

    private void select(int next) {
        tab = next;
        query=new TransactionFilter();
        search = "";
        showPage(true);
    }
    private void rememberPosition() {
        if (list!=null && list.getChildCount()>0) {
            savedPosition=list.getFirstVisiblePosition();
            savedTop=list.getChildAt(0).getTop()-list.getPaddingTop();
        }
    }
    private void releaseTimeline() {
        if (list!=null) list.setAdapter(null);
        if (timeline!=null) timeline.close();
        timeline=null;
        list=null;
    }
    @Override protected void onDestroy() { releaseTimeline(); super.onDestroy(); }

    private void showPage(boolean top) {
        if (!top) rememberPosition();
        else { savedPosition=0; savedTop=0; }
        releaseTimeline();
        int y = top || scroll == null ? 0 : scroll.getScrollY();
        root.removeAllViews();
        back.setEnabled(tab != 0);
        wallets = db.wallets();
        balance = 0;
        for (Ledger.Wallet w : wallets) balance += w.balance;
        if (tab==1) {
            scroll=null;
            header();
            ledger();
            navigation();
            return;
        }
        entries = db.month(month);
        summary = new Summary(entries);
        header();
        content = column();
        scroll = scroller(content);
        content.setPadding(dp(16),dp(4),dp(16),dp(24));
        switch (tab) {
            case 0: overview(); break;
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
        add(when,text(tab==1?query.period():"Tháng " + month.getMonthValue() + "/" + month.getYear(),14,INK,true),WRAP,WRAP);
        add(when,icon("down",MUTED,16),20,30);
        click(when,this::selectMonth);
    }

    private void selectMonth() {
        LinearLayout box = column();
        pad(box,18,12);
        YearMonth current=tab==1 && query.from!=null?YearMonth.from(query.from):month;
        int[] year = {current.getYear()};
        LinearLayout head = add(box,row(),FILL,48);
        TextView value = text(String.valueOf(year[0]),19,INK,true);
        value.setGravity(Gravity.CENTER);
        LinearLayout grid = column();
        AlertDialog.Builder chooser = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("Tháng này",(d,i)->setPeriod(YearMonth.now()))
                .setNegativeButton("Đóng",null);
        if (tab==1) chooser.setNeutralButton("Tất cả thời gian",(d,i)->setPeriod(null));
        AlertDialog dialog=chooser.create();
        Runnable bind = ()->{
            value.setText(String.valueOf(year[0]));
            grid.removeAllViews();
            for (int r=0;r<4;r++) {
                LinearLayout cells = add(grid,row(),FILL,56);
                for (int i=1;i<=3;i++) {
                    YearMonth option = YearMonth.of(year[0],r*3+i);
                    TextView v = expand(cells,button("Thg " + option.getMonthValue(),current.equals(option) && (tab!=1 || query.from!=null)?MINT:WHITE,GREEN,()->{
                        dialog.dismiss();
                        setPeriod(option);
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

    private void setPeriod(YearMonth selected) {
        if (tab==1) query.month(selected);
        else month=selected;
        showPage(true);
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
                    if (tab==1 && query.to!=null && query.to.isBefore(LocalDate.now())) e.date=query.to;
                    else if (tab!=1 && !month.equals(YearMonth.now()) && tab!=3) e.date=month.atEndOfMonth();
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
        add(first,text("Số dư hiện tại",15,0xffd7faf1,true),WRAP,WRAP);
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
        if (!summary.debt.isEmpty()) debtLink();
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
        add(diff,text("Thu nhập trừ chi tiêu",14,MUTED,false),WRAP,WRAP);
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
        TextView detail = add(body,text((date?dateLabel(e.date):db.path(e.category)) + " · " + EntryTimeline.route(wallets,e),12,MUTED,false),FILL,WRAP);
        detail.setMaxLines(2);
        gap(row,6);
        TextView value = add(row,fit(text(EntryTimeline.value(e),15,EntryTimeline.color(this,e),true),15),WRAP,32);
        value.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*.36));
        click(row,()->edit(e));
    }

    private void ledger() {
        LinearLayout actions=add(root,row(),FILL,WRAP);
        pad(actions,14,2);
        HorizontalScrollView strip=expand(actions,new HorizontalScrollView(this));
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout filters=row();
        strip.addView(filters);
        String[] options={"Tất cả","Thu","Chi","Vay nợ","Chuyển ví","Thu chi"};
        int count=query.kind==TransactionFilter.ORDINARY?6:5;
        for (int i=0;i<count;i++) {
            int selected=i;
            TextView chip=add(filters,button(options[i],query.kind==i?GREEN:WHITE,query.kind==i?WHITE:MUTED,()->{
                query.kind=selected;
                query.category="";
                showPage(true);
            }),WRAP,WRAP);
            chip.setMinWidth(dp(48));
            chip.setTextSize(14);
            pad(chip,9,8);
            chip.setSelected(query.kind==i);
            if(query.kind==i) strip.post(()->strip.scrollTo(Math.max(0,chip.getRight()-strip.getWidth()+dp(4)),0));
            gap(filters,6);
        }
        gap(actions,6);
        Glyph searchButton=add(actions,disk("search",GREEN,WHITE,21),46,46);
        searchButton.setContentDescription("Tìm giao dịch");
        click(searchButton,this::searchDialog);
        String scope=query.scope(db);
        if (!scope.isEmpty() || !search.isEmpty()) {
            LinearLayout labels=add(root,column(),FILL,WRAP);
            pad(labels,14,3);
            if(!scope.isEmpty()) add(labels,button(scope+"   ×",MINT,GREEN,()->{
                query.category="";query.wallet=0;showPage(true);
            }),FILL,WRAP);
            if(!search.isEmpty()) add(labels,button("Tìm “"+search+"”   ×",MINT,GREEN,()->{
                search="";showPage(true);
            }),FILL,WRAP);
        }
        timeline=new EntryTimeline(this,wallets,query,search);
        if(timeline.getCount()==0) {
            LinearLayout empty=expand(root,column());
            pad(empty,20,28);
            heading(empty,"Không có giao dịch");
            gap(empty,8);
            label(empty,"Thử đổi bộ lọc hoặc nhấn + để ghi giao dịch mới.");
            gap(empty,16);
            add(empty,button("Xem tất cả giao dịch",WHITE,BLUE,()->select(1)),FILL,WRAP);
            return;
        }
        list=expand(root,new ListView(this));
        list.setDivider(new android.graphics.drawable.ColorDrawable(BG));
        list.setDividerHeight(dp(4));
        list.setPadding(dp(14),0,dp(14),dp(12));
        list.setClipToPadding(false);
        list.setAdapter(timeline);
        list.setOnItemClickListener((parent,v,position,id)->edit(timeline.getItem(position)));
        list.setSelectionFromTop(Math.min(savedPosition,timeline.getCount()-1),savedTop);
    }

    private void openReportItems(Category c,int kind) {
        tab=1;
        query=new TransactionFilter();
        query.month(month);
        query.kind=kind;
        query.category=c==null?"":c.name();
        // Income and spending show each child on its own line. Debt rows are group totals.
        query.includeChildren=kind==TransactionFilter.DEBT;
        search="";
        showPage(true);
    }

    private void debtLink() {
        LinearLayout box=card(content);
        pad(box,14,11);
        section(box,"Vay nợ trong tháng","Chi tiết",()->openReportItems(null,TransactionFilter.DEBT));
        long incoming=summary.usedBy(Category.BORROW)+summary.usedBy(Category.COLLECT);
        long outgoing=summary.usedBy(Category.LEND)+summary.usedBy(Category.REPAY);
        label(box,"Vào "+Money.format(incoming)+"   ·   Ra "+Money.format(outgoing));
        gap(content,14);
    }

    private void debtReport() {
        long[] balances=db.outstanding(month.atEndOfMonth());
        if (summary.debt.isEmpty() && balances[0]==0 && balances[1]==0) return;
        LinearLayout box=card(content);
        section(box,"Vay nợ trong tháng","Xem sổ",()->openReportItems(null,TransactionFilter.DEBT));
        for(Category c:new Category[]{Category.BORROW,Category.REPAY,Category.LEND,Category.COLLECT}) {
            long amount=summary.usedBy(c);
            if (amount==0) continue;
            LinearLayout row=add(box,row(),FILL,48);
            expand(row,text(db.resolve(c.name()).title,15,INK,true));
            add(row,text(Money.format(amount),15,BLUE,true),WRAP,WRAP);
            add(row,icon("next",MUTED,16),20,30);
            click(row,()->openReportItems(c,TransactionFilter.DEBT));
        }
        line(box);
        gap(box,12);
        label(box,"Lũy kế đến cuối tháng theo các khoản gốc đã ghi");
        gap(box,5);
        add(box,text("Còn nợ   "+Money.format(balances[0]),16,INK,true),FILL,WRAP);
        add(box,text("Cần thu   "+Money.format(balances[1]),16,INK,true),FILL,WRAP);
        gap(box,8);
        label(box,"Tiền gốc không tính vào thu chi. Ghi tiền lãi đã trả ở Chi khác › Lãi vay.");
        gap(content,14);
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
        sorted.sort((a,b)->Long.compare(summary.direct(b),summary.direct(a)));
        for (Category cat : sorted) {
            if (cat.income() != reportIncome) continue;
            long amount = summary.direct(cat);
            LinearLayout row = add(box,row(),FILL,WRAP);
            row.setMinimumHeight(dp(60));
            pad(row,0,6);
            add(row,categoryIcon(cat),40,40);
            gap(row,10);
            LinearLayout detail = expand(row,column());
            add(detail,text(db.path(cat),15,INK,true),FILL,WRAP);
            add(detail,text(String.format(VI,"%.1f%%",100.0*amount/total),13,MUTED,false),FILL,WRAP);
            add(row,text(Money.format(amount),15,INK,true),WRAP,WRAP);
            click(row,()->openReportItems(cat,cat.income()?TransactionFilter.INCOME:TransactionFilter.EXPENSE));
        }
        gap(content,14);
        debtReport();
        budget();
    }

    private void walletsPage() {
        balancePanel();
        gap(content,14);
        LinearLayout box=card(content);
        add(box,button("⇄   Chuyển giữa các ví",GREEN,WHITE,()->open(TransferActivity.class)),FILL,WRAP);
        gap(box,16);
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
        new AlertDialog.Builder(this).setTitle("Tìm giao dịch").setView(term)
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
