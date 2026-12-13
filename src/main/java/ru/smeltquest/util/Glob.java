package ru.smeltquest.util;

/**
 * Простейшее сопоставление с маской: {@code *} заменяет любое количество символов.
 */
public final class Glob {

    private Glob() {
    }

    public static boolean matches(String pattern, String text) {
        if (pattern.indexOf('*') < 0) {
            return pattern.equals(text);
        }
        String[] parts = pattern.split("\\*", -1);
        if (!text.startsWith(parts[0])) {
            return false;
        }
        int position = parts[0].length();
        for (int i = 1; i < parts.length - 1; i++) {
            int found = text.indexOf(parts[i], position);
            if (found < 0) {
                return false;
            }
            position = found + parts[i].length();
        }
        String last = parts[parts.length - 1];
        return text.length() - position >= last.length() && text.endsWith(last);
    }
}
