package com.example.ongtre;

import java.time.DateTimeException;
import java.time.LocalDate;

final class Receipt {
    static String shopKey(String text) {
        String key=Interpreter.normalize(text).replaceAll("[^a-z0-9]+","");
        return key.equals("hoadon") || key.equals("receipt") || key.equals("bill") ? "" : key;
    }

    static Entry parse(String text, LocalDate today) {
        Entry e = new Entry();
        e.source = "Hóa đơn";
        e.date = today;
        String[] lines = text.split("\\r?\\n");
        int best = 0;
        int pending = 0;
        for (String raw : lines) {
            String line = Interpreter.normalize(raw.trim()).replaceAll("\\s+", " ");
            if (line.isEmpty()) continue;
            if (line.matches(".*\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}.*")) {
                try {
                    LocalDate date = Interpreter.date(line, today);
                    if (!date.isAfter(today) && date.getYear()>=1900) e.date = date;
                } catch (DateTimeException ignored) { }
            }
            if (e.note.isEmpty() && line.length()>=3 && line.length()<=64 &&
                    line.matches(".*[a-z]{2,}.*") &&
                    !line.matches(".*(hoa don|receipt|bill|invoice|thanh toan|tong|total|ngay|tel|dia chi|mst|sdt|hotline|ma hd|so hd|phieu).*")) {
                e.note = raw.trim();
            }
            if (line.matches(".*(khach dua|khach tra|khach thanh toan|tien thua|tien du|tien mat|tra lai|tra khach|change|cash|discount|giam gia|tam tinh|sub *total|tong so luong).*")) {
                pending = 0;
                continue;
            }
            int priority = 0;
            if (line.matches(".*(phai (tra|thanh toan)|can (tra|thanh toan)|thuc tra|tong thanh toan|grand total|amount due|tong sau thue).*")) priority=4;
            else if (line.matches(".*(tong cong|tong tien|thanh tien|total|thanh toan).*")) priority=3;
            else if (line.matches(".*\\btong\\b.*")) priority=2;
            else if (pending>0 && line.matches("^(vnd\\s*)?[\\d., ₫d]+(vnd)?$")) priority=pending;
            pending=0;
            if (priority==0) continue;
            Money.Match match = Money.find(line);
            if (match==null) { pending=priority; continue; }
            if (priority >= best && (match.amount >= 1000 || match.hasUnit)) {
                best = priority;
                e.amount = match.amount;
            }
        }
        e.category = Category.detect(Interpreter.normalize(text),false);
        e.merchant=e.note;
        if (e.note.isEmpty()) e.note="Hóa đơn";
        return e;
    }
}
