package com.example.ongtre;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.ArrayList;

public class EntryActivity extends Screen {
    private Entry entry;
    private EditText amount, note;
    private TextView expenseTab, incomeTab, dateValue, walletValue, categoryValue;
    private LinearLayout categoryRow;
    private List<Ledger.Wallet> wallets;
    private String templateId;
    private EditText templateName;

    @Override void onReady(Bundle state) {
        entry = (Entry) (state == null ? getIntent().getSerializableExtra("entry") : state.getSerializable("entry"));
        if (entry == null) entry = new Entry();
        wallets = db.wallets();
        templateId=getIntent().getStringExtra("template");
        LinearLayout bar = bar(templateId!=null?"Ghi chép mẫu":entry.id == 0 ? "Thêm giao dịch" : "Sửa giao dịch");
        if (entry.id != 0) add(bar,action("trash","Xóa giao dịch",this::delete),48,48);
        LinearLayout content = column();
        scroller(content);
        if(templateId!=null) {
            LinearLayout panel=card(content);
            templateName=field(panel,"Tên mẫu",state==null?getIntent().getStringExtra("name"):state.getString("name"),55);
            gap(content,12);
        }
        LinearLayout tabs = add(content,row(),FILL,WRAP);
        tabs.setBackground(rounded(WHITE,17));
        pad(tabs,5,5);
        expenseTab = expand(tabs,button("Khoản chi",WHITE,RED,()->changeType(false)));
        incomeTab = expand(tabs,button("Khoản thu",WHITE,GREEN,()->changeType(true)));
        gap(content,14);
        LinearLayout money = card(content);
        label(money,"Số tiền");
        LinearLayout value = add(money,row(),FILL,WRAP);
        amount = expand(value,input("0", 24));
        amount.setTextSize(29);
        amount.setBackground(null);
        pad(amount,0,6);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        amount.setText(state == null ? (entry.amount == 0 ? "" : String.valueOf(entry.amount)) : state.getString("amount"));
        add(value,text("VND",16,MUTED,true),WRAP,WRAP);
        gap(content,14);
        LinearLayout form = card(content);
        pad(form,16,5);
        categoryRow = add(form,row(),FILL,64);
        categoryValue = fieldRow(categoryRow,"Hạng mục","dots",this::categories);
        line(form);
        walletValue = fieldRow(add(form,row(),FILL,64),"Ví","wallet",this::selectWallet);
        line(form);
        if(templateId==null) {
            dateValue = fieldRow(add(form,row(),FILL,64),"Ngày","calendar",this::date);
            line(form);
        }
        gap(form,12);
        note = add(form,input("Ghi chú giao dịch",300),FILL,WRAP);
        note.setText(state == null ? entry.note : state.getString("note"));
        note.setImeOptions(EditorInfo.IME_ACTION_DONE);
        gap(form,10);
        gap(content,16);
        if(templateId!=null) {
            label(content,"Dùng mẫu sẽ tạo bản nháp cho ngày hiện tại. Lưu mẫu không thay đổi số dư.");
        } else if ("Thủ công".equals(entry.source) && entry.id == 0) {
            shortcuts(content);
            gap(content,10);
            add(content,button("Dùng ghi chép mẫu",MINT,GREEN,()->startActivity(new Intent(this,ToolsActivity.class)
                    .putExtra("kind",Book.TEMPLATE).putExtra("title","Ghi chép mẫu"))),FILL,WRAP);
        } else {
            TextView origin = label(content,"Nguồn ghi chép  ·  " + entry.source);
            origin.setGravity(Gravity.CENTER);
        }
        LinearLayout footer = add(root,column(),FILL,WRAP);
        pad(footer,16,12);
        add(footer,button(templateId!=null?"Lưu mẫu":entry.id == 0 ? "Lưu giao dịch" : "Lưu thay đổi",GREEN,WHITE,this::save),FILL,54);
        refresh();
    }

