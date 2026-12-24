package com.example.ongtre;

import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class ReceiptTest {
    private final LocalDate today=LocalDate.of(2026,12,24);
    @Test public void excludesCashAndChange() {
        Entry e=Receipt.parse("CA PHE XANH\nNgày 10/10/2026\nTạm tính 62.000\nTổng cộng 65.000 đ\nTiền khách đưa 100.000\nTiền thừa 35.000",today);
        assertEquals(65000,e.amount);
        assertEquals("CA PHE XANH",e.note);
        assertEquals(LocalDate.of(2026,10,10),e.date);
        assertEquals(Category.FOOD,e.category);
    }
    @Test public void prioritizeDue() {
        Entry e=Receipt.parse("SIÊU THỊ\nTổng tiền 540.000\nGIẢM GIÁ: 40.000\nPhải thanh toán: 500,000 VND\nTổng số lượng 20",today);
        assertEquals(500000,e.amount);
        assertEquals(Category.SHOP,e.category);
    }
    @Test public void nextLine() {
        assertEquals(124000,Receipt.parse("BILL\nTONG CONG\n124,000\nCASH 200,000",today).amount);
    }
    @Test public void lowConfidence() {
        assertEquals(0,Receipt.parse("SĐT 0987123456\nSố HD 555555\nCơm gà 55,000\nTiền mặt 100.000",today).amount);
    }
    @Test public void math() {
        Entry expense=Receipt.parse("TOTAL 65,000",today);
        Entry income=Interpreter.parse("lương 12tr5",today).drafts.get(0);
        Summary s=new Summary(java.util.Arrays.asList(expense,income));
        assertEquals(12435000,s.income-s.spending);
        assertEquals(2,s.totals.size());
    }
}
