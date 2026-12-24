package com.example.ongtre;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ToolsActivity extends Screen {
    private String kind;
    private LinearLayout content;
    private ScrollView scroll;
    private YearMonth month=YearMonth.now();
    private int page=40;

    @Override void onReady(Bundle state) {
        kind=getIntent().getStringExtra("kind");
        if(state!=null) month=YearMonth.parse(state.getString("month"));
        bar(getIntent().getStringExtra("title"));
        content=column();
        scroll=scroller(content);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("month",month.toString());
        super.onSaveInstanceState(out);
    }

    @Override protected void onResume() { super.onResume(); if (!isFinishing()) render(); }
    private void render() {
        int old=scroll.getScrollY();
        content.removeAllViews();
        switch(kind) {
            case Book.CATEGORY: categories(); break;
            case Book.TEMPLATE: templates(); break;
            case Book.LIMIT: limits(); break;
            case "history": history(); break;
        }
        gap(content,12);
        scroll.post(()->scroll.scrollTo(0,old));
    }

    private void history() {
        List<String[]> rows=db.history(page+1);
        if(rows.isEmpty()) {label(card(content),"Chưa có thao tác thêm, sửa hoặc xóa giao dịch.");return;}
        DateTimeFormatter time=DateTimeFormatter.ofPattern("dd/MM/yyyy  ·  HH:mm",VI);
        LinearLayout box=card(content);
        for(int i=0;i<Math.min(page,rows.size());i++) {
            String[] item=rows.get(i);
            if(i>0) {gap(box,14);line(box);gap(box,14);}
            long n=Long.parseLong(item[3]);
            String at=Instant.ofEpochMilli(Long.parseLong(item[1])).atZone(ZoneId.systemDefault()).format(time);
            if(item[0].equals("Đã ghi")) at=at.substring(0,10);
            label(box,at+"  ·  "+item[4]);
            gap(box,5);
            add(box,text(item[0]+"  ·  "+item[2],16,INK,true),FILL,WRAP);
            gap(box,4);
            add(box,text((n>0?"+":"")+Money.format(n),15,n>0?GREEN:RED,true),FILL,WRAP);
        }
        if(rows.size()>page) add(content,button("Xem thêm",MINT,GREEN,()->{page+=40;render();}),FILL,WRAP);
    }

    private Entry from(Book b) {
        Entry e=new Entry();
        e.source="Ghi chép mẫu";
        if(b!=null) {
            e.note=b.note; e.category=db.resolve(b.category); e.amount=b.amount; e.wallet=b.wallet;
        }
        return e;
    }
    private void editTemplate(Book b) {
        startActivity(new Intent(this,EntryActivity.class).putExtra("template",b==null?"":b.id)
                .putExtra("name",b==null?"":b.name).putExtra("entry",from(b)));
    }
    private void templates() {
        add(content,button("＋ Tạo mẫu",GREEN,WHITE,()->editTemplate(null)),FILL,WRAP);
        List<Book> templates=db.books(kind);
        if(templates.isEmpty()) {
            gap(content,14);
            label(card(content),"Lưu các khoản thường ghi như bữa sáng, tiền nhà hoặc lương. Khi dùng mẫu, bạn vẫn có thể chỉnh số tiền trước khi ghi sổ.");
        }
        for(Book b:templates) {
            gap(content,14);
            LinearLayout box=card(content);
            LinearLayout row=add(box,row(),FILL,WRAP);
            add(row,categoryIcon(db.resolve(b.category)),44,44);
            gap(row,10);
            expand(row,text(b.name,17,INK,true));
            add(row,action("edit","Sửa mẫu",()->editTemplate(b)),42,44);
            add(row,action("trash","Xóa mẫu",()->remove(b)),42,44);
            gap(box,10);
            label(box,db.resolve(b.category).title+"  ·  "+Money.format(b.amount)+"  ·  "+Ledger.name(db.wallets(),b.wallet));
            if(!b.note.isEmpty()) label(box,b.note);
            gap(box,12);
            add(box,button("Dùng mẫu",MINT,GREEN,()->edit(from(b))),FILL,WRAP);
        }
    }
    private void remove(Book b) {
        confirm("Xóa "+b.name+"?","Thao tác này không xóa các giao dịch đã ghi.","Xóa",()->{db.remove(b);render();});
    }

    private void categories() {
        for(boolean income:new boolean[]{false,true}) {
            LinearLayout box=card(content);
            LinearLayout head=add(box,row(),FILL,WRAP);
            expand(head,text(income?"Khoản thu":"Khoản chi",18,INK,true));
            add(head,button("＋ Thêm",MINT,GREEN,()->nameCategory(null,income)),WRAP,WRAP);
            gap(box,8);
            for(Category c:db.categories()) {
                if(c.income()!=income) continue;
                LinearLayout row=add(box,row(),FILL,60);
                add(row,categoryIcon(c),40,40); gap(row,10);
                expand(row,text(c.title,15,INK,true));
                add(row,action("edit","Đổi tên "+c.title,()->nameCategory(c,income)),44,44);
                if(Category.builtin(c.name())==null) {
                    add(row,action("trash","Xóa "+c.title,()->{
                        if(db.inUse(c)) {toast("Hạng mục đang dùng trong giao dịch, mẫu hoặc hạn mức.");return;}
                        Book b=new Book(kind,c.title); b.id=c.name(); remove(b);
                    }),44,44);
                }
            }
            gap(content,14);
        }
    }

    private void nameCategory(Category original,boolean income) {
        LinearLayout box=column();
        EditText name=field(box,"Tên hạng mục",original==null?"":original.title,32);
        form(original==null?"Thêm hạng mục":"Đổi tên hạng mục",box,()->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()) {name.setError("Hãy nhập tên");return false;}
            for(Category c:db.categories()) if(!c.equals(original) && c.title.equalsIgnoreCase(title)) {
                name.setError("Tên này đã có");return false;
            }
            Book b=new Book(kind,title); b.income=income;
            if(original!=null) b.id=original.name();
            db.put(b);
            render();
            return true;
        });
    }

    private void limits() {
        LinearLayout control=add(content,row(),FILL,WRAP);
        add(control,action("prev","Tháng trước",()->{month=month.minusMonths(1);render();}),48,48);
        TextView title=expand(control,text("Tháng "+month.getMonthValue()+"/"+month.getYear(),18,INK,true));
        title.setGravity(Gravity.CENTER);
        add(control,action("next","Tháng sau",()->{month=month.plusMonths(1);render();}),48,48);
        gap(content,12);
        Summary s=new Summary(db.month(month));
        limitRow(null,"Tổng chi trong tháng",s.spending,db.budget(month));
        for(Book b:db.books(kind)) {
            if(!month.toString().equals(b.date)) continue;
            Category c=db.resolve(b.category);
            limitRow(b,c.title,s.totals.getOrDefault(c,0L),b.amount);
        }
        add(content,button("＋ Hạn mức theo hạng mục",GREEN,WHITE,()->chooseLimit()),FILL,WRAP);
    }

    private void limitRow(Book b,String name,long used,long cap) {
        LinearLayout box=card(content);
        LinearLayout head=add(box,row(),FILL,WRAP);
        expand(head,text(name,16,INK,true));
        add(head,action("edit","Sửa hạn mức",()->editLimit(b,name,cap)),44,44);
        if(b!=null) add(head,action("trash","Xóa hạn mức",()->remove(b)),44,44);
        label(box,"Đã chi "+Money.format(used)+(cap==0?"":" / "+Money.format(cap)));
        gap(box,12);
        if(cap==0) add(box,button("Thiết lập",MINT,GREEN,()->editLimit(b,name,cap)),FILL,WRAP);
        else {
            int color=used>cap?RED:GREEN;
            meter(box,used,cap,color);gap(box,8);
            add(box,text((used>cap?"Vượt ":"Còn ")+Money.format(Math.abs(cap-used)),14,color,true),FILL,WRAP);
        }
        gap(content,14);
    }

    private void chooseLimit() {
        List<Category> choices=new ArrayList<>();
        List<String> names=new ArrayList<>();
        for(Category c:db.categories()) if(!c.income()) {choices.add(c);names.add(c.title);}
        new AlertDialog.Builder(this).setTitle("Hạng mục chi").setItems(names.toArray(new String[0]),(d,i)->{
            Category c=choices.get(i);
            Book b=new Book(Book.LIMIT,c.title);
            b.category=c.name(); b.date=month.toString();
            b.id="limit_"+b.date+"_"+b.category;
            for(Book current:db.books(kind)) if(b.id.equals(current.id)) {b=current;break;}
            editLimit(b,c.title,b.amount);
        }).show();
    }
    private void editLimit(Book b,String name,long cap) {
        LinearLayout box=column();
        EditText value=field(box,"Hạn mức (VND)",cap>0?String.valueOf(cap):"",15);
        value.setInputType(InputType.TYPE_CLASS_NUMBER);
        if(b==null) label(box,"Nhập 0 để bỏ hạn mức chung.");
        form(name,box,()->{
            String raw=value.getText().toString();
            long amount=Money.read(raw);
            if(amount==0 && (b!=null || !"0".equals(raw))) {value.setError("Nhập số tiền hợp lệ");return false;}
            if(b==null) db.setBudget(month,amount);
            else {b.amount=amount;db.put(b);}
            render();return true;
        });
    }
}
