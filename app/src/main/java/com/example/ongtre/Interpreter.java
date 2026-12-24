package com.example.ongtre;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Interpreter {
    private static final Pattern DATE = Pattern.compile(
            "(?:ngay\\s+)?(?<!\\d)(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{4}|\\d{2}))?(?!\\d)");
    private static final Pattern WHEN = Pattern.compile("\\b(hom kia|hom qua|hom nay|ngay mai)\\b");
    private static final Pattern IN = Pattern.compile(
            "\\b(thu|nhan|duoc tra|duoc hoan|hoan tien|thu nhap|tien vao|chuyen den|cong tien|ghi co|ve tai khoan)\\b");
    private static final Pattern OUT = Pattern.compile(
            "\\b(chi|mua|thanh toan|tieu|tra tien|tra luong|chuyen di|gui tien|ghi no|tru tien|dong tien|dong hoc phi)\\b");
    private static final Pattern SPLIT = Pattern.compile("\\s*(?:[;\\n]|,(?!\\d)|\\s+va\\s+|\\s+roi\\s+)\\s*");

    static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('\u00a0', ' ');
    }

    static LocalDate date(String line, LocalDate today) {
        Matcher date = DATE.matcher(line);
        if (date.find()) {
            int year = date.group(3) == null ? today.getYear() : Integer.parseInt(date.group(3));
            if (year < 100) year += 2000;
            return LocalDate.of(year, Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
        }
        if (line.contains("hom kia")) return today.minusDays(2);
        if (line.contains("hom qua")) return today.minusDays(1);
        if (line.contains("ngay mai")) return today.plusDays(1);
        return today;
    }

    static final class Reply {
        final ArrayList<Entry> drafts = new ArrayList<>();
        String message;
        String pending = "";
        Reply(String text) { message = text; }
    }

    static Reply parse(String input, LocalDate today) {
        String line = Normalizer.normalize(input.trim(), Normalizer.Form.NFC);
        String text = normalize(line);
        if (text.matches("(huy|bo qua|xoa|thoi|huy bo)[.!]?")) return new Reply("Đã bỏ yêu cầu. Bạn có thể nhập khoản mới.");
        if (text.matches("(xin chao|chao|hello|hi|huong dan|tro giup|help)[!.? ]*")) {
            return new Reply("Bạn có thể nhắn “ăn trưa 45k hôm qua”, “lương 12tr5” hoặc nhiều khoản cách nhau bằng dấu chấm phẩy.");
        }
        Reply reply = new Reply("Mình đã điền sẵn giao dịch. Bạn kiểm tra rồi lưu nhé.");
        String[] parts = SPLIT.split(text);
        int offset = 0;
        LocalDate sharedDate = today;
        for (String part : parts) {
            int start = text.indexOf(part, offset);
            offset = start + part.length();
            if (part.isEmpty()) continue;
            String original = line.substring(start, offset);
            Entry e = new Entry();
            e.source = "Tin nhắn";
            try {
                e.date = date(part, sharedDate);
                if (start == 0 && (WHEN.matcher(part).lookingAt() || DATE.matcher(part).lookingAt())) sharedDate = e.date;
                if (e.date.isAfter(today) || e.date.getYear() < 1900) throw new DateTimeException("date");
            } catch (DateTimeException ex) {
                return new Reply("Ngày giao dịch chưa hợp lệ hoặc ở tương lai. Bạn gửi lại với ngày dạng 25/12/2025 nhé.");
            }
            String clean = mask(mask(part, DATE), WHEN);
            Money.Match match = Money.find(clean);
            if (match == null || (!match.hasUnit && match.sign.isEmpty() && match.amount < 1000 && !clean.trim().matches("\\d+"))) {
                if (parts.length > 1) return new Reply("Mình chưa tách được các khoản. Hãy gửi từng khoản kèm số tiền, ví dụ “cơm 35k; xăng 50k”.");
                Reply ask = new Reply("Khoản này bao nhiêu tiền? Bạn có thể trả lời “45k” hoặc nhắn “hủy”.");
                ask.pending = line;
                return ask;
            }
            e.amount = match.amount;
            String rest = clean.substring(0, match.start) + " " + clean.substring(match.end);
            Money.Match another = Money.find(rest);
            if (another != null && (another.hasUnit || another.amount >= 1000)) {
                return new Reply("Có nhiều số tiền. Bạn tách từng khoản bằng dấu chấm phẩy nhé, ví dụ “cơm 35k; gửi xe 5k”.");
            }
            boolean income = match.sign.equals("+") || (!match.sign.equals("-") && !OUT.matcher(rest).find()
                    && (IN.matcher(rest).find() || Category.detect(rest, true) != Category.OTHER_IN));
            Category debt=FinanceTerms.debtAction(rest);
            e.category = debt!=null ? debt : Category.detect(rest, income);
            StringBuilder label = new StringBuilder(original);
            for (int i = 0; i < clean.length(); i++) {
                if ((i >= match.start && i < match.end) || clean.charAt(i) == ' ') label.setCharAt(i, ' ');
            }
            e.note = label.toString().replaceAll("\\s+", " ").trim()
                    .replaceFirst("(?iu)^(?:đã |vừa )?(?:chi|thu|nhận|tiêu|trả tiền|thanh toán)(?:\\s+cho)?\\b", "")
                    .replaceAll("^[\\s:,.!\\-]+|[\\s:,.!\\-]+$", "");
            if (!e.note.isEmpty()) e.note = Character.toUpperCase(e.note.charAt(0)) + e.note.substring(1);
            reply.drafts.add(e);
        }
        if (reply.drafts.isEmpty()) reply.message = "Bạn thử nhắn “ăn sáng 35k” nhé.";
        if (reply.drafts.size() > 1) reply.message = "Mình đã tách " + reply.drafts.size() + " khoản. Bạn kiểm tra từng khoản trước khi lưu nhé.";
        return reply;
    }

    private static String mask(String text, Pattern pattern) {
        StringBuilder result = new StringBuilder(text);
        Matcher match = pattern.matcher(text);
        while (match.find()) {
            for (int i = match.start(); i < match.end(); i++) result.setCharAt(i, ' ');
        }
        return result.toString();
    }
}
