package com.example.ongtre;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends Screen {
    private static final class Message implements Serializable {
        String text;
        boolean fromUser;
        Entry draft;
        Message(String text, boolean user) { this.text = text; fromUser = user; }
        Message(Entry draft) { this.draft = draft; }
    }

    private ArrayList<Message> history = new ArrayList<>();
    private String pending = "";
    private LinearLayout conversation;
    private EditText field;
    private ScrollView scroll;
    private int editing = -1;
    private List<Ledger.Wallet> wallets;
    private final ActivityResultLauncher<Intent> dictation = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode()!=RESULT_OK || result.getData()==null) return;
                ArrayList<String> spoken=result.getData().getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
                if (spoken==null || spoken.isEmpty()) {toast("Chưa nghe rõ. Bạn thử lại nhé.");return;}
                String words=spoken.get(0);
                field.setText(words);
                send(true);
            });

    private void speak() {
        Intent intent=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,"vi-VN")
                .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,"Ví dụ, ăn sáng ba mươi lăm nghìn");
        try { dictation.launch(intent); }
        catch(android.content.ActivityNotFoundException | SecurityException e) {
            toast("Thiết bị chưa có dịch vụ nhận dạng giọng nói. Bạn vẫn có thể gõ để ghi chép.");
        }
    }
    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (editing >= 0 && result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Entry saved = db.find(result.getData().getLongExtra("id",0));
                    Message message = history.get(editing);
                    message.draft = saved;
                    if (saved == null) message.text = "Đã xóa giao dịch.";
                    render();
                }
                editing = -1;
            });

    @Override @SuppressWarnings("unchecked")
    void onReady(Bundle state) {
        LinearLayout bar = bar("Nhắn tin ghi chép");
        add(bar,disk("leaf",GREEN,MINT,22),40,40);
        gap(bar,8);
        conversation = column();
        scroll = scroller(conversation);
        LinearLayout composer = add(root,row(),FILL,WRAP);
        composer.setBackgroundColor(WHITE);
        pad(composer,14,12);
        Glyph mic=add(composer,disk("mic",GREEN,MINT,23),44,46);
        mic.setContentDescription("Ghi chép bằng giọng nói");
        click(mic,this::speak);
        gap(composer,8);
        field = expand(composer,input("Nhập khoản thu hoặc chi…",300));
        field.setImeOptions(EditorInfo.IME_ACTION_SEND);
        field.setOnEditorActionListener((v, action, event)->{
            if (action != EditorInfo.IME_ACTION_SEND) return false;
            send();
            return true;
        });
        gap(composer,10);
        Glyph send = add(composer,disk("send",WHITE,GREEN,23),50,50);
        send.setContentDescription("Gửi");
        click(send,this::send);
        if (state != null) {
            history = (ArrayList<Message>) state.getSerializable("history");
            pending = state.getString("pending","");
            editing = state.getInt("editing",-1);
            field.setText(state.getString("text",""));
        }
        wallets = db.wallets();
        render();
        if (state==null && getIntent().getBooleanExtra("voice",false)) root.post(this::speak);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)-> {
            if (b < ob) bottom();
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putSerializable("history",history);
        out.putString("pending",pending);
        out.putInt("editing",editing);
        out.putString("text",field.getText().toString());
        super.onSaveInstanceState(out);
    }

    private void send() { send(false); }
    private void send(boolean byVoice) {
        String raw = field.getText().toString().trim();
        if (raw.isEmpty()) { field.requestFocus(); return; }
        field.setText("");
        history.add(new Message(raw,true));
        String clean = Interpreter.normalize(raw);
        if (clean.matches(".*(bao nhieu|tong chi|tong thu|so du).*")) {
            answerStats(clean);
        } else {
            String input = SpokenMoney.convert(raw);
            if (!pending.isEmpty() && Money.read(input) > 0) input = pending + " " + input;
            Interpreter.Reply reply = Interpreter.parse(input, LocalDate.now());
            pending = reply.pending;
            history.add(new Message(reply.message,false));
            for (Entry draft : reply.drafts) {
                if (byVoice) draft.source="Giọng nói";
                draft.category=db.catalog().suggest(draft.category,draft.note);
                String note = " " + Interpreter.normalize(draft.note) + " ";
                for (Ledger.Wallet w : wallets) {
                    if (note.contains(" " + Interpreter.normalize(w.name) + " ")) draft.wallet = w.id;
                }
                if (note.contains(" chuyen khoan ")) draft.wallet = 2;
                if (note.contains(" momo ")) draft.wallet = 3;
                history.add(new Message(draft));
            }
        }
        while (history.size() > 80) history.remove(0);
        render();
    }

    private void answerStats(String clean) {
        pending = "";
        if (clean.contains("so du")) {
            long balance = 0;
            for (Ledger.Wallet w : db.wallets()) balance += w.balance;
            history.add(new Message("Tổng số dư các ví là " + Money.format(balance) + ".",false));
            return;
        }
        LocalDate date = LocalDate.now();
        if (clean.contains("hom qua")) date = date.minusDays(1);
        if (clean.contains("thang truoc")) date = date.minusMonths(1);
        List<Entry> entries = db.month(YearMonth.from(date));
        String period = "Tháng " + date.getMonthValue() + "/" + date.getYear();
        if (clean.contains("hom nay") || clean.contains("hom qua")) {
            LocalDate chosen = date;
            entries.removeIf(e -> !e.date.equals(chosen));
            period = dateLabel(date);
        }
        Summary s = new Summary(entries);
        history.add(new Message(period + ", bạn đã chi " + Money.format(s.spending) +
                " và thu " + Money.format(s.income) + ".",false));
    }

    private void render() {
        conversation.removeAllViews();
        if (history.isEmpty()) {
            LinearLayout hello = card(conversation);
            add(hello,disk("chat",GREEN,MINT,28),54,54);
            gap(hello,14);
            heading(hello,"Hôm nay bạn thu chi gì?");
            gap(hello,8);
            label(hello,"Nhắn một câu để tạo bản nháp. Mình chỉ ghi vào sổ khi bạn bấm Lưu.");
            gap(hello,18);
            for (String example : new String[]{"Ăn sáng 35k","Nhận lương 12tr5","Hôm qua cà phê 40k; đổ xăng 70k","Tháng này chi bao nhiêu?"}) {
                TextView sample = add(hello,button(example,MINT,GREEN,()->{
                    field.setText(example);
                    field.setSelection(example.length());
                    field.requestFocus();
                }),FILL,WRAP);
                sample.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                gap(hello,8);
            }
            gap(conversation,12);
            TextView info = label(conversation,"Cuộc trò chuyện chỉ tồn tại khi mở màn hình này.");
            info.setGravity(Gravity.CENTER);
        }
        for (int index = 0; index < history.size(); index++) {
            Message message = history.get(index);
            if (message.draft != null) preview(message.draft,index);
            else {
                LinearLayout row = add(conversation,row(),FILL,WRAP);
                row.setGravity(message.fromUser ? Gravity.END : Gravity.START);
                TextView bubble = add(row,text(message.text,16,message.fromUser ? WHITE : INK,false),WRAP,WRAP);
                bubble.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels * .8));
                bubble.setBackground(rounded(message.fromUser ? GREEN : WHITE,19));
                pad(bubble,16,13);
                bubble.setLineSpacing(dp(3),1);
            }
            gap(conversation,10);
        }
        bottom();
    }

    private void bottom() { scroll.post(()->scroll.scrollTo(0,conversation.getHeight())); }

    private void preview(Entry e,int index) {
        LinearLayout card = card(conversation);
        LinearLayout top = add(card,row(),FILL,WRAP);
        add(top,categoryIcon(e.category),46,46);
        gap(top,12);
        LinearLayout body = expand(top,column());
        label(body,(e.category.income() ? "Khoản thu" : "Khoản chi") + "  ·  " + db.path(e.category));
        gap(body,4);
        add(body,fit(text(Money.format(e.amount),23,e.category.income() ? GREEN : RED,true),23),FILL,32);
        gap(card,12);
        if (!e.note.isEmpty()) add(card,text(e.note,16,INK,true),FILL,WRAP);
        label(card,Ledger.name(wallets,e.wallet) + "  ·  " + dateLabel(e.date) + "  ·  " + e.date.format(FULL_DATE));
        gap(card,14);
        Runnable edit = ()-> {
            editing = index;
            editor.launch(new Intent(this,EntryActivity.class).putExtra("entry",e));
        };
        if (e.id != 0) {
            add(card,button("✓  Đã lưu  ·  Xem giao dịch",MINT,GREEN,edit),FILL,WRAP);
        } else {
            LinearLayout buttons = add(card,row(),FILL,WRAP);
            add(buttons,button("Bỏ",BG,MUTED,()->{history.remove(index); render();}),WRAP,WRAP);
            gap(buttons,8);
            expand(buttons,button("Sửa",MINT,GREEN,edit));
            gap(buttons,8);
            expand(buttons,button("Lưu",GREEN,WHITE,()-> {
                if (e.id != 0) return;
                Category current = db.resolve(e.category.name());
                if (current == null || current.archived) {
                    toast("Hãy chọn lại hạng mục trước khi lưu");
                    edit.run();
                    return;
                }
                e.category = current;
                db.save(e);
                render();
                toast("Đã lưu giao dịch");
            }));
        }
    }
}
