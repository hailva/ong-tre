package com.example.ongtre;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** Phrases shared by chat, voice input, receipt review and category lookup. */
final class FinanceTerms {
    private static final Map<String,String[]> TERMS=new LinkedHashMap<>();
    static {
        add("TRAVEL_FUEL","xang","do xang","mua xang","tien xang","bom xang","nhien lieu");
        add("TRAVEL_TAXI","grab","taxi","xe om","be bike","xanh sm");
        add("TRAVEL_BUS","xe buyt","xe bus","bus");
        add("TRAVEL_REPAIR","sua xe","thay nhot");
        add("TRAVEL_TICKET","ve may bay","ve tau");
        add("FOOD_CAFE","ca phe","cafe","ca fe","coffee","caphe","cf");
        add("FOOD_MEAL","an sang","an trua","an toi","com trua","com toi","com sang","an com","an pho","an bun");
        add("FOOD_MARKET","di cho","sieu thi","winmart","coopmart");
        add("FOOD_SNACK","an vat","tra sua","banh trang","banh ngot");
        add("BILLS_NET","internet","wifi","wi fi","tien mang","cuoc mang");
        add("BILLS_POWER","tien dien","tien nuoc","hoa don dien","hoa don nuoc");
        add("BILLS_PHONE","nap the","cuoc dien thoai","nap dien thoai");
        add("BILLS_PARK","gui xe","phi gui xe");
        add("HOUSE_RENT","tien nha","tien tro","tien phong","thue tro","thue nha");
        add("STUDY_FEES","hoc phi","tien hoc");
        add("HEALTH_DOCTOR","kham benh","kham bac si");
        add("HEALTH_DRUG","mua thuoc","tien thuoc");
        add("FUN_MOVIE","xem phim","ve phim");
        add("OTHER_INTEREST","tien lai vay","tra lai vay","lai khoan vay","tra lai ngan hang");
        add("SALARY","luong");
        add("BONUS","thuong");
        add("TRAVEL","di chuyen");
        add("BILLS","hoa don");
        add("BORROW","muon tien","tien vay","vay cua");
        add("REPAY","tra goc","tra tien vay");
    }
    private static void add(String key,String... terms) { TERMS.put(key,terms); }
    static String words(String input) {
        return " "+Interpreter.normalize(input).replaceAll("[^a-z0-9]+"," ").trim()+" ";
    }
    static int match(String text,Category category) {
        String label=words(category.title);
        int score=label.length()>2 && text.contains(label)?label.length()-2:0;
        // A user-defined label wins ties with an alias such as "trà sữa".
        if (score>0 && Category.builtin(category.name())==null) score++;
        String[] synonyms=TERMS.get(category.name());
        if (synonyms!=null) for (String term:synonyms)
            if (text.contains(" "+term+" ")) score=Math.max(score,term.length());
        return score;
    }
    static Category debtAction(String note) {
        String words=words(note);
        if (match(words,Category.builtin("OTHER_INTEREST"))>0) return Category.builtin("OTHER_INTEREST");
        if (words.contains(" cho vay ") || words.contains(" cho muon ")) return Category.LEND;
        if (words.contains(" thu no ") || words.contains(" doi no ")) return Category.COLLECT;
        if (words.contains(" tra no ") || words.contains(" tra goc ") || words.contains(" tra tien vay ")) return Category.REPAY;
        if (words.contains(" di vay ") || words.contains(" vay cua ") || words.startsWith(" vay ")
                || words.contains(" muon tien ")) return Category.BORROW;
        return null;
    }
    static long wallet(String text,List<Ledger.Wallet> wallets) {
        int length=0;
        long id=0;
        for (Ledger.Wallet w:wallets) {
            String name=words(w.name);
            if (name.length()>2 && text.contains(name) && name.length()>length) {
                id=w.id;length=name.length();
            }
        }
        if (id!=0) return id;
        if (text.contains(" chuyen khoan ")) return 2;
        if (text.contains(" momo ") || text.contains(" mo mo ")) return 3;
        if (text.contains(" tien mat ")) return 1;
        return 0;
    }
}
