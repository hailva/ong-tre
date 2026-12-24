package com.example.ongtre;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class TransferActivity extends Screen {
    private Entry entry;
    private List<Ledger.Wallet> wallets;
    private EditText amount, note;
    private TextView source, target, day;

    @Override void onReady(Bundle state) {
        entry=(Entry)(state==null?getIntent().getSerializableExtra("entry"):state.getSerializable("entry"));
        wallets=db.wallets();
        if (entry==null) {
            if (wallets.size()<2) { toast("Cần ít nhất hai ví để chuyển tiền"); finish(); return; }
            entry=new Entry();
            entry.category=Category.TRANSFER;
            entry.source="Chuyển ví";
            entry.wallet=wallets.get(0).id;
            entry.destination=wallets.get(1).id;
        }
        LinearLayout head=bar(entry.id==0?"Chuyển giữa các ví":"Sửa chuyển ví");
        if (entry.id!=0) add(head,action("trash","Xóa chuyển ví",()->confirm("Xóa chuyển ví?",
                "Số dư của cả hai ví sẽ được cập nhật.","Xóa",()->{db.delete(entry.id);finish();})),48,48);
        LinearLayout body=column();
        scroller(body);
        LinearLayout money=card(body);
        label(money,"Số tiền chuyển (VND)");
        amount=add(money,input("0",20),FILL,WRAP);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER);
        amount.setTextSize(26);
        amount.setTextColor(BLUE);
        amount.setBackground(null);
        pad(amount,0,6);
        amount.setText(state==null?(entry.amount>0?String.valueOf(entry.amount):""):state.getString("amount"));
        gap(body,14);
        LinearLayout panel=card(body);
        source=walletRow(panel,"Từ ví",true);
        gap(panel,5);
        TextView swap=add(panel,button("⇅   Đổi chiều",BG,BLUE,()->{
            long old=entry.wallet;entry.wallet=entry.destination;entry.destination=old;refresh();
        }),WRAP,WRAP);
        ((LinearLayout.LayoutParams)swap.getLayoutParams()).gravity=Gravity.CENTER_HORIZONTAL;
        gap(panel,5);
        target=walletRow(panel,"Đến ví",false);
        gap(body,14);
        LinearLayout meta=card(body);
        LinearLayout date=add(meta,row(),FILL,46);
        add(date,icon("calendar",GREEN,22),30,36);
        day=expand(date,text("",16,INK,true));
        add(date,icon("down",MUTED,18),30,36);
        click(date,this::pickDate);
        gap(meta,8);
        note=add(meta,input("Ghi chú chuyển tiền",300),FILL,WRAP);
        note.setText(state==null?entry.note:state.getString("note"));
        gap(body,15);
        label(body,"Chuyển ví chỉ thay đổi số dư từng ví. Tổng tiền, thu nhập, chi tiêu và hạn mức giữ nguyên.");
        LinearLayout actions=add(root,column(),FILL,WRAP);
        pad(actions,16,10);
        add(actions,button(entry.id==0?"Lưu chuyển ví":"Lưu thay đổi",GREEN,WHITE,this::save),FILL,54);
        refresh();
    }

    private TextView walletRow(LinearLayout parent,String title,boolean from) {
        label(parent,title);
        LinearLayout line=add(parent,row(),FILL,WRAP);
        line.setMinimumHeight(dp(52));
        add(line,icon("wallet",from?BLUE:GREEN,22),32,38);
        TextView name=expand(line,text("",15,INK,true));
        add(line,icon("down",MUTED,18),26,38);
        click(line,()->{
            List<Ledger.Wallet> choices=new ArrayList<>();
            List<String> names=new ArrayList<>();
            for (Ledger.Wallet w:wallets) {
                if (w.id==(from?entry.destination:entry.wallet)) continue;
                choices.add(w);
                names.add(w.name+"  ·  "+Money.format(w.balance));
            }
            new AlertDialog.Builder(this).setTitle(title).setItems(names.toArray(new String[0]),(d,i)->{
                if (from) entry.wallet=choices.get(i).id; else entry.destination=choices.get(i).id;
                refresh();
            }).show();
        });
        return name;
    }

    private void refresh() {
        for (Ledger.Wallet w:wallets) {
            if (w.id==entry.wallet) source.setText(w.name+"  ·  "+Money.format(w.balance));
            if (w.id==entry.destination) target.setText(w.name+"  ·  "+Money.format(w.balance));
        }
        day.setText(entry.date.format(FULL_DATE));
    }

    private void pickDate() {
        LocalDate d=entry.date;
        DatePickerDialog date=new DatePickerDialog(this,(picker,y,m,n)->{
            entry.date=LocalDate.of(y,m+1,n);refresh();
        },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
        date.getDatePicker().setMaxDate(System.currentTimeMillis());
        date.show();
    }

    private void save() {
        if (isFinishing()) return;
        entry.amount=Money.read(amount.getText().toString());
        if (entry.amount==0) { amount.setError("Nhập số tiền dương hợp lệ");return; }
        entry.note=note.getText().toString().trim();
        if (entry.wallet==entry.destination) { toast("Hãy chọn hai ví khác nhau");return; }
        Entry old=entry.id==0?null:db.find(entry.id);
        for (Ledger.Wallet w:db.wallets()) if(w.id==entry.wallet) {
            long available=w.balance;
            if(old!=null && old.wallet==w.id) available+=old.amount;
            if(old!=null && old.destination==w.id) available-=old.amount;
            if (entry.amount>available) {
                confirm("Ví chuyển sẽ bị âm","Sau khi ghi, số dư "+w.name+" là "+
                        Money.format(available-entry.amount)+". Bạn vẫn muốn lưu?","Vẫn lưu",this::commit);
                return;
            }
        }
        commit();
    }

    private void commit() {
        if (isFinishing()) return;
        db.save(entry);
        setResult(RESULT_OK,new Intent().putExtra("id",entry.id));
        toast("Đã ghi chuyển ví");
        finish();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (note!=null) {
            out.putSerializable("entry",entry);
            out.putString("amount",amount.getText().toString());
            out.putString("note",note.getText().toString());
        }
        super.onSaveInstanceState(out);
    }
}
