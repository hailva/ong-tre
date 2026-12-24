package com.example.ongtre;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CategoryActivity extends Screen {
    private static final String[] TITLES = {"Chi tiền","Thu tiền","Vay nợ"};
    private final Set<String> pins = new LinkedHashSet<>();
    private final TextView[] tabs = new TextView[3];
    private final View[] indicators = new View[3];
    private LinearLayout content;
    private ScrollView scroll;
    private TextView title, mode, pinCount;
    private EditText search;
    private boolean managing, pinning, standalone, expenseOnly;
    private java.util.Map<String,Long> debtTotals;
    private String selected;
    private int tab;

    static Intent favorites(Screen screen,int tab) {
        return new Intent(screen,CategoryActivity.class).putExtra("favorites",true).putExtra("tab",tab);
    }

    @Override void onReady(Bundle state) {
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        expenseOnly = getIntent().getBooleanExtra("expenseOnly",false);
        standalone = getIntent().getBooleanExtra("manage",false);
        pinning = getIntent().getBooleanExtra("favorites",false);
        managing = state == null ? standalone : state.getBoolean("manage");
        tab = state == null ? getIntent().getIntExtra("tab",0) : state.getInt("tab");
        selected = getIntent().getStringExtra("selected");
        LinearLayout head = bar("");
        head.setBackgroundColor(WHITE);
        title = (TextView)head.getChildAt(1);
        title.setGravity(Gravity.CENTER);
        title.setTextSize(18);
        mode = add(head,button("",WHITE,BLUE,this::changeMode),WRAP,WRAP);
        if (pinning) {
            if (state == null) for (Category c : db.catalog().favorites(tab)) pins.add(c.name());
            else pins.addAll(state.getStringArrayList("pins"));
            LinearLayout options = add(root,row(),FILL,WRAP);
            pad(options,16,0);
            options.setBackgroundColor(WHITE);
            pinCount = expand(options,text("",15,MUTED,true));
            add(options,button("Tự động",WHITE,BLUE,()->{
                db.catalog().automatic(tab);
                finish();
            }),WRAP,WRAP);
        } else {
            LinearLayout strip = add(root,row(),FILL,WRAP);
            strip.setBackgroundColor(WHITE);
            for (int i=0;i<TITLES.length;i++) {
                if (expenseOnly && i == Category.INCOME) continue;
                int index = i;
                LinearLayout slot = expand(strip,column());
                tabs[i] = add(slot,button(TITLES[i],WHITE,INK,()->switchTab(index)),FILL,WRAP);
                pad(tabs[i],2,8);
                indicators[i] = add(slot,new View(this),FILL,2);
            }
        }
        LinearLayout top = add(root,column(),FILL,WRAP);
        top.setBackgroundColor(WHITE);
        pad(top,16,12);
        LinearLayout box = add(top,row(),FILL,WRAP);
        android.graphics.drawable.GradientDrawable outline = rounded(WHITE,14);
        outline.setStroke(dp(1),LINE);
        box.setBackground(outline);
        pad(box,9,0);
        add(box,icon("search",MUTED,20),26,44);
        search = expand(box,input("Tìm theo tên hạng mục",64));
        search.setBackground(null);
        pad(search,8,8);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        if (state != null) search.setText(state.getString("query",""));
        TextView clear = add(box,button("×",WHITE,MUTED,()->search.setText("")),40,WRAP);
        clear.setTextSize(22);
        pad(clear,0,0);
        clear.setContentDescription("Xóa từ khóa");
        clear.setVisibility(search.length()==0 ? View.GONE : View.VISIBLE);
        content = column();
        scroll = scroller(content);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable value) {
                clear.setVisibility(value.length()==0 ? View.GONE : View.VISIBLE);
                scroll.scrollTo(0,0);
                render();
            }
        });
        if (state != null) scroll.post(()->scroll.scrollTo(0,state.getInt("scroll")));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (search != null) {
            out.putInt("tab",tab);
            out.putBoolean("manage",managing);
            out.putString("query",search.getText().toString());
            out.putInt("scroll",scroll.getScrollY());
            out.putStringArrayList("pins",new ArrayList<>(pins));
        }
        super.onSaveInstanceState(out);
    }

    @Override protected void onResume() {
        super.onResume();
        debtTotals = null;
        if (!isFinishing()) render();
    }

    private void switchTab(int index) {
        tab = index;
        scroll.scrollTo(0,0);
        if (search.length()>0) search.setText("");
        else render();
    }

    private void changeMode() {
        if (pinning) {
            db.catalog().pin(tab,pins);
            finish();
        } else if (standalone) finish();
        else {
            managing = !managing;
            render();
        }
    }

    private boolean marked(Category c) {
        return pinning ? pins.contains(c.name()) : c.name().equals(selected);
    }

    private void choose(Category c) {
        if (managing) {
            editCategory(c,c.child() ? db.resolve(c.parentId) : null);
        } else if (pinning) {
            if (!pins.remove(c.name())) {
                if (pins.size() >= CategoryCatalog.MAX_FAVORITES) {
                    toast("Bỏ chọn một mục trước khi thêm mục mới");
                    return;
                }
                pins.add(c.name());
            }
            render();
        } else {
            setResult(RESULT_OK,new Intent().putExtra("category",c.name()));
            finish();
        }
    }

    private void render() {
        title.setText(pinning ? "Chọn mục hay dùng" : managing ? "Sửa hạng mục" : "Chọn hạng mục");
        mode.setText(pinning ? "Lưu" : managing ? "Xong" : "Sửa");
        if (pinning) pinCount.setText(TITLES[tab]+"  ·  "+pins.size()+" / "+CategoryCatalog.MAX_FAVORITES);
        else for (int i=0;i<tabs.length;i++) {
            if (tabs[i] == null) continue;
            tabs[i].setTextColor(i==tab ? BLUE : INK);
            tabs[i].setSelected(i==tab);
            indicators[i].setBackgroundColor(i==tab ? BLUE : WHITE);
        }
        content.removeAllViews();
        String query = CategoryCatalog.normalize(search.getText().toString());
        List<Category> items = db.catalog().list(tab,false);
        if (tab == Category.DEBT && debtTotals == null) debtTotals = db.debtTotals();
        if (managing) {
            LinearLayout actions = add(content,row(),FILL,WRAP);
            if (tab != Category.DEBT) expand(actions,button("＋ Thêm nhóm",WHITE,BLUE,()->editCategory(null,null)));
            List<Category> archived = db.catalog().list(tab,true);
            if (!archived.isEmpty()) {
                gap(actions,8);
                expand(actions,button("Đã xóa ("+archived.size()+")",WHITE,BLUE,()->recover(archived)));
            }
            gap(content,8);
            label(content,"Chạm vào hạng mục để đổi tên, đổi biểu tượng hoặc xóa. Dấu cộng thêm mục con vào nhóm.");
            gap(content,12);
        } else if (!pinning && query.isEmpty() && tab == Category.EXPENSE) {
            frequent();
        }
        int count = 0;
        for (Category group : items) {
            if (group.child() || (expenseOnly && group.income())) continue;
            boolean matches = CategoryCatalog.normalize(group.title).contains(query);
            List<Category> children = new ArrayList<>();
            for (Category child : items) if (child.parentId.equals(group.name()) &&
                    (matches || CategoryCatalog.normalize(db.path(child)).contains(query))) children.add(child);
            if (!matches && children.isEmpty()) continue;
            groupCard(group,children);
            count++;
        }
        if (count == 0) {
            TextView empty = label(card(content),"Không tìm thấy hạng mục trong "+TITLES[tab].toLowerCase(VI)+".");
            empty.setGravity(Gravity.CENTER);
        }
    }

    private void frequent() {
        List<Category> favorites = db.catalog().favorites(tab);
        LinearLayout box = card(content);
        pad(box,10,5);
        LinearLayout head = add(box,row(),FILL,WRAP);
        pad(head,5,0);
        expand(head,text("Hay dùng",15,MUTED,true));
        add(head,button("Tùy chỉnh",WHITE,BLUE,()->startActivity(favorites(this,tab))),WRAP,WRAP);
        if (!favorites.isEmpty()) {
            HorizontalScrollView strip = add(box,new HorizontalScrollView(this),FILL,WRAP);
            strip.setHorizontalScrollBarEnabled(false);
            LinearLayout tiles = row();
            tiles.setGravity(Gravity.TOP);
            strip.addView(tiles);
            android.content.res.Configuration config = getResources().getConfiguration();
            int width = Math.max(70,(config.screenWidthDp-52)/CategoryViews.columns(config));
            for (Category c : favorites) add(tiles,CategoryViews.tile(this,c,marked(c),false,()->choose(c)),width,WRAP);
        }
        gap(content,12);
    }

    private void groupCard(Category group,List<Category> children) {
        LinearLayout box = card(content);
        pad(box,9,7);
        LinearLayout head = add(box,row(),FILL,WRAP);
        LinearLayout pick = expand(head,row());
        pad(pick,6,5);
        add(pick,categoryIcon(group),40,40);
        gap(pick,11);
        expand(pick,text(group.title,17,BLUE,true));
        if (marked(group)) add(pick,icon("check",BLUE,21),28,38);
        else if (managing) add(pick,icon("edit",MUTED,18),28,38);
        pick.setSelected(marked(group));
        pick.setContentDescription((managing ? "Chỉnh sửa " : "")+group.title);
        click(pick,()->choose(group));
        if (!pinning) add(head,action("plus","Thêm mục con vào "+group.title,()->editCategory(null,group)),46,48);
        if (!children.isEmpty()) {
            gap(box,5);
            if (tab == Category.DEBT) {
                for (Category c : children) debtRow(box,c);
            } else CategoryViews.grid(this,box,children,this::marked,managing,this::choose,null);
        }
        gap(content,11);
    }

    private void debtRow(LinearLayout box,Category c) {
        line(box);
        LinearLayout item = add(box,row(),FILL,WRAP);
        pad(item,12,10);
        add(item,categoryIcon(c),36,36);
        gap(item,10);
        expand(item,text(c.title,15,INK,true));
        gap(item,6);
        if (debtTotals.containsKey(c.name())) {
            LinearLayout total = add(item,column(),WRAP,WRAP);
            total.setGravity(Gravity.END);
            add(total,text("Tổng đã ghi",11,MUTED,false),WRAP,WRAP);
            add(total,text(Money.format(debtTotals.get(c.name())),14,c.income()?GREEN:RED,true),WRAP,WRAP);
        }
        if (marked(c) || managing) add(item,icon(managing ? "edit" : "check",BLUE,18),26,32);
        item.setSelected(marked(c));
        click(item,()->choose(c));
    }

    private void editCategory(Category original,Category parent) {
        CategoryEditor.show(this,tab,original,parent,saved->{
            if (!managing && saved != null) choose(saved);
            else if (search.length()>0) search.setText("");
            else render();
        });
    }

    private void recover(List<Category> archived) {
        String[] names = new String[archived.size()];
        for (int i=0;i<names.length;i++) names[i]=db.path(archived.get(i));
        new AlertDialog.Builder(this).setTitle("Chọn mục để khôi phục").setItems(names,(dialog,index)->{
            Category c = archived.get(index);
            try {
                db.catalog().archive(c,false);
                search.setText("");
                toast("Đã khôi phục "+c.title);
            } catch (IllegalArgumentException e) { toast(e.getMessage()); }
        }).setNegativeButton("Đóng",null).show();
    }
}
