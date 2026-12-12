package uz.tarix.core;

import java.util.List;
import java.util.Locale;

/** Yozma javoblarni tekshirish: harf registri, apostrof turi, defis va "yil" so'zi e'tiborga olinmaydi. */
public final class Answers {
    private Answers() {
    }

    public static String norm(String s) {
        if (s == null) return "";
        String low = s.toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder(low.length());
        for (int k = 0; k < low.length(); k++) {
            char c = low.charAt(k);
            switch (c) {
                case '\'':
                case '‘':
                case '’':
                case 'ʻ':
                case 'ʼ':
                case '`':
                case '´':
                case '′':
                    break; // apostroflar tashlab yuboriladi: o'zbek = oʻzbek = ozbek
                default:
                    if (Character.isLetterOrDigit(c)) b.append(c);
                    else b.append(' ');
            }
        }
        String[] tok = b.toString().trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String t : tok) {
            if (t.length() == 0 || isFiller(t)) continue;
            if (out.length() > 0) out.append(' ');
            out.append(t);
        }
        return out.toString();
    }

    private static boolean isFiller(String t) {
        return t.equals("yil") || t.equals("yilda") || t.equals("yilgi") || t.equals("yillar")
                || t.equals("yillarda") || t.equals("yilgacha");
    }

    /** Javob kutilgan variantlardan biriga mos kelsa (to'liq yoki so'zma-so'z ichida) true. */
    public static boolean matches(String user, List<String> accepted) {
        String u = norm(user);
        if (u.length() == 0) return false;
        String padded = " " + u + " ";
        for (String a : accepted) {
            String n = norm(a);
            if (n.length() == 0) continue;
            if (u.equals(n)) return true;
            if (padded.contains(" " + n + " ")) return true;
            if (n.length() >= 6 && withinOne(u, n)) return true;
        }
        return false;
    }

    /** Tahrir masofasi 1 dan oshmaydimi (bitta harf xatosiga yo'l qo'yiladi). */
    static boolean withinOne(String a, String b) {
        int la = a.length(), lb = b.length();
        if (Math.abs(la - lb) > 1) return false;
        int i = 0, j = 0, edits = 0;
        while (i < la && j < lb) {
            if (a.charAt(i) == b.charAt(j)) {
                i++;
                j++;
                continue;
            }
            if (++edits > 1) return false;
            if (la > lb) i++;
            else if (lb > la) j++;
            else {
                i++;
                j++;
            }
        }
        if (i < la || j < lb) edits++;
        return edits <= 1;
    }
}
