package com.example.ongtre;

import android.content.Intent;
import android.database.Cursor;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="vi-rVN",shadows=AndroidLocalTest.Session.class)
public class TransactionFlowsTest {
    private Ledger db;
    private final LocalDate today=LocalDate.now();

    @Before public void setUp() {
        AndroidLocalTest.Session.id="";
        assertNull(Ledger.current(RuntimeEnvironment.getApplication()));
        AndroidLocalTest.Session.id="transactions";
        db=Ledger.current(RuntimeEnvironment.getApplication());
    }
    private Entry add(String key,long amount,LocalDate date,long wallet) {
        Entry e=new Entry();
        e.category=db.resolve(key); e.date=date; e.amount=amount; e.wallet=wallet;
        db.save(e);
        return e;
    }
    private Entry transfer(long amount) {
        Entry e=new Entry();
        e.category=Category.TRANSFER;
        e.source="Chuyển ví"; e.wallet=1; e.destination=2; e.amount=amount;
        db.save(e);
        return e;
    }
    private void sample() {
        add("SALARY",5000000,today,1);
        add("BORROW",2000000,today,1);
        add("REPAY",500000,today,1);
        add("FOOD_CAFE",40000,today,1);
        add("FOOD_SNACK",60000,today,1);
        add("TRAVEL_FUEL",200000,today,1);
        db.setBudget(YearMonth.now(),1000000);
    }
    private int count(TransactionFilter f) {
        try(Cursor c=f.open(db)) { return c.getCount(); }
    }

    @Test public void loanPrincipalChangesWalletButNeverBudget() {
        sample();
        Summary s=new Summary(db.month(YearMonth.now()));
        assertEquals(6200000,db.wallets().get(0).balance);
        assertEquals(5000000,s.income);
        assertEquals(300000,s.spending);
        assertEquals(700000,db.budget(YearMonth.now())-s.spending);
        assertEquals(500000,s.usedBy(Category.REPAY));
        assertEquals(100000,s.usedBy(Category.FOOD));
        assertFalse(s.totals.containsKey(Category.REPAY));
        Category an=db.catalog().save(null,Category.LEND,Category.DEBT,"An","👤");
        add(an.name(),200000,today,1);
        add("COLLECT",30000,today,2);
        add("OTHER_INTEREST",10000,today,1);
        assertArrayEquals(new long[]{1500000,170000},db.outstanding(today));
        assertEquals(310000,new Summary(db.month(YearMonth.now())).spending);
        TransactionFilter f=new TransactionFilter();
        f.kind=TransactionFilter.DEBT;
        assertEquals(4,count(f));
        f.category=Category.LEND.name();
        assertEquals(1,count(f));
    }

    @Test public void transferEditsDeleteAndSnapshotHaveOneHistoryItem() throws Exception {
        sample();
        int events=db.history(99).size();
        Entry e=transfer(500000);
        assertEquals(5700000,db.wallets().get(0).balance);
        assertEquals(500000,db.wallets().get(1).balance);
        assertEquals(events+1,db.history(99).size());
        assertEquals(300000,new Summary(db.month(YearMonth.now())).spending);
        TransactionFilter f=new TransactionFilter();
        f.kind=TransactionFilter.TRANSFER;
        f.wallet=2;
        assertEquals(1,count(f));
        e.destination=1;
        assertThrows(IllegalArgumentException.class,()->db.save(e));
        assertEquals(2,db.find(e.id).destination);
        assertTrue(db.saveWallet(0,"Ví phụ",0));
        e.destination=db.wallets().get(3).id; e.amount=100000;
        db.save(e);
        assertFalse(db.removeWallet(e.destination));
        assertEquals(0,db.wallets().get(1).balance);
        assertEquals(6100000,db.wallets().get(0).balance);
        assertEquals(100000,db.wallets().get(3).balance);
        try(Ledger copy=new Ledger(RuntimeEnvironment.getApplication(),"transferCopy")) {
            Snapshot saved=Snapshot.capture(db,Snapshot.Version.read(db));
            Snapshot.unpack(saved.pack()).restore(copy,Snapshot.Version.read(copy),1);
            assertEquals(7,saved.count());
            assertEquals(e.destination,copy.find(e.id).destination);
            assertEquals(100000,copy.wallets().get(3).balance);
            assertEquals(6100000,copy.wallets().get(0).balance);
        }
        db.delete(e.id);
        assertEquals(6200000,db.wallets().get(0).balance);
        assertTrue(db.removeWallet(e.destination));
    }

