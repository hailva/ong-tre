package com.example.ongtre;

import android.graphics.Bitmap;
import android.content.Intent;
import android.widget.EditText;
import java.time.LocalDate;
import java.time.YearMonth;
import org.robolectric.RuntimeEnvironment;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="vi-rVN-w412dp-h900dp-xhdpi", shadows=AndroidLocalTest.Session.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CategoryLayoutTest {
    @Test public void renderCategoryScreens() throws IOException {
        AndroidLocalTest.Session.id="categoryLayout";
        try (var controller=Robolectric.buildActivity(EntryActivity.class).setup()) {
            render(controller.get(),"entry");
        }
        try (var controller=Robolectric.buildActivity(CategoryActivity.class).setup()) {
            CategoryActivity screen=controller.get();
            render(screen,"expense");
            assertTrue(clickTab(screen.root,"Thu tiền"));
            render(screen,"income");
            // Only the isolated Robolectric ledger receives this example.
            Category friend=screen.db.catalog().save(null,Category.REPAY,Category.DEBT,"Bạn An","👤");
            Entry repayment=new Entry();
            repayment.amount=50000;
            repayment.category=friend;
            screen.db.save(repayment);
            assertTrue(clickTab(screen.root,"Vay nợ"));
            render(screen,"debt");
            assertTrue(clickTab(screen.root,"Chi tiền"));
            assertTrue(clickTab(screen.root,"Sửa"));
            render(screen,"edit");
        }
    }

    private void example(Ledger db,String key,long amount,String note,LocalDate day) {
        Entry e=new Entry();
        e.amount=amount;
        e.note=note;
        e.date=day;
        e.category=db.resolve(key);
        db.save(e);
    }

    @Test public void transactionPreviews() throws IOException {
        AndroidLocalTest.Session.id="transaction-previews";
        Ledger db=Ledger.current(RuntimeEnvironment.getApplication());
        LocalDate today=LocalDate.now();
        example(db,"SALARY",5000000,"Lương tháng",today);
        example(db,"BORROW",2000000,"Vay của An",today);
        example(db,"REPAY",500000,"Trả gốc cho An",today);
        example(db,"FOOD_CAFE",40000,"Cà phê",today);
        example(db,"FOOD_SNACK",60000,"Ăn vặt",today);
        example(db,"TRAVEL_FUEL",200000,"Đổ xăng",today);
        db.setBudget(YearMonth.now(),1000000);
        for (int tab:new int[]{0,2,3,1}) {
            if(tab==1) {
                example(db,"STUDY_FEES",250000,"Học phí",LocalDate.of(2022,1,12));
                example(db,"FOOD_CAFE",25000,"Cà phê sáng",LocalDate.of(2023,4,10));
                Entry e=new Entry();
                e.category=Category.TRANSFER;
                e.destination=2; e.amount=500000; e.source="Chuyển ví";db.save(e);
            }
            try(var screen=Robolectric.buildActivity(MainActivity.class,new Intent().putExtra("tab",tab)).setup()) {
                render(screen.get(),new String[]{"overview","timeline","report","wallet"}[tab]);
            }
        }
        try (var activity=Robolectric.buildActivity(TransferActivity.class).setup()) {
            render(activity.get(),"transfer");
        }
        try (var activity=Robolectric.buildActivity(ChatActivity.class).setup()) {
            ChatActivity chat=activity.get();
            ViewGroup composer=(ViewGroup)chat.root.getChildAt(chat.root.getChildCount()-1);
            EditText input=null;
            for(int i=0;i<composer.getChildCount();i++)
                if(composer.getChildAt(i) instanceof EditText) input=(EditText)composer.getChildAt(i);
            assertNotNull(input);
            for (String message:new String[]{"Tháng này mình chi cà phê bao nhiêu?","Hôm qua cà phê 40k; đổ xăng 70k"}) {
                input.setText(message);
                composer.getChildAt(composer.getChildCount()-1).performClick();
            }
            render(chat,"chat");
        }
    }

    private boolean clickTab(View v,String name) {
        if (v instanceof TextView && name.contentEquals(((TextView)v).getText())) return v.performClick();
        if (v instanceof ViewGroup) {
            ViewGroup row=(ViewGroup)v;
            for (int i=0;i<row.getChildCount();i++) if (clickTab(row.getChildAt(i),name)) return true;
        }
        return false;
    }

    // Draw the real Android view hierarchy with a clean, local test account.
    private void render(Screen screen,String name) throws IOException {
        ViewGroup root=screen.root;
        int width=screen.dp(412),height=screen.dp(900);
        root.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        root.layout(0,0,width,height);
        assertEquals(width,root.getWidth());
        assertTrue(root.getChildAt(0).getHeight()>=screen.dp(48));
        assertTrue(root.getChildAt(root.getChildCount()-1).getBottom()<=height);
        Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));
        File dir=new File("build/reports/categories");
        assertTrue(dir.isDirectory() || dir.mkdirs());
        try (FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))) {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        image.recycle();
    }
}
