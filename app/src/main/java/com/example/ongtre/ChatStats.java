package com.example.ongtre;

import android.database.Cursor;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ChatStats {
    private static final Pattern DAY=Pattern.compile("\\b(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{4}|\\d{2}))?\\b");
    private static final Pattern MONTH=Pattern.compile("\\bthang\\s+(\\d{1,2})(?:\\s*(?:/|-|nam|\\s)\\s*(\\d{4}))?\\b");
    private static final Pattern YEAR=Pattern.compile("\\b(?:nam\\s+)?((?:19|20)\\d{2})\\b");
    final String answer;
    final TransactionFilter query;
    private ChatStats(String answer,TransactionFilter query) {
        this.answer=answer;
        this.query=query;
    }

    static boolean isQuestion(String input) {
        return words(input).matches(".* (bao nhieu|tong chi|tong thu|so du|may lan|thong ke|het may|bao nhieu tien|tong cong bao nhieu) .*");
    }
    private static String words(String input) { return FinanceTerms.words(input); }

    static void period(TransactionFilter f,String input,LocalDate today) {
        String plain=Interpreter.normalize(input);
        String text=words(input);
        Matcher month=MONTH.matcher(plain), year=YEAR.matcher(plain);
        if (text.contains(" tat ca thoi gian ") || text.contains(" tu truoc den nay ") || text.contains(" tu truoc toi gio ")) {
            f.month(null);
        } else if (text.contains(" hom nay ") || text.contains(" hom qua ") || text.contains(" hom kia ")
                || (!month.find(0) && DAY.matcher(plain).find())) {
            f.from=f.to=Interpreter.date(plain,today);
        } else if (text.contains(" tuan nay ") || text.contains(" tuan truoc ")) {
            f.from=today.minusDays(today.getDayOfWeek().getValue()-1L);
            if(text.contains(" tuan truoc ")) f.from=f.from.minusWeeks(1);
            f.to=f.from.plusDays(6);
        } else if (month.find(0)) {
            f.month(YearMonth.of(month.group(2)==null?today.getYear():Integer.parseInt(month.group(2)),
                    Integer.parseInt(month.group(1))));
        } else if (text.contains(" nam nay ") || text.contains(" nam truoc ") || year.find(0)) {
            int number=year.find(0)?Integer.parseInt(year.group(1)):today.getYear()-(text.contains(" nam truoc ")?1:0);
            f.from=LocalDate.of(number,1,1);
            f.to=f.from.plusYears(1).minusDays(1);
        } else f.month(YearMonth.from(today.minusMonths(text.contains(" thang truoc ")?1:0)));
    }

    static ChatStats answer(Ledger db,String input,LocalDate today) {
        TransactionFilter f=new TransactionFilter();
        List<Ledger.Wallet> wallets=db.wallets();
        String text=words(input);
        f.wallet=FinanceTerms.wallet(text,wallets);
        if (text.contains(" so du ")) {
            long balance=0;
            for (Ledger.Wallet w:wallets) if(f.wallet==0 || w.id==f.wallet) balance+=w.balance;
            String label=f.wallet==0?"Tổng số dư các ví":"Số dư "+Ledger.name(wallets,f.wallet);
            return new ChatStats(label+" hiện tại là "+Money.format(balance)+".",null);
        }
        try { period(f,input,today); }
        catch (DateTimeException invalid) { return new ChatStats("Ngày hoặc tháng chưa hợp lệ. Bạn thử nhập ngày/tháng/năm nhé.",null); }

        boolean spending=text.contains(" chi ") || text.contains(" tieu ");
        boolean earning=text.contains(" thu ") || text.contains(" thu nhap ");
        Category selected=null;
        boolean ambiguous=false;
        int best=0;
        for (Category c:db.catalog().allRecords()) {
            if (c.tab()!=Category.DEBT && spending!=earning && c.income()!=earning) continue;
            int score=FinanceTerms.match(text,c);
            if (score==0) continue;
            // An explicit parent disambiguates equally named children in two groups.
            if (c.child() && text.contains(words(db.resolve(c.parentId).title))) score+=100;
            if (score>best) {best=score;selected=c;ambiguous=false;}
            else if (score==best && selected!=null && !selected.equals(c)) ambiguous=true;
        }
        if (ambiguous) return new ChatStats("Có nhiều hạng mục phù hợp. Bạn ghi thêm tên nhóm hoặc hỏi từng mục nhé.",null);
        if (selected!=null) {
            f.category=selected.name();
            f.kind=selected.tab()==Category.DEBT?TransactionFilter.DEBT:
                    selected.income()?TransactionFilter.INCOME:TransactionFilter.EXPENSE;
        } else if (text.contains(" chuyen vi ")) f.kind=TransactionFilter.TRANSFER;
        else if (text.contains(" vay no ")) f.kind=TransactionFilter.DEBT;
        else f.kind=spending==earning?TransactionFilter.ORDINARY:spending?TransactionFilter.EXPENSE:TransactionFilter.INCOME;

        long total=0, income=0, expense=0;
        int count=0;
        try (Cursor rows=f.open(db)) {
            while(rows.moveToNext()) {
                long value=rows.getLong(2);
                total+=Math.abs(value);
                if (value>0) income+=value; else expense-=value;
                count++;
            }
        }
        String label=f.period();
        String scope=f.scope(db);
        if (!scope.isEmpty()) label+=" · "+scope;
        String result;
        if (f.kind==TransactionFilter.ORDINARY || (f.kind==TransactionFilter.DEBT && selected==null))
            result=(f.kind==TransactionFilter.DEBT?"Vay nợ · Tiền vào ":"Thu ")+Money.format(income)+
                    (f.kind==TransactionFilter.DEBT?", tiền ra ":", chi ")+Money.format(expense);
        else {
            String verb=f.kind==TransactionFilter.TRANSFER?"Đã chuyển":f.kind==TransactionFilter.DEBT?"Đã ghi":
                    f.kind==TransactionFilter.INCOME?"Đã thu":"Đã chi";
            result=verb+" "+Money.format(total);
        }
        if (selected==null && (f.kind==TransactionFilter.EXPENSE || f.kind==TransactionFilter.INCOME))
            label+=" · Tất cả hạng mục";
        return new ChatStats(label+"\n"+result+" · "+count+" giao dịch.",f);
    }
}
