package com.example.ongtre;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FeaturesActivity extends Screen {
    private static final String[] SECTIONS={"Tài khoản","Ghi chép nhanh","Báo cáo","Tiện ích","Kế hoạch và kiểm soát","Cài đặt"};
    private enum Tool {
        ACCOUNT(0,"Tài khoản cá nhân","person"), WALLET(0,"Ví chi tiêu","wallet"),
        DEPOSIT(0,"Sổ tiết kiệm","pig"), GOAL(0,"Sổ tích lũy","coins"),
        CHAT(1,"Nhắn tin","chat"), VOICE(1,"Giọng nói","mic"), SCAN(1,"Quét hóa đơn","scan"),
        TEMPLATE(1,"Ghi chép mẫu","template"), HISTORY(1,"Lịch sử ghi chép","time"),
        LEDGER(2,"Sổ giao dịch","book"), REPORT(2,"Báo cáo thu chi","chart"),
        FUND(3,"Quỹ nhóm","group"), TRIP(3,"Chia tiền du lịch","travel"),
        LIMIT(4,"Hạn mức chi","target"), CATEGORY(4,"Hạng mục thu/chi","list"),
        THEME(5,"Giao diện","theme"), ALL(-1,"Tất cả","grid");
        final int group;
        final String title,icon;
        Tool(int group,String title,String icon) { this.group=group; this.title=title; this.icon=icon; }
        void launch(Screen s) {
            switch(this) {
                case ACCOUNT: s.open(AccountActivity.class); return;
                case WALLET: case REPORT: case LEDGER:
                    s.startActivity(new Intent(s,MainActivity.class).putExtra("tab",this==WALLET?3:this==REPORT?2:1)); return;
                case CHAT: case VOICE:
                    s.startActivity(new Intent(s,ChatActivity.class).putExtra("voice",this==VOICE)); return;
                case SCAN: s.open(ScanActivity.class); return;
                case ALL: s.open(FeaturesActivity.class); return;
                case CATEGORY:
                    s.startActivity(new Intent(s,CategoryActivity.class).putExtra("manage",true)); return;
                case THEME:
                    String[] labels={"Sáng","Tối","Giáng sinh"};
                    new AlertDialog.Builder(s).setTitle("Giao diện")
                            .setSingleChoiceItems(labels,s.theme,(d,i)->{
                                d.dismiss();
                                s.settings().edit().putInt("theme",i).apply();
                                if(s.theme!=i) s.recreate();
                            }).show();
                    return;
                default:
                    boolean books=this==DEPOSIT || this==GOAL || this==TRIP || this==FUND;
                    s.startActivity(new Intent(s,books?BooksActivity.class:ToolsActivity.class)
                            .putExtra("kind",name().toLowerCase(java.util.Locale.ROOT)).putExtra("title",title));
            }
        }
    }

    private LinearLayout list,chips;
    private HorizontalScrollView strip;
    private ScrollView scroll;
    private final List<LinearLayout> anchors=new ArrayList<>();
    private int current=-1;
    private String query="";

    private static List<Tool> favorites(Screen s) {
        List<Tool> result=new ArrayList<>();
        for(String code:s.settings().getString("favorites","CHAT,VOICE,SCAN").split(",")) {
            try { result.add(Tool.valueOf(code)); } catch(IllegalArgumentException ignored) {}
        }
        return result;
    }
    static void home(Screen s,LinearLayout content) {
        List<Tool> shortcuts=favorites(s);
        shortcuts.add(shortcuts.contains(Tool.LEDGER)?Tool.ALL:Tool.LEDGER);
        LinearLayout panel=s.card(content);
        s.pad(panel,5,5);
        grid(s,panel,shortcuts);
    }

    private static void grid(Screen s,LinearLayout panel,List<Tool> tools) {
        int cols=Math.min(4,tools.size());
        LinearLayout row=null;
        for(int i=0;i<tools.size();i++) {
            if(i%cols==0) row=s.add(panel,s.row(),FILL,WRAP);
            Tool tool=tools.get(i);
            LinearLayout tile=s.expand(row,s.column());
            tile.setGravity(Gravity.CENTER);
            s.pad(tile,2,5);
            int tint=s.theme==2 ? s.GREEN : s.BLUE;
            Glyph icon=s.add(tile,s.icon(tool.icon,tint,29),46,40);
            icon.setAccent(s.theme==2?s.RED:0xffff9427);
            TextView name=s.add(tile,s.text(tool.title,13,s.INK,false),FILL,WRAP);
            name.setMinHeight(s.dp(40));
            name.setGravity(Gravity.CENTER);
            s.click(tile,()->tool.launch(s));
        }
        for(int i=tools.size();i%cols!=0;i++) s.expand(row,new android.view.View(s));
    }

    @Override void onReady(Bundle state) {
        LinearLayout top=bar("Tất cả tính năng");
        add(top,action("search","Tìm tính năng",this::search),48,48);
        strip=add(root,new HorizontalScrollView(this),FILL,56);
        strip.setHorizontalScrollBarEnabled(false);
        chips=row(); pad(chips,12,4); strip.addView(chips);
        for(int i=0;i<SECTIONS.length;i++) {
            int index=i;
            TextView chip=add(chips,button(SECTIONS[i],WHITE,INK,()->{
                if(!query.isEmpty()) {query=""; render();}
                list.post(()->{scroll.smoothScrollTo(0,anchors.get(index).getTop()-dp(8)); highlight(index);});
            }),WRAP,44);
            ((LinearLayout.LayoutParams)chip.getLayoutParams()).rightMargin=dp(8);
        }
        list=column();
        scroll=scroller(list);
        scroll.setOnScrollChangeListener((view,x,y,ox,oy)->{
            if(!query.isEmpty() || anchors.isEmpty()) return;
            int index=0;
            for(int i=1;i<anchors.size();i++) if(anchors.get(i).getTop()<=y+dp(36)) index=i;
            if(!scroll.canScrollVertically(1) && y>0) index=anchors.size()-1;
            highlight(index);
        });
        render();
    }

    private void highlight(int index) {
        if(current==index) return;
        current=index;
        for(int i=0;i<chips.getChildCount();i++) {
            TextView t=(TextView)chips.getChildAt(i);
            android.graphics.drawable.GradientDrawable bg=rounded(i==index?(theme==1?0xff253c54:0xffe8efff):WHITE,13);
            bg.setStroke(dp(1),i==index?BLUE:LINE);
            t.setTextColor(i==index?BLUE:INK);
            t.setBackground(bg);
            if(i==index) strip.smoothScrollTo(Math.max(0,t.getLeft()-dp(36)),0);
        }
    }

    private void render() {
        list.removeAllViews(); anchors.clear();
        if(query.isEmpty()) {
            LinearLayout panel=card(list);
            LinearLayout head=add(panel,row(),FILL,WRAP);
            expand(head,fit(text("Tính năng thường dùng",17,INK,true),17));
            add(head,button("Chỉnh sửa",WHITE,BLUE,this::customize),WRAP,WRAP);
            label(panel,"Chọn tối đa 7 tính năng để mở nhanh từ Tổng quan.");
            gap(list,14);
        } else {
            add(list,button("Tìm “"+query+"”   ×",MINT,GREEN,()->{query="";render();}),FILL,WRAP);
            gap(list,12);
        }
        for(int i=0;i<SECTIONS.length;i++) {
            List<Tool> tools=new ArrayList<>();
            for(Tool tool:Tool.values()) if(tool.group==i &&
                    Interpreter.normalize(tool.title+" "+SECTIONS[i]).contains(Interpreter.normalize(query))) tools.add(tool);
            if(tools.isEmpty()) continue;
            LinearLayout section=card(list);
            anchors.add(section);
            pad(section,9,12);
            TextView heading=heading(section,SECTIONS[i]);
            pad(heading,6,3);
            gap(section,8);
            grid(this,section,tools);
            gap(list,14);
        }
        if(anchors.isEmpty()) label(list,"Không tìm thấy tính năng phù hợp.");
        highlight(query.isEmpty()?0:-1);
        scroll.scrollTo(0,0);
    }

    private void customize() {
        Tool[] tools=Arrays.copyOf(Tool.values(),Tool.values().length-1);
        List<Tool> selected=favorites(this);
        boolean[] checked=new boolean[tools.length];
        String[] labels=new String[tools.length];
        for(int i=0;i<tools.length;i++) {
            labels[i]=tools[i].title;
            checked[i]=selected.contains(tools[i]);
        }
        new AlertDialog.Builder(this).setTitle("Truy cập nhanh")
                .setMultiChoiceItems(labels,checked,(dialog,i,on)->{
                    if(!on) selected.remove(tools[i]);
                    else if(selected.size()<7) selected.add(tools[i]);
                    else {
                        ((AlertDialog)dialog).getListView().setItemChecked(i,false);
                        toast("Chỉ chọn tối đa 7 tính năng");
                    }
                }).setPositiveButton("Lưu",(d,i)->{
                    List<String> names=new ArrayList<>();
                    for(Tool t:selected) names.add(t.name());
                    settings().edit().putString("favorites",String.join(",",names)).apply();
                    toast("Đã cập nhật Tổng quan");
                }).setNegativeButton("Hủy",null).show();
    }

    private void search() {
        EditText input=input("Tên tính năng",60);
        input.setText(query);
        new AlertDialog.Builder(this).setTitle("Tìm tính năng").setView(input)
                .setPositiveButton("Tìm",(d,i)->{query=input.getText().toString().trim();render();})
                .setNegativeButton("Hủy",null).show();
    }
}
