package com.example.ongtre;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

final class Category implements Serializable {
    private static final Map<String,Category> defaults = new LinkedHashMap<>();
    private static Category builtin(String key, boolean income, String title, String icon, int color, String symbol, String keywords) {
        Category c = new Category(key, income, title, icon, color, keywords, "", symbol, false);
        defaults.put(key,c);
        return c;
    }
    static final Category FOOD = builtin("FOOD", false, "Ăn uống", "food", 0xffff9146, "🍎", "an|uong|com|pho|bun|tra sua|banh|mi|cafe|ca phe|ca phe sua|coffee|cf|caphe|do an|nha hang|lau|tra da|bia|xoi|hu tieu|pizza|sua chua uong|che|nuoc ep");
    static final Category BILLS = builtin("BILLS", false, "Dịch vụ sinh hoạt", "receipt", 0xff20afbe, "💡", "hoa don|dien|nuoc|wifi|internet|4g|5g|dien thoai|nap the|gas");
    static final Category TRAVEL = builtin("TRAVEL", false, "Đi lại", "car", 0xff428bf4, "📍", "xang|xe|grab|taxi|bus|di lai|di chuyen|gui xe|be bike|ve may bay|tau|gojek");
    static final Category SHOP = builtin("SHOP", false, "Mua sắm", "bag", 0xffec6896, "🛍️", "mua sam|sieu thi|quan ao|ao|giay|tui|shopee|lazada|di cho|tap hoa|my pham|winmart|coopmart");
    static final Category HOUSE = builtin("HOUSE", false, "Nhà cửa", "home", 0xff9675dd, "🏠", "thue nha|tien nha|tien phong|nha tro|tien tro|noi that|chung cu|phong tro|nha cua");
    static final Category FUN = builtin("FUN", false, "Giải trí", "game", 0xffef6959, "🎵", "phim|game|du lich|choi|netflix|spotify|giai tri|concert|karaoke");
    static final Category HEALTH = builtin("HEALTH", false, "Sức khỏe", "heart", 0xffe3577b, "❤️", "thuoc|benh|bac si|kham|y te|gym|suc khoe|benh vien");
    static final Category STUDY = builtin("STUDY", false, "Học tập", "book", 0xff5370cc, "📚", "hoc|sach|but|khoa hoc|van phong pham|hoc phi");
    static final Category OTHER = builtin("OTHER", false, "Chi khác", "dots", 0xff7a8e9b, "📦", "");
    static final Category SALARY = builtin("SALARY", true, "Tiền lương", "brief", 0xff0aaa83, "💵", "luong|salary|tien cong|cong thang");
    static final Category CASH_IN = builtin("CASH_IN",true,"Tiền vào","in",0xff0aaa83,"💸","");
    static final Category ALLOWANCE = builtin("ALLOWANCE",true,"Trợ cấp từ ba mẹ","in",0xff4779ca,"👪","tro cap");
    static final Category INTEREST = builtin("INTEREST",true,"Lãi tiết kiệm","in",0xffdb6795,"🐷","lai tiet kiem");
    static final Category BONUS = builtin("BONUS", true, "Tiền thưởng", "gift", 0xffe5a01d, "🏅", "thuong|bonus");
    static final Category INTEREST_INCOME = builtin("INTEREST_INCOME",true,"Tiền lãi","in",0xff4673cb,"💰","tien lai");
    static final Category GIFT = builtin("GIFT", true, "Được tặng", "gift", 0xffdb6795, "🎁", "li xi|mung tuoi|duoc tang|duoc cho|me cho|bo cho|ba cho|qua tang");
    static final Category BUSINESS = builtin("BUSINESS", true, "Kinh doanh", "bag", 0xff538bda, "💼", "ban hang|ban duoc|kinh doanh|doanh thu|khach tra|freelance|lam them");
    static final Category INVEST = builtin("INVEST", true, "Đầu tư", "chart", 0xff7971da, "📈", "co tuc|lai suat|dau tu");
    static final Category OTHER_IN = builtin("OTHER_IN", true, "Thu khác", "in", 0xff3ba698, "💰", "");
    static final Category LEND = builtin("LEND",false,"Cho vay","out",0xff20afbe,"🤝","");
    static final Category BORROW = builtin("BORROW",true,"Đi vay","in",0xffe5a01d,"👛","");
    static final Category COLLECT = builtin("COLLECT",true,"Thu nợ","in",0xff0aaa83,"💵","");
    static final Category REPAY = builtin("REPAY",false,"Trả nợ","out",0xffe3577b,"💰","");

