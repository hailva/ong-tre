package com.example.ongtre;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.firestore.ListenerRegistration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BooksActivity extends Screen {
    private String kind,title,selected;
    private boolean deposit,goal,trip,group;
    private TeamStore cloud;
    private ListenerRegistration subscription;
    private List<Book> list=new ArrayList<>();
    private LinearLayout body;
    private ScrollView scroll;
    private boolean loading,busy;
    private final OnBackPressedCallback back=new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { show(null); }
    };

    @Override void onReady(Bundle state) {
        kind=getIntent().getStringExtra("kind");
        title=getIntent().getStringExtra("title");
        deposit=Book.DEPOSIT.equals(kind); goal=Book.GOAL.equals(kind);
        trip=Book.TRIP.equals(kind); group=trip || Book.FUND.equals(kind);
        if(state!=null) selected=state.getString("selected");
        getOnBackPressedDispatcher().addCallback(this,back);
        LinearLayout header=bar(title);
        click(header.getChildAt(0),()->{if(selected==null) finish(); else show(null);});
        body=column(); scroll=scroller(body);
        if(group) cloud=new TeamStore();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("selected",selected);
        super.onSaveInstanceState(out);
    }

    @Override protected void onStart() {
        super.onStart();
        if (isFinishing()) return;
        if(cloud==null) {list=db.books(kind);render();}
        else subscribe();
    }

    private void subscribe() {
        if(subscription!=null) subscription.remove();
        loading=true;
        render();
        subscription=cloud.watch(kind,books->{loading=false;list=books;render();},error->{
            loading=false;render();toast(error);
        });
    }

    @Override protected void onStop() {
        if(subscription!=null) subscription.remove();
        subscription=null;
        super.onStop();
    }

    private void show(String id) {
        selected=id;
        render();
        scroll.scrollTo(0,0);
    }

    private void persist(Book b,boolean remove) {
        String next=remove?null:b.id;
        if(cloud==null) {
            if(remove) db.remove(b); else db.put(b);
            list=db.books(kind);
            show(next);
            return;
        }
        if(busy) {toast("Đang lưu thay đổi trước đó");return;}
        busy=true;
        render();
        cloud.write(b,remove,ok->{
            busy=false;
            if(isFinishing() || isDestroyed()) return;
            if(ok) selected=next;
            else toast("Chưa lưu được. Kiểm tra mạng, quyền hoặc thay đổi từ thành viên khác.");
            if(subscription!=null) {list=new ArrayList<>();subscribe();}
        });
    }

    private void render() {
        int y=scroll.getScrollY();
        body.removeAllViews();
        if(loading || busy) {
            label(card(body),busy?"Đang ghi vào quỹ chung…":"Đang tải danh sách…");
            return;
        }
        Book active=null;
        for(Book b:list) if(b.id.equals(selected)) active=b;
        if(active==null) selected=null;
        back.setEnabled(active!=null);
        if(active==null) overview();
        else detail(active);
        gap(body,16);
        scroll.post(()->{if(selected!=null) scroll.scrollTo(0,y);});
    }

    private String singular() {return deposit?"sổ tiết kiệm":goal?"sổ tích lũy":trip?"chuyến đi":"quỹ nhóm";}
    private String glyph() {return deposit?"pig":goal?"coins":trip?"travel":"group";}

    private void overview() {
        LinearLayout top=card(body);
        add(top,disk(glyph(),BLUE,theme==1?MINT:0xffeaf1ff,28),50,50);
        gap(top,10);
        if(group) {
            heading(top,trip?"Ai cần trả cho ai?":"Cùng quản lý một quỹ");
            gap(top,8);
            label(top,trip?"Ghi người trả, số tiền và người cùng chia cho từng khoản. Ứng dụng sẽ tính các khoản cần chuyển.":"Theo dõi từng lần đóng góp và chi chung theo thành viên.");
            gap(top,10);
            label(top,"Mời thành viên bằng mã tài khoản Ống Tre để cùng ghi chép.");
        } else {
            long sum=0;
            for(Book b:list) if(!b.closed) sum+=deposit?b.amount:b.total();
            label(top,deposit?"Tổng tiền gốc đang gửi":"Tổng tiền đang tích lũy");
            add(top,fit(text(Money.format(sum),26,GREEN,true),26),FILL,40);
            label(top,"Các sổ theo dõi riêng, không tự thay đổi số dư ví.");
        }
        gap(top,15);
        add(top,button("＋ Tạo "+singular(),GREEN,WHITE,()->editor(null)),FILL,WRAP);
        for(Book b:list) {
            gap(body,12);
            LinearLayout box=card(body);
            LinearLayout head=add(box,row(),FILL,WRAP);
            expand(head,text(b.name,17,INK,true));
            add(head,icon("next",MUTED,19),28,34);
            summary(box,b);
            click(box,()->show(b.id));
        }
    }

    private void summary(LinearLayout box,Book b) {
        long sum=b.total();
        if(deposit) {
            label(box,b.months+" tháng  ·  "+rate(b)+"%/năm  ·  "+(b.closed?"Đã tất toán":b.maturity().isAfter(LocalDate.now())?"Đáo hạn ":"Đã đến hạn ")+(b.closed?"":b.maturity().format(FULL_DATE)));
            gap(box,6);
            add(box,text(Money.format(b.amount),19,GREEN,true),FILL,WRAP);
            label(box,"Lãi dự kiến khi đáo hạn  "+Money.format(b.interest()));
        } else if(goal) {
            label(box,Money.format(sum)+" / "+Money.format(b.amount));
            gap(box,10); meter(box,sum,b.amount,GREEN);gap(box,8);
            label(box,sum>=b.amount?"Đã đạt mục tiêu":"Cần thêm "+Money.format(b.amount-sum));
        } else {
            label(box,b.members.size()+" thành viên  ·  "+b.movements.size()+" khoản");
            gap(box,7);
            add(box,text((trip?"Tổng chi  ":"Số dư  ")+Money.format(sum),18,sum<0?RED:GREEN,true),FILL,WRAP);
        }
    }
    private String rate(Book b) { return BigDecimal.valueOf(b.basisPoints,2).stripTrailingZeros().toPlainString().replace('.',','); }

    private void detail(Book b) {
        LinearLayout panel=card(body);
        LinearLayout top=add(panel,row(),FILL,WRAP);
        expand(top,text(b.name,19,INK,true));
        boolean owner=cloud==null || Cloud.uid().equals(b.owner);
        if(owner) {
            add(top,action("edit","Chỉnh sửa",()->editor(b)),44,44);
            add(top,action("trash","Xóa "+singular(),()->confirm("Xóa "+b.name+"?",
                    "Toàn bộ lịch sử trong "+singular()+" này sẽ bị xóa"+(cloud==null?".":" cho mọi thành viên."),"Xóa",()->persist(b,true))),44,44);
        }
        summary(panel,b);
        gap(panel,14);
        if(deposit) {
            line(panel); gap(panel,12);
            label(panel,"Ngày gửi  "+LocalDate.parse(b.date).format(FULL_DATE));
            label(panel,"Gốc và lãi dự kiến  "+Money.format(b.amount+b.interest()));
            gap(panel,10);
            label(panel,"Ước tính theo lãi đơn, bằng tiền gốc × lãi suất năm × số tháng / 12. Tất toán chỉ thay đổi trạng thái sổ.");
            gap(panel,14);
            add(panel,button(b.closed?"Mở lại sổ":"Đánh dấu tất toán",MINT,GREEN,()->{
                b.closed=!b.closed; persist(b,false);
            }),FILL,WRAP);
            return;
        }
        if(group) {
            label(panel,String.join("  ·  ",b.members));
            gap(panel,10);
            if(cloud!=null && owner) {
                add(panel,button("Quản lý quyền truy cập",BG,BLUE,()->access(b)),FILL,WRAP);
                gap(panel,10);
            }
        }
        if(trip) add(panel,button("＋ Khoản chi chuyến đi",GREEN,WHITE,()->move(b,true)),FILL,WRAP);
        else {
            LinearLayout controls=add(panel,row(),FILL,WRAP);
            expand(controls,button(goal?"Nạp tiền":"Đóng quỹ",MINT,GREEN,()->move(b,true)));
            gap(controls,10);
            expand(controls,button(goal?"Rút tiền":"Chi quỹ",PINK,RED,()->move(b,false)));
        }
        if(group) {
            gap(body,12);
            LinearLayout totals=card(body);
            heading(totals,trip?"Các khoản cần chuyển":"Đóng góp của thành viên");
            gap(totals,10);
            if(trip) {
                List<Book.Transfer> transfers=b.transfers();
                if(transfers.isEmpty()) label(totals,"Chưa có khoản cần chuyển.");
                for(Book.Transfer t:transfers) {
                    add(totals,text(b.members.get(t.from)+"  →  "+b.members.get(t.to),15,INK,true),FILL,WRAP);
                    add(totals,text(Money.format(t.amount),16,GREEN,true),FILL,WRAP);gap(totals,10);
                }
            } else {
                long[] paid=new long[b.members.size()];
                for(Book.Movement m:b.movements) if(m.value>0) paid[m.member]+=m.value;
                for(int i=0;i<paid.length;i++) label(totals,b.members.get(i)+"  ·  "+Money.format(paid[i]));
            }
            gap(totals,10);
            add(totals,button("Chia sẻ bảng kê",BG,BLUE,()->startActivity(Intent.createChooser(
                    new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,b.summary()),"Chia sẻ bảng kê"))),FILL,WRAP);
        }
        gap(body,12);
        LinearLayout history=card(body);
        heading(history,"Lịch sử");
        if(b.movements.isEmpty()) {gap(history,10);label(history,"Chưa có khoản ghi chép nào.");}
        for(int i=b.movements.size()-1;i>=0;i--) {
            Book.Movement m=b.movements.get(i);
            gap(history,12);line(history);gap(history,8);
            LinearLayout row=add(history,row(),FILL,WRAP);
            LinearLayout info=expand(row,column());
            add(info,text(m.note,15,INK,true),FILL,WRAP);
            label(info,LocalDate.parse(m.day).format(FULL_DATE)+(group?"  ·  "+b.members.get(m.member):""));
            if(trip) {
                List<String> names=new ArrayList<>();
                for(int who:m.participants) names.add(b.members.get(who));
                label(info,"Chia cho "+String.join(", ",names));
            }
            add(info,text(Money.format(m.value),16,trip || m.value<0 ? RED:GREEN,true),FILL,WRAP);
            add(row,action("trash","Xóa khoản",()->confirm("Xóa khoản này?",m.note+" · "+Money.format(m.value),"Xóa",()->{
                if(!trip && b.total()-m.value<0) {toast("Số dư sẽ âm. Hãy kiểm tra các khoản chi trước.");return;}
                b.movements.remove(m);
                persist(b,false);
            })),42,44);
        }
    }

    private void access(Book b) {
        LinearLayout box=column();
        EditText id=field(box,"Mã thành viên Ống Tre","",128);
        label(box,"Thành viên có thể xem và sửa sổ chung. Mã nằm trong Tài khoản cá nhân của họ.");
        for(String member:b.editors) if(!member.equals(b.owner)) {
            gap(box,10);
            LinearLayout row=add(box,row(),FILL,WRAP);
            expand(row,text(member,13,MUTED,false));
            add(row,button("Gỡ",PINK,RED,()->{
                b.editors.remove(member);
                persist(b,false);
                if(accessDialog!=null) accessDialog.dismiss();
            }),WRAP,WRAP);
        }
        accessDialog=new AlertDialog.Builder(this).setTitle("Quyền truy cập").setView(wrap(box))
                .setNegativeButton("Đóng",null).setPositiveButton("Mời",null).show();
        accessDialog.getButton(-1).setOnClickListener(v->{
            String other=id.getText().toString().trim();
            if(!other.matches("[A-Za-z0-9_-]{8,128}") || b.editors.contains(other) || b.editors.size()>=40) {
                id.setError("Kiểm tra mã, người đã được mời hoặc giới hạn 40 người");return;
            }
            b.editors.add(other);accessDialog.dismiss();persist(b,false);
        });
    }
    private AlertDialog accessDialog;
    private ScrollView wrap(LinearLayout box) {
        ScrollView pane=new ScrollView(this); pad(box,18,10); pane.addView(box); return pane;
    }
    private EditText amountField(LinearLayout box,String name,long value) {
        EditText amount=field(box,name,value>0?String.valueOf(value):"",18);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER);
        return amount;
    }
    private void editor(Book old) {
        Book b=old==null?new Book(kind,""):old;
        LinearLayout box=column();
        EditText name=field(box,deposit?"Ngân hàng hoặc tên sổ":goal?"Tên mục tiêu":trip?"Tên chuyến đi":"Tên quỹ",b.name,60);
        EditText amount=group?null:amountField(box,goal?"Mục tiêu (VND)":"Tiền gửi (VND)",b.amount);
        EditText months=deposit?amountField(box,"Kỳ hạn (tháng)",b.months):null;
        EditText interest=deposit?field(box,"Lãi suất năm (%)",old==null?"":rate(b),6):null;
        LocalDate[] date={LocalDate.parse(b.date)};
        if(deposit) {
            label(box,"Ngày gửi");
            TextView pick=add(box,button(date[0].format(FULL_DATE),MINT,GREEN,()->{}),FILL,WRAP);
            click(pick,()->{
                DatePickerDialog dialog=new DatePickerDialog(this,(v,y,m,d)->{
                    date[0]=LocalDate.of(y,m+1,d);pick.setText(date[0].format(FULL_DATE));
                },date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth());
                dialog.getDatePicker().setMaxDate(System.currentTimeMillis());dialog.show();
            });
        }
        EditText people=group?field(box,"Thành viên, cách nhau bằng dấu phẩy",String.join(", ",b.members),1600):null;
        if(group) {
            people.setSingleLine(false);people.setMaxLines(5);
            label(box,"Ví dụ An, Bình, Chi. Sau khi có giao dịch, chỉ thêm người vào cuối danh sách.");
        }
        form((old==null?"Tạo ":"Sửa ")+singular(),box,()->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()) {name.setError("Nhập tên");return false;}
            if(group) {
                List<String> names=new ArrayList<>();
                for(String part:people.getText().toString().split("[,;\\n]")) {
                    String member=part.trim();
                    if(member.isEmpty()) continue;
                    if(names.contains(member) || member.length()>42) { people.setError("Tên trùng hoặc quá dài");return false; }
                    names.add(member);
                }
                if(names.size()<2 || names.size()>40) {people.setError("Nhập từ 2 đến 40 thành viên");return false;}
                if(!b.movements.isEmpty() && (names.size()<b.members.size() || !names.subList(0,b.members.size()).equals(b.members))) {
                    people.setError("Giữ nguyên thành viên cũ để bảo toàn lịch sử");return false;
                }
                b.members=names;
            } else {
                long value=Money.read(amount.getText().toString());
                if(value==0) {amount.setError("Số tiền không hợp lệ");return false;}
                if(deposit) {
                    long length=Money.read(months.getText().toString());
                    if(length<1 || length>600) {months.setError("Kỳ hạn từ 1 đến 600 tháng");return false;}
                    String raw=interest.getText().toString().trim().replace(',','.');
                    if(!raw.matches("\\d{1,3}(\\.\\d{1,2})?") || new BigDecimal(raw).compareTo(BigDecimal.valueOf(100))>0) {
                        interest.setError("Nhập từ 0 đến 100, tối đa 2 chữ số thập phân"); return false;
                    }
                    b.basisPoints=new BigDecimal(raw).movePointRight(2).intValueExact();
                    b.months=(int)length; b.date=date[0].toString();
                }
                b.amount=value;
            }
            b.name=title;persist(b,false);return true;
        });
    }

    private void move(Book b,boolean positive) {
        LinearLayout box=column();
        EditText value=amountField(box,"Số tiền (VND)",0);
        String action=trip?"Chi phí":goal?(positive?"Nạp tiền":"Rút tiền"):positive?"Đóng quỹ":"Chi quỹ";
        EditText note=field(box,"Nội dung","",100);
        int[] who={0};
        if(group) {
            label(box,trip?"Người trả tiền":positive?"Người đóng":"Người chi");
            TextView member=add(box,button(b.members.get(0),MINT,GREEN,()->{}),FILL,WRAP);
            click(member,()->new AlertDialog.Builder(this).setTitle("Thành viên").setItems(b.members.toArray(new String[0]),(d,i)->{
                who[0]=i;member.setText(b.members.get(i));
            }).show());
        }
        List<CheckBox> checks=new ArrayList<>();
        if(trip) {
            gap(box,12);label(box,"Chia đều cho");
            for(String person:b.members) {
                CheckBox check=add(box,new CheckBox(this),FILL,44);
                check.setChecked(true);check.setText(person);check.setTextColor(INK);checks.add(check);
            }
        }
        form(action,box,()->{
            long n=Money.read(value.getText().toString());
            if(n==0 || (!positive && n>b.total())) {value.setError("Số tiền không hợp lệ hoặc vượt số dư");return false;}
            String name=note.getText().toString().trim();
            Book.Movement m=new Book.Movement(name.isEmpty()?action:name,positive?n:-n,who[0]);
            for(int i=0;i<checks.size();i++) if(checks.get(i).isChecked()) m.participants.add(i);
            if(trip && m.participants.isEmpty()) {toast("Chọn ít nhất một người để chia tiền");return false;}
            b.movements.add(m);persist(b,false);return true;
        });
    }
}
