package com.example.ongtre;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.TextViewCompat;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

abstract class Screen extends AppCompatActivity {
    int WHITE = 0xffffffff, BG = 0xfff1f5fc, INK = 0xff152d34, MUTED = 0xff62767d,
            GREEN = 0xff008467, MINT = 0xffe1f6ee, RED = 0xffdb4b54, PINK = 0xffffebec,
            LINE = 0xffe6eeed, BLUE = 0xff3265d7, LILAC = 0xfff0edff;
    static final int FILL = -1, WRAP = -2;
    static final Locale VI = new Locale("vi", "VN");
    static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", VI);
    LinearLayout root;
    Ledger db;
    private static final String SAVED_OWNER = "screen.owner";
    private Runnable stopObserving;
    int theme;
    android.content.SharedPreferences settings() { return getSharedPreferences("display", MODE_PRIVATE); }

    @Override protected final void onCreate(Bundle state) {
        theme=settings().getInt("theme",0);
        if(theme==1) {
            setTheme(R.style.Theme_OngTre_Dark);
            WHITE=0xff202c3b; BG=0xff111b28; INK=0xffeff5ff; MUTED=0xffb2c3d8;
            GREEN=0xff6bdfba; MINT=0xff143f3a; RED=0xffff929d; PINK=0xff502a3a;
            LINE=0xff364758; BLUE=0xff92bbff; LILAC=0xff3a3356;
        } else if(theme==2) {
            setTheme(R.style.Theme_OngTre_Winter);
            BG=0xfff7f3ed; GREEN=0xff00684f; MINT=0xffe1f2eb; RED=0xffbb2544;
            INK=0xff213733; BLUE=0xffb42843; LILAC=0xffffedd2;
        }
        db = Ledger.current(this);
        // Never restore drafts, view state or pending activity results into a different account.
        String owner = db == null ? "" : db.owner;
        boolean stale = state != null && !owner.equals(state.getString(SAVED_OWNER, ""));
        super.onCreate(stale ? null : state);
        if (db == null && !(this instanceof AccountActivity)) {
            showLogin();
            return;
        }
        if (stale && db != null) {
            restart();
            return;
        }
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        root = column();
        root.setBackgroundColor(BG);
        setContentView(root);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightStatusBars(theme!=1);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(theme!=1);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, i) -> {
            Insets in = i.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(in.left, in.top, in.right, in.bottom);
            return i;
        });
        onReady(stale ? null : state);
    }

    abstract void onReady(Bundle state);

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString(SAVED_OWNER, db == null ? "" : db.owner);
        super.onSaveInstanceState(state);
    }

    @Override protected void onStart() {
        super.onStart();
        checkSession();
        if (!isFinishing()) stopObserving = Cloud.observeAuth(this::checkSession);
    }

    @Override protected void onStop() {
        if (stopObserving != null) stopObserving.run();
        stopObserving = null;
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        checkSession();
        if (!isFinishing() && settings().getInt("theme",0)!=theme) recreate();
    }

    private void checkSession() {
        if (isFinishing() || isDestroyed()) return;
        String uid = Cloud.uid();
        if (db == null) {
            if (!uid.isEmpty()) onSignedIn();
        } else if (!db.owner.equals(uid)) {
            if (uid.isEmpty()) showLogin();
            else restart();
        }
    }

    void onSignedIn() { restart(); }

    void showLogin() {
        replaceTask(new Intent(this, AccountActivity.class).putExtra("login", true));
    }

    void restart() {
        replaceTask(new Intent(this, MainActivity.class));
    }

    private void replaceTask(Intent intent) {
        if (isFinishing() || isDestroyed()) return;
        if (root != null) root.setVisibility(View.INVISIBLE);
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    void confirm(String title,String detail,String apply,Runnable yes) {
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(title).setMessage(detail)
                .setNegativeButton("Hủy",null).setPositiveButton(apply,(d,i)->yes.run()).show();
    }

    void form(String title,LinearLayout body,java.util.function.BooleanSupplier save) {
        ScrollView pane = new ScrollView(this);
        pad(body,20,12);
        pane.addView(body);
        androidx.appcompat.app.AlertDialog dialog=new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(title).setView(pane).setPositiveButton("Lưu",null).setNegativeButton("Hủy",null).show();
        dialog.getButton(-1).setOnClickListener(v->{ if(save.getAsBoolean()) dialog.dismiss(); });
    }

    EditText field(LinearLayout parent,String title,String value,int max) {
        label(parent,title);
        gap(parent,5);
        EditText field=add(parent,input(title,max),FILL,WRAP);
        field.setText(value);
        gap(parent,11);
        return field;
    }

    void meter(LinearLayout parent,long current,long maximum,int color) {
        LinearLayout track=add(parent,row(),FILL,8);
        track.setBackground(rounded(LINE,8));
        track.setWeightSum(1);
        View fill=new View(this);
        fill.setBackground(rounded(color,8));
        float ratio=maximum>0 ? Math.max(0,Math.min(1,current/(float)maximum)) : 0;
        track.addView(fill,new LinearLayout.LayoutParams(0,FILL,ratio));
    }

    int dp(float d) { return Math.round(d * getResources().getDisplayMetrics().density); }
    int dim(int n) { return n < 0 ? n : dp(n); }
    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    <T extends View> T add(LinearLayout parent, T v, int w, int h) {
        parent.addView(v, new LinearLayout.LayoutParams(dim(w), dim(h)));
        return v;
    }
    <T extends View> T expand(LinearLayout parent, T v) {
        boolean row = parent.getOrientation() == LinearLayout.HORIZONTAL;
        parent.addView(v, new LinearLayout.LayoutParams(row ? 0 : FILL, row ? WRAP : 0, 1));
        return v;
    }
    void gap(LinearLayout parent, int size) { add(parent, new View(this),size,size); }
    void pad(View v, int x, int y) { v.setPadding(dp(x),dp(y),dp(x),dp(y)); }
    void line(LinearLayout parent) { add(parent,new View(this),FILL,1).setBackgroundColor(LINE); }
    GradientDrawable rounded(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    void click(View v, Runnable action) {
        v.setOnClickListener(ignored -> action.run());
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x22088170),null,rounded(WHITE,15)));
    }

    LinearLayout card(LinearLayout parent) {
        LinearLayout l = add(parent, column(), FILL, WRAP);
        l.setBackground(rounded(WHITE,20));
        pad(l,17,16);
        return l;
    }

    ScrollView scroller(LinearLayout content) {
        ScrollView scroll = expand(root,new ScrollView(this));
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        pad(content,16,12);
        return scroll;
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sp);
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }
    TextView fit(TextView t, int max) {
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(t, 10, max, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    TextView label(LinearLayout l, String title) {
        return add(l,text(title,14,MUTED,false),FILL,WRAP);
    }
    TextView heading(LinearLayout l, String title) {
        TextView t = add(l,text(title,18,INK,true),FILL,WRAP);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    TextView button(String title, int bg, int fg, Runnable action) {
        TextView t = text(title,15,fg,true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));
        pad(t,12,10);
        t.setBackground(rounded(bg,15));
        click(t,action);
        return t;
    }
    Glyph icon(String name, int color, int size) { return new Glyph(this,name,color,size); }
    Glyph action(String name, String description, Runnable callback) {
        Glyph g = icon(name,INK,23);
        g.setContentDescription(description);
        click(g,callback);
        return g;
    }
    Glyph disk(String name, int color, int bg, int size) {
        Glyph g = icon(name,color,size);
        g.setBackground(rounded(bg,50));
        return g;
    }
    TextView categoryIcon(Category c) { return CategoryViews.symbol(this,c); }

    LinearLayout bar(String name) {
        LinearLayout l = add(root,row(),FILL,60);
        pad(l,6,0);
        add(l,action("back","Quay lại",this::finish),48,48);
        TextView title = expand(l,text(name,20,INK,true));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        return l;
    }
    EditText input(String hint, int max) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setTextColor(INK);
        field.setHintTextColor(MUTED);
        field.setSingleLine(true);
        field.setTextSize(16);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        field.setBackground(rounded(BG,14));
        pad(field,14,12);
        field.setMinHeight(dp(50));
        return field;
    }
    String dateLabel(LocalDate d) {
        if (d.equals(LocalDate.now())) return "Hôm nay";
        if (d.equals(LocalDate.now().minusDays(1))) return "Hôm qua";
        return d.format(FULL_DATE);
    }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_SHORT).show(); }
    void open(Class<?> cls) { startActivity(new Intent(this,cls)); }
    void edit(Entry entry) {
        startActivity(new Intent(this,entry.transfer()?TransferActivity.class:EntryActivity.class).putExtra("entry",entry));
    }
    void shortcuts(LinearLayout parent) {
        LinearLayout l = add(parent,row(),FILL,WRAP);
        shortcut(l,"chat","Nhắn tin",GREEN,MINT,ChatActivity.class);
        gap(l,12);
        shortcut(l,"scan","Quét hóa đơn",BLUE,0xffe9f1ff,ScanActivity.class);
    }
    private void shortcut(LinearLayout parent,String glyph,String title,int color,int bg,Class<?> cls) {
        LinearLayout item = expand(parent,row());
        item.setMinimumHeight(dp(66));
        pad(item,10,10);
        item.setBackground(rounded(WHITE,18));
        add(item,disk(glyph,color,bg,22),40,40);
        gap(item,8);
        expand(item,fit(text(title,15,INK,true),15));
        click(item,()->open(cls));
    }
}