    // Internal transfers are never offered as an expense in the category picker.
    static final Category TRANSFER = new Category("WALLET_TRANSFER",false,"Chuyển ví","wallet",
            0xff4779ca,"","","🔄",false);

    // Stable IDs are also used by entries, limits and templates on other devices.
    private static void child(Category parent, String id, String label, String symbol) {
        String key = parent.name()+"_"+id;
        defaults.put(key,new Category(key,parent.income,label,parent.icon,parent.color,"",parent.name(),symbol,false));
    }
    static {
        child(FOOD,"SNACK","Ăn vặt","🍜");
        child(FOOD,"MEAL","Ăn uống hằng ngày","🍱");
        child(FOOD,"CAFE","Cà phê","☕");
        child(FOOD,"MARKET","Đi chợ / siêu thị","🛒");
        child(BILLS,"NET","Internet","📡");
        child(BILLS,"POWER","Điện nước","🔌");
        child(BILLS,"PHONE","Điện thoại","📱");
        child(BILLS,"GAS","Gas","🔥");
        child(BILLS,"PARK","Giữ xe","🛵");
        child(TRAVEL,"FUEL","Xăng xe","⛽");
        child(TRAVEL,"INSURANCE","Bảo hiểm xe","🛡️");
        child(TRAVEL,"PARK","Đỗ xe","🅿️");
        child(TRAVEL,"WASH","Rửa xe","🚿");
        child(TRAVEL,"BUS","Xe buýt","🚌");
        child(TRAVEL,"TAXI","Taxi / xe ôm","🚕");
        child(TRAVEL,"REPAIR","Bảo dưỡng xe","🔧");
        child(TRAVEL,"TICKET","Vé tàu, máy bay","✈️");
        child(SHOP,"CLOTHES","Quần áo","👕");
        child(SHOP,"SHOES","Giày dép","👟");
        child(SHOP,"BEAUTY","Mỹ phẩm","💄");
        child(SHOP,"TECH","Đồ điện tử","💻");
        child(HOUSE,"RENT","Tiền thuê nhà","🏡");
        child(HOUSE,"FURNITURE","Nội thất","🛋️");
        child(HOUSE,"REPAIR","Sửa nhà","🔨");
        child(HOUSE,"TOOLS","Đồ gia dụng","🍳");
        child(FUN,"PLAY","Vui chơi","🎮");
        child(FUN,"MOVIE","Xem phim","🎬");
        child(FUN,"MUSIC","Âm nhạc","🎧");
        child(FUN,"TRIP","Du lịch","🏖️");
        child(HEALTH,"DOCTOR","Khám bệnh","🏥");
        child(HEALTH,"DRUG","Thuốc","💊");
        child(HEALTH,"GYM","Thể thao","⚽");
        child(HEALTH,"INSURANCE","Bảo hiểm y tế","🛡️");
        child(STUDY,"FEES","Học phí","🎓");
        child(STUDY,"BOOKS","Sách vở","📖");
        child(STUDY,"COURSE","Khóa học","📝");
        child(STUDY,"PEN","Dụng cụ học tập","✏️");
        child(OTHER,"INTEREST","Lãi vay","💳");
        child(OTHER,"FEE","Phí chuyển tiền","💸");
        child(OTHER,"GIFT","Quà tặng","🎁");
        child(OTHER,"PET","Thú cưng","🐾");
        child(OTHER,"CHARITY","Từ thiện","💗");
    }

    static final int EXPENSE=0, INCOME=1, DEBT=2;
    final String title, icon, parentId, symbol;
    final boolean archived;
    final int color;
    private final String words;
    private final String key;
    private final boolean income;
    Category(String key, boolean income, String title, String icon, int color, String words,
                     String parentId, String symbol, boolean archived) {
        this.parentId = parentId;
        this.symbol = symbol;
        this.archived = archived;
        this.key = key;
        this.income = income;
        this.title = title;
        this.icon = icon;
        this.color = color;
        this.words = words;
    }
    String groupId() { return child() ? parentId : key; }
    boolean child() { return !parentId.isEmpty(); }
    int tab() {
        String root = child() ? parentId : key;
        if (root.equals(LEND.key) || root.equals(BORROW.key) || root.equals(COLLECT.key) || root.equals(REPAY.key))
            return DEBT;
        return income ? INCOME : EXPENSE;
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
