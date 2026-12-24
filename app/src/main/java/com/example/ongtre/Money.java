package com.example.ongtre;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Money {
    static final long MAX = 999_999_999_999L;
    private static final Pattern TOKEN = Pattern.compile(
            "(?<![a-z0-9/])([+-]?)\\s*(\\d{1,3}(?:[., ]\\d{3})+(?:[.,]00)?|\\d+(?:[.,]\\d{1,2})?)"
          + "\\s*(?:(trieu|tr|cu|ty|nghin|ngan|k|dong|vnd|d|₫)(?:(?:(?<=trieu)|(?<=tr)|(?<=cu))\\s*(\\d{1,3})|(?<=k)(\\d{1,2}))?(?:\\s*(nghin|ngan|k|dong|vnd|d|₫))?)?"
          + "(?![a-z0-9/]|[.,]\\d)");
    static String format(long value) {
        return NumberFormat.getIntegerInstance(Locale.GERMANY).format(value) + " ₫";
    }

    static final class Match {
        final long amount;
        final int start, end;
        final String sign;
        final boolean hasUnit;
        Match(long amount, Matcher m) {
            this.amount = amount;
            start = m.start();
            end = m.end();
            sign = m.group(1);
            hasUnit = m.group(3) != null;
        }
    }

    // Input is accent-free. Reject fractional dong and out-of-range amounts.
    static Match find(String input) {
        Matcher m = TOKEN.matcher(input);
        Match first = null;
        while (m.find()) {
            String digits = m.group(2).replace(" ", "");
            String unit = m.group(3);
            int scale = 0;
            if (unit != null) {
                switch (unit) {
                    case "ty": scale = 9; break;
                    case "trieu": case "tr": case "cu": scale = 6; break;
                    case "k": case "nghin": case "ngan": scale = 3; break;
                }
            }
            if (scale == 0) digits = digits.replaceFirst("[.,]00$", "");
            if (digits.matches("\\d{1,3}([.,]\\d{3})+")) {
                digits = digits.replace(".", "").replace(",", "");
            }
            try {
                BigDecimal n = new BigDecimal(digits.replace(',', '.'));
                String tail = m.group(4) != null ? m.group(4) : m.group(5);
                if (tail != null) {
                    if (scale == 0 || n.scale() > 0) continue;
                    if (scale == 6 && m.group(6) != null && m.group(6).matches("ngan|nghin|k")) {
                        n = n.add(new BigDecimal(tail).movePointLeft(3));
                    } else n = n.add(new BigDecimal("0." + tail));
                }
                long value = n.movePointRight(scale).longValueExact();
                if (value <= 0 || value > MAX) continue;
                Match match = new Match(value, m);
                if (match.hasUnit || !match.sign.isEmpty()) return match;
                if (first == null || (first.amount < 1000 && value >= 1000)) first = match;
            } catch (ArithmeticException | NumberFormatException ignored) {
                // Not a whole amount in VND.
            }
        }
        return first;
    }

    static long read(String input) {
        String s = Interpreter.normalize(input).trim();
        Match match = find(s);
        return match != null && match.start == 0 && match.end == s.length()
                && !match.sign.equals("-") ? match.amount : 0;
    }
}
