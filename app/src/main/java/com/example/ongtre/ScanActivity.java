package com.example.ongtre;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ScanActivity extends Screen {
    private LinearLayout content;
    private File photo;
    private Uri reading;
    private String result;
    private final ActivityResultLauncher<String> pick = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> { if (uri != null) read(uri); });
    private final ActivityResultLauncher<Uri> camera = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && photo != null) read(photoUri());
                else cleanPhoto();
            });
    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode()==RESULT_OK) finish();
            });

    @Override void onReady(Bundle state) {
        bar("Quét hóa đơn");
        content = column();
        scroller(content);
        if (state != null) {
            String path=state.getString("photo");
            if (path!=null) photo=new File(path);
            result=state.getString("text");
            String uri=state.getString("reading");
            if (uri!=null) { read(Uri.parse(uri)); return; }
            if (result!=null) { review(); return; }
        }
        start(null);
    }

    private void start(String error) {
        result=null;
        content.removeAllViews();
        LinearLayout box=card(content);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        gap(box,16);
        add(box,disk("scan",GREEN,MINT,46),92,92);
        gap(box,22);
        TextView title=heading(box,error==null?"Chụp trọn hóa đơn":"Chưa đọc được hóa đơn");
        title.setGravity(Gravity.CENTER);
        gap(box,10);
        TextView help=label(box,error==null ?
                "Đặt hóa đơn trên mặt phẳng, đủ sáng và lấy nét rõ dòng tổng tiền." : error);
        help.setGravity(Gravity.CENTER);
        gap(box,24);
        add(box,button("Chụp ảnh",GREEN,WHITE,this::take),FILL,52);
        gap(box,10);
        add(box,button("Chọn ảnh từ thư viện",MINT,GREEN,()->{
            try { pick.launch("image/*"); }
            catch (ActivityNotFoundException ex) { toast("Thiết bị không có trình chọn ảnh"); }
        }),FILL,52);
        gap(box,12);
        if (error!=null) add(box,button("Nhập thủ công",BG,INK,()->launchEditor(new Entry())),FILL,WRAP);
        gap(content,16);
        TextView privacy=label(content,"Ảnh được nhận diện trên thiết bị. Chỉ thông tin giao dịch bạn xác nhận mới được ghi vào sổ.");
        privacy.setGravity(Gravity.CENTER);
    }
    private Uri photoUri() {
        return FileProvider.getUriForFile(this,getPackageName()+".photos",photo);
    }
    private void take() {
        try {
            File folder=new File(getCacheDir(),"receipts");
            if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException();
            photo=File.createTempFile("bill-", ".jpg",folder);
            camera.launch(photoUri());
        } catch (IOException|ActivityNotFoundException|SecurityException ex) {
            cleanPhoto();
            start("Không mở được máy ảnh. Hãy chọn một ảnh có sẵn.");
        }
    }
    private void cleanPhoto() {
        if (photo != null) { photo.delete(); photo=null; }
    }
    private void read(Uri uri) {
        reading=uri;
        content.removeAllViews();
        LinearLayout loading=card(content);
        loading.setGravity(Gravity.CENTER_HORIZONTAL);
        add(loading,new ProgressBar(this),46,46);
        gap(loading,12);
        label(loading,"Đang đọc hóa đơn…").setGravity(Gravity.CENTER);
        new Thread(()-> {
            try {
                InputImage input=InputImage.fromFilePath(getApplicationContext(),uri);
                TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
                recognizer.process(input).addOnCompleteListener(task->{
                    recognizer.close();
                    if (isDestroyed() || isFinishing()) return;
                    reading=null;
                    cleanPhoto();
                    if (!task.isSuccessful() || task.getResult().getText().trim().isEmpty()) {
                        start("Không tìm thấy chữ rõ ràng. Bạn thử chụp gần hơn hoặc nhập thủ công nhé.");
                        return;
                    }
                    String lines=rows(task.getResult());
                    result=lines.substring(0,Math.min(lines.length(),12000));
                    review();
                });
            } catch (IOException|RuntimeException ex) {
                runOnUiThread(()->{
                    if (isDestroyed() || isFinishing()) return;
                    reading=null;
                    cleanPhoto();
                    start("Không mở được ảnh. Bạn thử chọn một ảnh khác nhé.");
                });
            }
        },"receipt-reader").start();
    }

    // OCR can return item names and prices in separate blocks. Join lines at the same height.
    static String rows(Text text) {
        List<Text.Line> lines=new ArrayList<>();
        for (Text.TextBlock block:text.getTextBlocks()) for (Text.Line l:block.getLines()) {
            if (l.getBoundingBox()!=null) lines.add(l);
        }
        if (lines.isEmpty()) return text.getText();
        lines.sort(Comparator.comparingInt(l->l.getBoundingBox().centerY()));
        StringBuilder out=new StringBuilder();
        int i=0;
        while (i<lines.size()) {
            Rect ref=lines.get(i).getBoundingBox();
            int j=i+1;
            while (j<lines.size() && lines.get(j).getBoundingBox().centerY()-ref.centerY()<ref.height()*.55f) j++;
            List<Text.Line> row=lines.subList(i,j);
            row.sort(Comparator.comparingInt(l->l.getBoundingBox().left));
            for (Text.Line l:row) out.append(l.getText()).append(' ');
            out.append('\n');
            i=j;
        }
        return out.toString();
    }
    private void review() {
        content.removeAllViews();
        Entry draft=Receipt.parse(result, LocalDate.now());
        draft.category=db.catalog().suggest(draft.category,draft.note);
        LinearLayout box=card(content);
        heading(box,"Kiểm tra kết quả");
        gap(box,12);
        if (draft.amount==0) label(box,"Chưa xác định được tổng tiền. Nhập số tiền ở bước tiếp theo.");
        else add(box,fit(text(Money.format(draft.amount),28,GREEN,true),28),FILL,42);
        gap(box,6);
        add(box,text(draft.note,16,INK,true),FILL,WRAP);
        label(box,db.path(draft.category)+"  ·  "+draft.date.format(FULL_DATE));
        gap(box,16);
        if (draft.amount>0 && db.duplicateReceipt(draft)!=null) {
            TextView warning=add(box,text("Có thể trùng hóa đơn đã lưu. Kiểm tra lại ngày, cửa hàng và số tiền.",14,RED,true),FILL,WRAP);
            warning.setBackground(rounded(PINK,12));
            pad(warning,12,10);
            gap(box,12);
        }
        add(box,button("Kiểm tra và sửa giao dịch",GREEN,WHITE,()->launchEditor(draft)),FILL,WRAP);
        gap(box,10);
        add(box,button("Quét lại",MINT,GREEN,()->start(null)),FILL,WRAP);
        gap(content,14);
        LinearLayout raw=card(content);
        heading(raw,"Nội dung nhận diện");
        gap(raw,12);
        label(raw,result).setTextIsSelectable(true);
    }
    private void launchEditor(Entry e) {
        editor.launch(new Intent(this,EntryActivity.class).putExtra("entry",e));
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("text",result);
        if (reading!=null) state.putString("reading",reading.toString());
        if (photo!=null) state.putString("photo",photo.getAbsolutePath());
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        if (isFinishing()) cleanPhoto();
        super.onDestroy();
    }
}
