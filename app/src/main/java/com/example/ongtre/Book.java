package com.example.ongtre;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One independent savings account, goal, pooled fund or trip. Values are whole VND. */
final class Book {
    static final String DEPOSIT="deposit", GOAL="goal", FUND="fund", TRIP="trip",
            TEMPLATE="template", LIMIT="limit", CATEGORY="category", FAVORITES="category_favorites";
    // Only category records use these. Older records have neither field and remain top-level.
    String parentId, symbol;
    String id = UUID.randomUUID().toString();
    String kind, name;
    String date = LocalDate.now().toString(), category = "", note = "";
    long amount, wallet = 1;
    int months, basisPoints;
    boolean closed, income;
    List<String> members = new ArrayList<>();
    List<Movement> movements = new ArrayList<>();
    transient String owner;
    transient List<String> editors;
    transient long version;

    Book(String kind, String name) {
        this.kind = kind;
        this.name = name;
    }

    static final class Movement {
        String note, day = LocalDate.now().toString();
        int member;
        long value;
        List<Integer> participants = new ArrayList<>();
        Movement(String note, long value, int member) {
            this.note = note;
            this.value = value;
            this.member = member;
        }
    }

    long total() {
        long sum = 0;
        for (Movement m : movements) sum += m.value;
        return sum;
    }

    long interest() {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(basisPoints))
                .multiply(BigDecimal.valueOf(months)).divide(BigDecimal.valueOf(120000),
                        0, RoundingMode.HALF_UP).longValueExact();
    }

    LocalDate maturity() { return LocalDate.parse(date).plusMonths(months); }

    // Assign remaining dong in participant order so all balances add up to exactly zero.
    long[] balances() {
        long[] result = new long[members.size()];
        for (Movement m : movements) {
            int count = m.participants.size();
            if (count == 0 || m.value <= 0) throw new IllegalArgumentException("Khoản chia không hợp lệ");
            result[m.member] += m.value;
            for (int i = 0; i < count; i++) {
                result[m.participants.get(i)] -= m.value / count + (i < m.value % count ? 1 : 0);
            }
        }
        return result;
    }

    static final class Transfer {
        final int from, to;
        final long amount;
        Transfer(int from, int to, long amount) { this.from=from; this.to=to; this.amount=amount; }
    }

    List<Transfer> transfers() {
        long[] net = balances();
        List<Transfer> result = new ArrayList<>();
        int from = 0, to = 0;
        while (true) {
            while (from < net.length && net[from] >= 0) from++;
            while (to < net.length && net[to] <= 0) to++;
            if (from == net.length || to == net.length) return result;
            long pay = Math.min(-net[from], net[to]);
            net[from] += pay;
            net[to] -= pay;
            result.add(new Transfer(from, to, pay));
        }
    }

    String summary() {
        boolean trip = TRIP.equals(kind);
        StringBuilder s = new StringBuilder(name).append(trip ? "\nTổng chi " : "\nSố dư quỹ ").append(Money.format(total()));
        for (Movement m : movements) {
            s.append("\n").append(m.day).append(" · ").append(members.get(m.member)).append(" · ")
                    .append(m.note).append(" · ").append(Money.format(m.value));
            if (trip) {
                List<String> names = new ArrayList<>();
                for (int i : m.participants) names.add(members.get(i));
                s.append(" (").append(String.join(", ", names)).append(")");
            }
        }
        if (trip) for (Transfer t : transfers()) {
            s.append("\n").append(members.get(t.from)).append(" → ").append(members.get(t.to))
                    .append("  ").append(Money.format(t.amount));
        }
        return s.toString();
    }
}
