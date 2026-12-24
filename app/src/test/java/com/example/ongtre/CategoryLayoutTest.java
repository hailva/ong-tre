package com.example.ongtre;

import android.graphics.Bitmap;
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