    private TextView fieldRow(LinearLayout row, String label, String icon, Runnable onClick) {
        add(row,icon(icon,GREEN,21),32,38);
        add(row,text(label,15,MUTED,false),WRAP,WRAP);
        gap(row,8);
        TextView value = expand(row,fit(text("",16,INK,true),16));
        value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        add(row,icon("next",MUTED,18),22,36);
        click(row,onClick);
        return value;
    }
    private void changeType(boolean income) {
        if (entry.category.income() != income) entry.category = db.resolve(income ? "SALARY" : "FOOD");
        refresh();
    }
    private void refresh() {
        boolean income = entry.category.income();
        amount.setTextColor(income ? GREEN : RED);
        expenseTab.setBackground(rounded(income ? WHITE : PINK,13));
        expenseTab.setTextColor(income ? MUTED : RED);
        incomeTab.setBackground(rounded(income ? MINT : WHITE,13));
        incomeTab.setTextColor(income ? GREEN : MUTED);
        categoryValue.setText(entry.category.title);
        categoryRow.removeViewAt(0);
        categoryRow.addView(icon(entry.category.icon,entry.category.color,21),0,new LinearLayout.LayoutParams(dp(32),dp(38)));
        walletValue.setText(Ledger.name(wallets,entry.wallet));
        if(dateValue!=null) dateValue.setText(entry.date.format(FULL_DATE));
    }
    private void categories() {
        ArrayList<Category> choices = new ArrayList<>();
        for (Category c : db.categories()) if (c.income() == entry.category.income()) choices.add(c);
        String[] titles = new String[choices.size()];
        for (int i=0; i<titles.length; i++) titles[i] = choices.get(i).title;
        new AlertDialog.Builder(this).setTitle("Chọn hạng mục")
                .setSingleChoiceItems(titles,choices.indexOf(entry.category),(dialog,i)->{
                    entry.category = choices.get(i);
                    dialog.dismiss();
                    refresh();
                }).show();
    }
    private void selectWallet() {
        String[] titles = new String[wallets.size()];
        int active = 0;
        for (int i=0; i<titles.length; i++) {
            Ledger.Wallet w = wallets.get(i);
            titles[i] = w.name;
            if (w.id == entry.wallet) active = i;
        }
        new AlertDialog.Builder(this).setTitle("Chọn ví").setSingleChoiceItems(titles,active,(dialog,i)->{
            entry.wallet = wallets.get(i).id;
            dialog.dismiss();
            refresh();
        }).show();
    }
    private void date() {
        LocalDate d = entry.date;
        DatePickerDialog dialog = new DatePickerDialog(this,(picker,y,m,day)->{
            entry.date = LocalDate.of(y,m+1,day);
            refresh();
        },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.getDatePicker().setMinDate(LocalDate.of(1900,1,1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        dialog.show();
    }
    private void save() {
        if (isFinishing()) return;
        entry.amount = Money.read(amount.getText().toString());
        if (entry.amount == 0) {
            amount.setError("Nhập số nguyên từ 1 đến 999.999.999.999 ₫");
            amount.requestFocus();
            return;
        }
        entry.note = note.getText().toString().trim();
        if(templateId!=null) {
            String name=templateName.getText().toString().trim();
            if(name.isEmpty()) {templateName.setError("Nhập tên mẫu");return;}
            Book b=new Book(Book.TEMPLATE,name);
            if(!templateId.isEmpty()) b.id=templateId;
            b.amount=entry.amount;
            b.note=entry.note;
            b.category=entry.category.name();
            b.wallet=entry.wallet;
            db.put(b);
            toast("Đã lưu mẫu");
            finish();
            return;
        }
        db.save(entry);
        setResult(RESULT_OK,new Intent().putExtra("id",entry.id));
        toast("Đã lưu giao dịch");
        finish();
    }
    private void delete() {
        new AlertDialog.Builder(this).setTitle("Xóa giao dịch?")
                .setMessage(entry.title() + "  ·  " + Money.format(entry.amount))
                .setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,i)->{
                    db.delete(entry.id);
                    setResult(RESULT_OK,new Intent().putExtra("id",entry.id));
                    toast("Đã xóa giao dịch");
                    finish();
                }).show();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putSerializable("entry",entry);
        out.putString("amount",amount.getText().toString());
        out.putString("note",note.getText().toString());
        if(templateName!=null) out.putString("name",templateName.getText().toString());
        super.onSaveInstanceState(out);
    }
}
