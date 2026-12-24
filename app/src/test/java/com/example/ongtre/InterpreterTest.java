package com.example.ongtre;

import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class InterpreterTest {
    private final LocalDate today = LocalDate.of(2026, 1, 1);
    private Entry single(String s) {
        Interpreter.Reply result = Interpreter.parse(s, today);
        assertEquals(s + " " + result.message, 1, result.drafts.size());
        return result.drafts.get(0);
    }
    @Test public void expense() {
        Entry e = single("Ăn sáng 35k hôm qua");
        assertEquals(-35000, e.signed());
        assertEquals("Ăn sáng", e.note);
        assertEquals(Category.FOOD, e.category);
        assertEquals(today.minusDays(1), e.date);
    }
    @Test public void income() {
        Entry salary = single("nhận lương 12tr5");
        assertEquals(12500000, salary.signed());
        assertEquals(Category.SALARY, salary.category);
        assertEquals(1250000, single("thưởng 1,25 triệu").signed());
        assertEquals(120000, single("+120.000đ").signed());
        assertEquals(1500000, single("lương 1 triệu 500 nghìn").signed());
    }
    @Test public void numbers() {
        assertEquals(120000, Money.read("120.000 đ"));
        assertEquals(1234567, Money.read("1,234,567"));
        assertEquals(7500, Money.read("7.5k"));
        assertEquals(0, Money.read("-20k"));
        assertEquals(0, Money.read("10k 20k"));
        assertEquals(0, Money.read("0"));
        assertEquals(0, Money.read("1000000000000"));
        assertEquals(0, Money.read("50.25"));
    }
    @Test public void categories() {
        assertEquals(Category.TRAVEL, single("đổ xăng 100 nghìn").category);
        assertEquals(Category.STUDY, single("mua sách 120.000").category);
        assertEquals(Category.FOOD, single("Cà phê 35 ngàn").category);
        assertEquals(-50000, single("2 ly trà sữa 50k").signed());
        assertEquals(-45000, single("an trua 45k").signed());
        assertEquals(-500000, single("mua áo 500k").signed());
    }
    @Test public void calendar() {
        assertEquals(LocalDate.of(2025,12,25), single("25/12/2025 nhận lương 15tr").date);
        assertTrue(Interpreter.parse("xăng 20k ngày 31/02/2025",today).drafts.isEmpty());
        assertTrue(Interpreter.parse("ngày mai mua hoa 20k",today).drafts.isEmpty());
    }
    @Test public void multiple() {
        Interpreter.Reply reply = Interpreter.parse("Hôm qua cơm 35k; gửi xe 5k và lương 12tr",today);
        assertEquals(3, reply.drafts.size());
        assertEquals(today.minusDays(1), reply.drafts.get(1).date);
        assertEquals(-5000, reply.drafts.get(1).signed());
        assertEquals(12000000, reply.drafts.get(2).signed());
        assertTrue(Interpreter.parse("cơm 35k xăng 50k",today).drafts.isEmpty());
    }
    @Test public void missingAmount() {
        Interpreter.Reply ask = Interpreter.parse("mua sách",today);
        assertEquals("mua sách", ask.pending);
        assertTrue(ask.drafts.isEmpty());
        assertEquals(-45000, single(ask.pending + " 45k").signed());
        assertTrue(Interpreter.parse("hủy",today).drafts.isEmpty());
    }
}
