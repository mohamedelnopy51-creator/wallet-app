package com.example.wallet;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// أدوات العرض: فلوس وتاريخ وأرقام
public class Fmt {

    private static final DecimalFormat MONEY =
            new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.US));

    // المبلغ بيتخزن بالقروش (cents) عشان الحساب يبقى دقيق
    public static String money(long cents) {
        return MONEY.format(cents / 100.0d);
    }

    public static String date(long ts) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.US);
        return f.format(new Date(ts));
    }

    // بيحول الأرقام العربي (٠١٢) والهندي (۰۱۲) لإنجليزي عشان الحساب يبقى صح
    public static String latinDigits(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch >= '\u0660' && ch <= '\u0669') {
                ch = (char) ('0' + (ch - '\u0660'));
            } else if (ch >= '\u06F0' && ch <= '\u06F9') {
                ch = (char) ('0' + (ch - '\u06F0'));
            } else if (ch == '\u066B' || ch == '\u066C') {
                ch = '.';
            }
            sb.append(ch);
        }
        return sb.toString();
    }

    // بيرجع المبلغ بالقروش، أو -1 لو الرقم مش مفهوم أو أصغر من صفر
    public static long parseCents(String raw) {
        String s = latinDigits(raw).trim().replace(",", "").replace(" ", "");
        if (s.length() == 0) return -1L;
        try {
            double v = Double.parseDouble(s);
            if (v <= 0) return -1L;
            return Math.round(v * 100.0d);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }
}
