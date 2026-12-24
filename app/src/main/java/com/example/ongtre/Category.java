package com.example.ongtre;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

final class Category implements Serializable {
    private static final Map<String,Category> defaults = new LinkedHashMap<>();
    private static Category builtin(String key, boolean income, String title, String icon, int color, String keywords) {
        Category c = new Category(key, income, title, icon, color, keywords);
        defaults.put(key,c);
        return c;
    }
    static final Category FOOD = builtin("FOOD", false, "Ăn uống", "food", 0xffff9146, "an|uong|com|pho|bun|tra sua|banh|mi|cafe|ca phe|ca phe sua|coffee|cf|caphe|do an|nha hang|lau|tra da|bia|xoi|hu tieu|pizza|sua chua uong|che|nuoc ep");
    static final Category TRAVEL = builtin("TRAVEL", false, "Di chuyển", "car", 0xff428bf4, "xang|xe|grab|taxi|bus|di lai|di chuyen|gui xe|be bike|ve may bay|tau|gojek");
    static final Category SHOP = builtin("SHOP", false, "Mua sắm", "bag", 0xffec6896, "mua sam|sieu thi|quan ao|ao|giay|tui|shopee|lazada|di cho|tap hoa|my pham|winmart|coopmart");
    static final Category HOUSE = builtin("HOUSE", false, "Nhà cửa", "home", 0xff9675dd, "thue nha|tien nha|tien phong|nha tro|tien tro|noi that|chung cu|phong tro|nha cua");
    static final Category BILLS = builtin("BILLS", false, "Hóa đơn", "receipt", 0xff20afbe, "hoa don|dien|nuoc|wifi|internet|4g|5g|dien thoai|nap the|gas");
    static final Category FUN = builtin("FUN", false, "Giải trí", "game", 0xffef6959, "phim|game|du lich|choi|netflix|spotify|giai tri|concert|karaoke");
    static final Category HEALTH = builtin("HEALTH", false, "Sức khỏe", "heart", 0xffe3577b, "thuoc|benh|bac si|kham|y te|gym|suc khoe|benh vien");
    static final Category STUDY = builtin("STUDY", false, "Học tập", "book", 0xff5370cc, "hoc|sach|but|khoa hoc|van phong pham|hoc phi");
    static final Category OTHER = builtin("OTHER", false, "Chi khác", "dots", 0xff7a8e9b, "");
    static final Category SALARY = builtin("SALARY", true, "Tiền lương", "brief", 0xff0aaa83, "luong|salary|tien cong|cong thang");
    static final Category BONUS = builtin("BONUS", true, "Tiền thưởng", "gift", 0xffe5a01d, "thuong|bonus");
    static final Category GIFT = builtin("GIFT", true, "Được tặng", "gift", 0xffdb6795, "li xi|mung tuoi|duoc tang|duoc cho|me cho|bo cho|ba cho|qua tang");
    static final Category BUSINESS = builtin("BUSINESS", true, "Kinh doanh", "bag", 0xff538bda, "ban hang|ban duoc|kinh doanh|doanh thu|khach tra|freelance|lam them");
    static final Category INVEST = builtin("INVEST", true, "Đầu tư", "chart", 0xff7971da, "co tuc|lai suat|tien lai|dau tu");
    static final Category OTHER_IN = builtin("OTHER_IN", true, "Thu khác", "in", 0xff3ba698, "");

    final String title, icon;
    final int color;
    private final String words;
    private final String key;
    private final boolean income;
    Category(String key, boolean income, String title, String icon, int color, String words) {
        this.key = key;
        this.income = income;
        this.title = title;
        this.icon = icon;
        this.color = color;
        this.words = words;
    }
    boolean income() { return income; }
    String name() { return key; }
    static Category[] values() { return defaults.values().toArray(new Category[0]); }
    static Category builtin(String key) { return defaults.get(key); }
    @Override public boolean equals(Object o) { return o instanceof Category && key.equals(((Category)o).key); }
    @Override public int hashCode() { return key.hashCode(); }

    static Category detect(String text, boolean income) {
        String padded = " " + text.replaceAll("[^a-z0-9]+", " ") + " ";
        for (Category c : values()) {
            if (c.income() != income || c.words.isEmpty()) continue;
            for (String term : c.words.split("\\|")) {
                if (padded.contains(" " + term + " ")) return c;
            }
        }
        if (!income && padded.contains(" mua ")) return SHOP;
        return income ? OTHER_IN : OTHER;
    }
}
