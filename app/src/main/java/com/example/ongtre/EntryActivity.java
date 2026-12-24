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
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public class EntryActivity extends Screen {
    private Entry entry;
    private EditText amount, note;
    private TextView expenseTab, incomeTab, debtTab, dateValue, walletValue;
    private LinearLayout categoryPanel;
    private boolean picked, collapsed;
    private final ActivityResultLauncher<Intent> picker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),result->{
                if (result.getResultCode() != RESULT_OK || result.getData() == null || isFinishing()) return;
                Category c = db.resolve(result.getData().getStringExtra("category"));
                if (c != null && !c.archived) selectCategory(c);
            });
    private List<Ledger.Wallet> wallets;
    private String templateId;
    private EditText templateName;

    @Override void onReady(Bundle state) {
        entry = (Entry) (state == null ? getIntent().getSerializableExtra("entry") : state.getSerializable("entry"));
        if (entry == null) entry = new Entry();
        picked = state == null ? entry.id != 0 || entry.amount != 0 || !entry.category.equals(Category.FOOD)
                : state.getBoolean("picked");
        collapsed = state != null && state.getBoolean("collapsed");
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
        expenseTab = expand(tabs,button("Chi tiền",WHITE,RED,()->changeType(false)));
        incomeTab = expand(tabs,button("Thu tiền",WHITE,GREEN,()->changeType(true)));
        debtTab = expand(tabs,button("Vay nợ",WHITE,BLUE,()->categories(Category.DEBT)));
        for (TextView t : new TextView[]{expenseTab,incomeTab,debtTab}) pad(t,2,8);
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
        categoryPanel = card(content);
        pad(categoryPanel,10,6);
        gap(content,14);
        LinearLayout form = card(content);
        pad(form,16,5);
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
    @Override protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        Category current = db.resolve(entry.category.name());
        if (current == null || (current.archived && entry.id == 0)) {
            picked = false;
            entry.category = db.resolve(entry.category.income() ? "SALARY" : "FOOD");
        } else entry.category = current;
        refresh();
    }

    private void changeType(boolean income) {
        if (entry.category.income() != income || entry.category.tab() == Category.DEBT) {
            entry.category = db.resolve(income ? "SALARY" : "FOOD");
            picked = false;
            refresh();
        }
    }

    private void selectCategory(Category c) {
        entry.category = c;
        picked = true;
        refresh();
    }

    private void refresh() {
        int tab = entry.category.tab();
        amount.setTextColor(entry.category.income() ? GREEN : RED);
        expenseTab.setBackground(rounded(tab == Category.EXPENSE ? PINK : WHITE,13));
        expenseTab.setTextColor(tab == Category.EXPENSE ? RED : MUTED);
        incomeTab.setBackground(rounded(tab == Category.INCOME ? MINT : WHITE,13));
        incomeTab.setTextColor(tab == Category.INCOME ? GREEN : MUTED);
        debtTab.setBackground(rounded(tab == Category.DEBT ? BG : WHITE,13));
        debtTab.setTextColor(tab == Category.DEBT ? BLUE : MUTED);
        showCategories(tab);
        walletValue.setText(Ledger.name(wallets,entry.wallet));
        if(dateValue!=null) dateValue.setText(entry.date.format(FULL_DATE));
    }

    private void showCategories(int tab) {
        categoryPanel.removeAllViews();
        LinearLayout header = add(categoryPanel,row(),FILL,WRAP);
        pad(header,4,9);
        header.setMinimumHeight(dp(60));
        if (picked) add(header,categoryIcon(entry.category),40,40);
        else add(header,disk("plus",MUTED,BG,21),40,40);
        gap(header,10);
        LinearLayout chosen = expand(header,column());
        if (picked && entry.category.child()) {
            add(chosen,text(db.resolve(entry.category.parentId).title,12,MUTED,false),FILL,WRAP);
            gap(chosen,2);
        }
        add(chosen,text(picked ? entry.category.title : "Chọn hạng mục",16,picked ? INK : MUTED,picked),FILL,WRAP);
        if (picked && (tab == Category.DEBT || entry.category.archived)) {
            String sign = entry.category.income() ? "Tiền vào" : "Tiền ra";
            add(chosen,text(entry.category.archived ? "Đã xóa khỏi danh sách" : sign,12,MUTED,false),FILL,WRAP);
        }
        gap(header,6);
        add(header,text("Tất cả",15,BLUE,true),WRAP,WRAP);
        add(header,icon("next",BLUE,19),22,36);
        click(header,()->categories(tab));
        line(categoryPanel);
        LinearLayout quick = add(categoryPanel,row(),FILL,44);
        pad(quick,5,0);
        add(quick,text("Hay dùng",14,MUTED,true),WRAP,WRAP);
        add(quick,icon("down",MUTED,15),28,30).setRotation(collapsed ? 0 : 180);
        click(quick,()->{ collapsed = !collapsed; showCategories(tab); });
        if (collapsed) return;
        LinearLayout edit = CategoryViews.extra(this,true,()->startActivity(CategoryActivity.favorites(this,tab)));
        edit.setContentDescription("Sửa mục hay dùng");
        CategoryViews.grid(this,categoryPanel,db.catalog().favorites(tab),
                c->picked && entry.category.equals(c),false,this::selectCategory,edit);
    }

    private void categories(int tab) {
        Intent intent = new Intent(this,CategoryActivity.class).putExtra("tab",tab);
        if (picked) intent.putExtra("selected",entry.category.name());
        picker.launch(intent);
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
        if (!picked) {
            toast("Hãy chọn hạng mục trước khi lưu");
            categories(entry.category.tab());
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
        Entry duplicate=db.duplicateReceipt(entry);
        if (duplicate != null) {
            String shop=duplicate.merchant.isEmpty() ? duplicate.title() : duplicate.merchant;
            new AlertDialog.Builder(this).setTitle("Hóa đơn có thể bị trùng")
                    .setMessage("Đã có giao dịch ngày "+duplicate.date.format(FULL_DATE)+" với số tiền "+
                            Money.format(duplicate.amount)+" trong ví "+Ledger.name(wallets,duplicate.wallet)+
                            ".\n\n"+shop+"\n\nBạn muốn lưu thêm một giao dịch riêng?")
                    .setNegativeButton("Quay lại",null).setPositiveButton("Vẫn lưu",(d,i)->commitEntry()).show();
            return;
        }
        commitEntry();
    }

    private void commitEntry() {
        if (isFinishing()) return;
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
        out.putBoolean("picked",picked);
        out.putBoolean("collapsed",collapsed);
        out.putSerializable("entry",entry);
        out.putString("amount",amount.getText().toString());
        out.putString("note",note.getText().toString());
        if(templateName!=null) out.putString("name",templateName.getText().toString());
        super.onSaveInstanceState(out);
    }
}