    @Test public void questionUsesSameCategoryAndPeriodAsResults() {
        sample();
        add("FOOD_CAFE",50000,LocalDate.of(2022,2,2),2);
        ChatStats result=ChatStats.answer(db,"Tháng này mình chi cà phê bao nhiêu?",today);
        assertTrue(result.answer,result.answer.contains(Money.format(40000)));
        assertEquals(1,count(result.query));
        result=ChatStats.answer(db,"Tháng này chi ăn uống bao nhiêu?",today);
        assertTrue(result.answer,result.answer.contains(Money.format(100000)));
        assertEquals(2,count(result.query));
        result=ChatStats.answer(db,"Tháng 2/2022 tôi chi cafe từ ngân hàng bao nhiêu?",today);
        assertEquals(2,result.query.wallet);
        assertEquals(1,count(result.query));
        assertEquals(LocalDate.of(2022,2,1),result.query.from);
        assertTrue(result.answer,result.answer.contains(Money.format(50000)));
        assertEquals(0,count(ChatStats.answer(db,"Năm 2022 chi cà phê ví tiền mặt bao nhiêu?",today).query));
        assertEquals(1,count(ChatStats.answer(db,"Ngày 02/02/2022 chi ca phe bao nhieu?",today).query));
        assertEquals(3,count(ChatStats.answer(db,"Tuần này tổng chi bao nhiêu?",today).query));
        assertEquals(1,count(ChatStats.answer(db,"Tổng thu hôm nay",today).query));
        assertEquals(4,count(ChatStats.answer(db,"Thống kê tháng này",today).query));
        assertNull(ChatStats.answer(db,"Ngày 31/02/2022 chi bao nhiêu?",today).query);
        assertTrue(ChatStats.answer(db,"Số dư ngân hàng bao nhiêu?",today).answer.contains(Money.format(-50000)));
    }

    @Test public void synonymsChooseChildAndIgnoreArchivedItems() {
        Entry draft=Interpreter.parse("đổ xăng 70k",today).drafts.get(0);
        assertEquals("TRAVEL_FUEL",db.catalog().suggest(draft.category,draft.note).name());
        assertEquals("FOOD_CAFE",db.catalog().suggest(Category.FOOD,"cf đầu ngày").name());
        assertEquals("FOOD_MEAL",db.catalog().suggest(Category.FOOD,"Ăn sáng").name());
        db.catalog().archive(db.resolve("TRAVEL_FUEL"),true);
        assertEquals(Category.TRAVEL,db.catalog().suggest(draft.category,draft.note));
        assertEquals(Category.REPAY,Interpreter.parse("trả nợ 500k",today).drafts.get(0).category);
        assertEquals(Category.BORROW,Interpreter.parse("đi vay 2tr",today).drafts.get(0).category);
        assertEquals("OTHER_INTEREST",Interpreter.parse("trả lãi vay 50k",today).drafts.get(0).category.name());
    }

    @Test public void receiptsCompareMerchantDateAmountAndExcludeSelf() throws Exception {
        Entry first=Receipt.parse("CÀ PHÊ XANH\nTổng cộng 40.000 đ",today);
        first.note="Gặp bạn";
        db.save(first);
        assertNull(db.duplicateReceipt(first));
        Entry again=Receipt.parse("Ca phe XANH!\nTổng cộng 40.000 đ",today);
        assertEquals(first.id,db.duplicateReceipt(again).id);
        again.amount++;
        assertNull(db.duplicateReceipt(again));
        again.amount--;again.date=today.minusDays(1);
        assertNull(db.duplicateReceipt(again));
        again.date=today; again.merchant="Quán khác";
        assertNull(db.duplicateReceipt(again));
        try(Ledger copy=new Ledger(RuntimeEnvironment.getApplication(),"receiptCopy")) {
            Snapshot.unpack(Snapshot.capture(db,Snapshot.Version.read(db)).pack()).restore(copy,Snapshot.Version.read(copy),1);
            assertEquals("CÀ PHÊ XANH",copy.find(first.id).merchant);
        }
    }

    private View find(View root,String key) {
        if (key.equals(root.getContentDescription()) || (root instanceof ListView && key.equals("list"))) return root;
        if (root instanceof TextView && key.contentEquals(((TextView)root).getText())) return root;
        if (root instanceof EditText && key.equals(((EditText)root).getHint())) return root;
        if (root instanceof ViewGroup) {
            ViewGroup vg=(ViewGroup)root;
            for(int i=0;i<vg.getChildCount();i++) {
                View v=find(vg.getChildAt(i),key);
                if(v!=null)return v;
            }
        }
        return null;
    }

