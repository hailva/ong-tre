package com.example.ongtre;

import java.io.Serializable;
import java.time.LocalDate;

final class Entry implements Serializable {
    long id, amount;
    long wallet = 1;
    Category category = Category.FOOD;
    LocalDate date = LocalDate.now();
    String note = "";
    String source = "Thủ công";

    long signed() { return category.income() ? amount : -amount; }
    String title() { return note.isEmpty() ? category.title : note; }
}
