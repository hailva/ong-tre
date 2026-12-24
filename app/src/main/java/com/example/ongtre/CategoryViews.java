package com.example.ongtre;

import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Compact category tiles shared by the transaction form and the catalog. */
final class CategoryViews {
    private static final int[] PASTELS = {0x303b8bf5,0x2bef6d85,0x33f4b52c,0x2c60b86b,0x2c9075df,0x3038b9c3};

    static TextView symbol(Screen s,Category category) {
        return symbol(s,category.symbol,false);
    }
    static TextView symbol(Screen s,String value,boolean selected) {
        TextView tile = s.text(value,22,s.INK,false);
        tile.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,23);
        tile.setGravity(Gravity.CENTER);
        tile.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setSymbolBackground(s,tile,value,selected);
        return tile;
    }

    static void setSymbolBackground(Screen s,TextView tile,String value,boolean selected) {
        GradientDrawable bg = s.rounded(PASTELS[Math.floorMod(value.hashCode(),PASTELS.length)],12);
        if (selected) bg.setStroke(s.dp(2),s.BLUE);
        tile.setSelected(selected);
        tile.setBackground(bg);
    }

    static LinearLayout tile(Screen s, Category c, boolean selected, boolean editing, Runnable onClick) {
        LinearLayout tile = s.column();
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        s.pad(tile,2,8);
        s.add(tile,symbol(s,c.symbol,selected),40,40);
        s.gap(tile,6);
        String name = (selected ? "✓ " : "")+c.title;
        TextView label = s.add(tile,s.text(name,13,selected ? s.BLUE : s.INK,selected),s.FILL,s.WRAP);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(3);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.setContentDescription((editing ? "Chỉnh sửa " : "")+s.db.path(c));
        tile.setSelected(selected);
        s.click(tile,onClick);
        return tile;
    }

    static LinearLayout extra(Screen s,boolean edit,Runnable click) {
        LinearLayout tile = s.column();
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        s.pad(tile,2,8);
        if (edit) s.add(tile,s.icon("edit",s.BLUE,22),40,40);
        else {
            TextView plus = s.add(tile,s.text("＋",24,s.BLUE,true),40,40);
            plus.setGravity(Gravity.CENTER);
            plus.setBackground(s.rounded(s.BG,12));
        }
        s.gap(tile,6);
        s.add(tile,s.text(edit ? "Sửa" : "Thêm",13,s.BLUE,true),s.WRAP,s.WRAP);
        s.click(tile,click);
        return tile;
    }

    static int columns(Configuration config) {
        return config.fontScale > 1.5f ? 2 : config.screenWidthDp < 350 || config.fontScale > 1.18f ? 3 : 4;
    }

    static void grid(Screen s,LinearLayout parent,List<Category> items,Predicate<Category> selected,
                     boolean editing,Consumer<Category> onClick,View extra) {
        Configuration config = s.getResources().getConfiguration();
        int columns = columns(config);
        int size = items.size() + (extra == null ? 0 : 1);
        for (int start=0; start<size; start+=columns) {
            LinearLayout row = s.add(parent,s.row(),s.FILL,s.WRAP);
            row.setGravity(Gravity.TOP);
            for (int i=start; i<start+columns; i++) {
                if (i < items.size()) {
                    Category c = items.get(i);
                    s.expand(row,tile(s,c,selected.test(c),editing,()->onClick.accept(c)));
                } else s.expand(row,i < size ? extra : new View(s));
            }
        }
    }
}