    @Test public void reportOpensOnlyTheItemsCountedInThatRow() {
        Entry parent=add(Category.FOOD.name(),15000,today,1);
        add("FOOD_CAFE",40000,today,1);
        add(Category.FOOD.name(),10000,today.minusMonths(1),1);
        try(var controller=Robolectric.buildActivity(MainActivity.class,new Intent().putExtra("tab",2)).setup()) {
            MainActivity activity=controller.get();
            View label=find(activity.root,db.path(Category.FOOD));
            assertNotNull(label);
            View row=(View)label.getParent().getParent();
            assertTrue(row.performClick());
            ListView list=(ListView)find(activity.root,"list");
            assertEquals(1,list.getCount());
            assertEquals(parent.id,list.getItemIdAtPosition(0));
        }
        assertEquals(2,count(ChatStats.answer(db,"Tháng này chi ăn uống bao nhiêu?",today).query));
    }

    @Test public void historyScrollsTo2022AndRestoresPosition() {
        Entry old=add("FOOD_CAFE",10000,LocalDate.of(2022,1,12),1);
        for (int i=0;i<105;i++) add("TRAVEL_FUEL",1000+i,today,1);
        try(var controller=Robolectric.buildActivity(MainActivity.class,new Intent().putExtra("tab",1)).setup()) {
            MainActivity activity=controller.get();
            assertNotNull(find(activity.root,"Tất cả thời gian"));
            ListView list=(ListView)find(activity.root,"list");
            assertEquals(106,list.getCount());
            assertTrue(list.getChildCount()<list.getCount());
            assertEquals(old.id,list.getItemIdAtPosition(105));
            list.setSelection(105);
            shadowOf(Looper.getMainLooper()).idle();
            assertNotNull(find(activity.root,"12/01/2022"));
            assertNull(find(activity.root,"Xem thêm"));
            controller.recreate();
            activity=controller.get();
            shadowOf(Looper.getMainLooper()).idle();
            assertNotNull(find(activity.root,"12/01/2022"));
            find(activity.root,"Chi").performClick();
            assertEquals(106,((ListView)find(activity.root,"list")).getCount());
        }
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()) {
            try(EntryTimeline search=new EntryTimeline(controller.get(),db.wallets(),new TransactionFilter(),"ca phe")) {
                assertEquals(1,search.getCount());
                assertEquals(old.id,search.getItemId(0));
            }
        }
    }

    @Test public void transactionUIWarnsBeforeResavingReceipt() {
        Entry receipt=Receipt.parse("Cà phê xanh\nTổng cộng 40.000 đ",today);
        db.save(receipt);
        receipt.id=0;
        try(var controller=Robolectric.buildActivity(EntryActivity.class,new Intent().putExtra("entry",receipt)).setup()) {
            EntryActivity screen=controller.get();
            find(screen.root,"Lưu giao dịch").performClick();
            assertEquals(1,count(new TransactionFilter()));
            AlertDialog warning=(AlertDialog)ShadowDialog.getLatestDialog();
            warning.getButton(-2).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1,count(new TransactionFilter()));
            find(screen.root,"Lưu giao dịch").performClick();
            ((AlertDialog)ShadowDialog.getLatestDialog()).getButton(-1).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(2,count(new TransactionFilter()));
        }
    }

    @Test public void transferScreenSavesAndChatLinksToFilteredList() {
        sample();
        try(var controller=Robolectric.buildActivity(TransferActivity.class).setup()) {
            TransferActivity screen=controller.get();
            ((EditText)find(screen.root,"0")).setText("100000");
            find(screen.root,"Lưu chuyển ví").performClick();
            assertEquals(100000,db.wallets().get(1).balance);
        }
        try(var controller=Robolectric.buildActivity(ChatActivity.class).setup()) {
            ChatActivity screen=controller.get();
            ((EditText)find(screen.root,"Nhập khoản thu hoặc chi…")).setText("Tháng này chi cà phê bao nhiêu?");
            find(screen.root,"Gửi").performClick();
            find(screen.root,"Xem giao dịch  ›").performClick();
            Intent intent=shadowOf(screen).getNextStartedActivity();
            try(var result=Robolectric.buildActivity(MainActivity.class,intent).setup()) {
                assertEquals(1,((ListView)find(result.get().root,"list")).getCount());
            }
        }
    }
}
