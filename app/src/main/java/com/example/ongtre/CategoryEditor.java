package com.example.ongtre;

import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Edits category metadata only. Transactions reference immutable keys. */
final class CategoryEditor {
    private static final String[] SYMBOLS = {"🍜","☕","🍰","🛒","🍎","🍵","⛽","🛵","🚕","🏡",
            "💡","📱","💻","📚","🎓","🎮","✈️","🏥","💊","⚽","👕","🐾","🎁","💰","💼","👤","❤️","🏷️"};

    static void show(Screen s,int tab,Category original,Category parent,Consumer<Category> changed) {
        LinearLayout body = s.column();
        s.pad(body,20,10);
        if (parent != null) {
            s.add(body,s.text(parent.symbol+"   "+parent.title,16,s.BLUE,true),s.FILL,s.WRAP);
            s.gap(body,14);
        }
        EditText name = s.field(body,parent == null ? "Tên nhóm" : "Tên hạng mục con",
                original == null ? "" : original.title,40);
        String[] selected = {original != null ? original.symbol : tab == Category.DEBT ? "👤" : parent == null ? "🏷️" : parent.symbol};
        s.label(body,"Biểu tượng");
        s.gap(body,6);
        Set<String> symbols = new LinkedHashSet<>();
        symbols.add(selected[0]);
        symbols.addAll(Arrays.asList(SYMBOLS));
        LinearLayout line = null;
        int columns = s.getResources().getConfiguration().screenWidthDp < 360 ? 4 : 5;
        TextView[] current = new TextView[1];
        int index = 0;
        for (String symbol : symbols) {
            if (index++ % columns == 0) {
                line = s.add(body,s.row(),s.FILL,s.WRAP);
                line.setWeightSum(columns);
            }
            LinearLayout slot = s.expand(line,s.column());
            slot.setGravity(Gravity.CENTER);
            s.pad(slot,1,3);
            TextView icon = s.add(slot,CategoryViews.symbol(s,symbol,index==1),38,38);
            icon.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            icon.setSelected(index==1);
            if (index==1) current[0] = icon;
            s.click(slot,()->{
                CategoryViews.setSymbolBackground(s,current[0],selected[0],false);
                selected[0] = symbol;
                current[0] = icon;
                CategoryViews.setSymbolBackground(s,icon,symbol,true);
            });
        }
        ScrollView scroll = new ScrollView(s);
        scroll.addView(body);
        String title = original != null ? "Sửa hạng mục" : parent == null ? "Thêm nhóm" : "Thêm hạng mục con";
        AlertDialog.Builder builder = new AlertDialog.Builder(s).setTitle(title).setView(scroll)
                .setPositiveButton("Lưu",null).setNegativeButton("Hủy",null);
        boolean removable = original != null && (original.child() || Category.builtin(original.name())==null);
        if (removable) builder.setNeutralButton("Xóa",null);
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try {
                Category saved = s.db.catalog().save(original,parent,tab,name.getText().toString(),selected[0]);
                dialog.dismiss();
                changed.accept(saved);
                s.toast((original == null ? "Đã thêm " : "Đã cập nhật ")+saved.title);
            } catch (IllegalArgumentException e) {
                name.setError(e.getMessage());
                name.requestFocus();
            }
        });
        if (removable) {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(s.RED);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->s.confirm("Xóa "+original.title+"?",
                    "Mục này sẽ biến mất khỏi danh sách chọn. Giao dịch, mẫu và hạn mức cũ vẫn được giữ. Bạn có thể khôi phục trong Đã xóa.",
                    "Xóa",()->{
                        try {
                            s.db.catalog().archive(original,true);
                            dialog.dismiss();
                            changed.accept(null);
                            s.toast("Đã xóa "+original.title);
                        } catch (IllegalArgumentException e) { s.toast(e.getMessage()); }
                    }));
        }
    }
}
