package com.example.ongtre;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.concurrent.TimeUnit;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FlowTest {
    private Ledger signedInTestLedger() {
        String expected=androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("testUid","");
        org.junit.Assume.assumeTrue("Dùng tài khoản thử riêng và truyền testUid",
                !expected.isEmpty() && expected.equals(Cloud.uid()));
        return Ledger.current(ApplicationProvider.getApplicationContext());
    }

    @Test public void signedOutUserCanOnlySignInOrRegister() {
        org.junit.Assume.assumeTrue(Cloud.uid().isEmpty() && Cloud.configured());
        assertNull(Ledger.current(ApplicationProvider.getApplicationContext()));
        try (ActivityScenario<AccountActivity> ignored=ActivityScenario.launch(AccountActivity.class)) {
            onView(withText("Chưa có tài khoản? Đăng ký")).perform(click());
            onView(withText("Tạo tài khoản")).check(matches(isDisplayed()));
        }
    }

    @Test public void chatAsksThenSavesOnlyAfterConfirmation() {
        Ledger db=signedInTestLedger();
        String marker="Mua sách " + Long.toHexString(System.nanoTime()).replaceAll("[0-9]","a");
        try (ActivityScenario<ChatActivity> ignored=ActivityScenario.launch(ChatActivity.class)) {
            int size=db.month(YearMonth.now()).size();
            onView(isAssignableFrom(EditText.class)).perform(replaceText(marker));
            onView(withContentDescription("Gửi")).perform(click());
            onView(withSubstring("bao nhiêu tiền")).check(matches(isDisplayed()));
            onView(isAssignableFrom(EditText.class)).perform(replaceText("45k"));
            onView(withContentDescription("Gửi")).perform(click());
            onView(withText("45.000 ₫")).check(matches(isDisplayed()));
            assertEquals(size,db.month(YearMonth.now()).size());
            onView(withText("Lưu")).perform(click());
            Entry saved=db.month(YearMonth.now()).get(0);
            assertEquals(marker,saved.note);
            assertEquals(-45000,saved.signed());
            assertEquals(Category.STUDY,saved.category);
            assertEquals(size+1,db.month(YearMonth.now()).size());
        } finally {
            for (Entry e:db.month(YearMonth.now())) if (e.note.equals(marker)) db.delete(e.id);
        }
    }

    @Test public void walletBalancesFollowChanges() {
        Ledger db=signedInTestLedger();
        long cash=db.wallets().get(0).balance;
        Entry e=Interpreter.parse("ăn sáng 35k",LocalDate.now()).drafts.get(0);
        try {
            db.save(e);
            assertEquals(cash-35000,db.wallets().get(0).balance);
            e.category=Category.BONUS;
            db.save(e);
            assertEquals(cash+35000,db.wallets().get(0).balance);
            assertEquals(e.amount,db.find(e.id).amount);
        } finally { if (e.id>0) db.delete(e.id); }
        assertEquals(cash,db.wallets().get(0).balance);
    }

    @Test public void offlineOcrReadsReceiptImage() throws Exception {
        Bitmap sample=Bitmap.createBitmap(900,600,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(sample);
        c.drawColor(Color.WHITE);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.BLACK);
        p.setTextSize(46);
        c.drawText("COFFEE SHOP",60,90,p);
        c.drawText("Espresso",60,200,p);
        c.drawText("55,000",620,200,p);
        c.drawText("TOTAL",60,355,p);
        c.drawText("55,000 VND",590,355,p);
        c.drawText("CASH",60,470,p);
        c.drawText("100,000",620,470,p);
        TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        try {
            Text text=Tasks.await(recognizer.process(InputImage.fromBitmap(sample,0)),40,TimeUnit.SECONDS);
            String lines=ScanActivity.rows(text);
            assertEquals(lines,55000,Receipt.parse(lines,LocalDate.now()).amount);
        } finally { recognizer.close(); sample.recycle(); }
    }
}
