package com.example.ongtre;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class FeatureTest {
    @Test public void voiceExamples() {
        assertEquals("ăn sáng 35 nghìn",SpokenMoney.convert("ăn sáng ba mươi lăm nghìn"));
        assertEquals("lương 12 triệu 500 nghìn",SpokenMoney.convert("lương mười hai triệu năm trăm nghìn"));
        Entry entry=Interpreter.parse(SpokenMoney.convert("ăn sáng ba mươi lăm nghìn"),LocalDate.now()).drafts.get(0);
        assertEquals(-35000,entry.signed());
        assertEquals(Category.FOOD,entry.category);
    }
    @Test public void interestAndMaturity() {
        Book b=new Book(Book.DEPOSIT,"Tiết kiệm");
        b.amount=10000000; b.date="2024-01-31"; b.basisPoints=525; b.months=1;
        assertEquals(43750,b.interest());
        assertEquals(LocalDate.of(2024,2,29),b.maturity());
        b.months=12;
        assertEquals(525000,b.interest());
    }
    @Test public void partialParticipationAndRounding() {
        Book b=new Book(Book.TRIP,"Du lịch");
        b.members.addAll(Arrays.asList("An","Bảo","Chi"));
        Book.Movement first=new Book.Movement("Vé",100001,0);
        first.participants.addAll(Arrays.asList(0,1,2));
        Book.Movement second=new Book.Movement("Ăn trưa",30000,2);
        second.participants.addAll(Arrays.asList(1,2));
        b.movements.add(first); b.movements.add(second);
        assertArrayEquals(new long[]{66667,-48334,-18333},b.balances());
        List<Book.Transfer> transfers=b.transfers();
        assertEquals(2,transfers.size());
        assertEquals(48334,transfers.get(0).amount);
        assertEquals(18333,transfers.get(1).amount);
        assertTrue(TeamStore.valid(b));
        first.participants.add(1);
        assertFalse(TeamStore.valid(b));
    }
    @Test public void payerDoesNotHaveToParticipate() {
        Book b=new Book(Book.TRIP,"Đà Lạt");
        b.members.addAll(Arrays.asList("An","Bình","Chi"));
        Book.Movement m=new Book.Movement("Taxi",110001,2);
        m.participants.addAll(Arrays.asList(0,1));
        b.movements.add(m);
        assertArrayEquals(new long[]{-55001,-55000,110001},b.balances());
    }
    @Test public void fundingAndWithdrawal() {
        Book b=new Book(Book.GOAL,"Xe máy");
        b.movements.add(new Book.Movement("Gửi",500000,0));
        b.movements.add(new Book.Movement("Rút",-100000,0));
        assertEquals(400000,b.total());
    }
    @Test public void conflictDetection() {
        assertEquals(Reconcile.Decision.UPLOAD,Reconcile.decide(0,0,false));
        assertEquals(Reconcile.Decision.CURRENT,Reconcile.decide(6,6,false));
        assertEquals(Reconcile.Decision.UPLOAD,Reconcile.decide(6,6,true));
        assertEquals(Reconcile.Decision.DOWNLOAD,Reconcile.decide(2,5,false));
        assertEquals(Reconcile.Decision.CONFLICT,Reconcile.decide(2,5,true));
        assertEquals(Reconcile.Decision.CONFLICT,Reconcile.decide(5,0,false));
    }
}
