package ru.ticketpoint.android.util;

import java.nio.charset.StandardCharsets;

public final class PasswordValidator {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 128;

    public static final int MAX_UTF8_BYTES = 72;

    private PasswordValidator() {
    }

    public static String validate(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return "Пароль должен содержать от 8 до 128 символов";
        }

        if (password.isBlank()) return "Пароль не может состоять только из пробелов";

        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8_BYTES) {
            return "Пароль слишком длинный: не больше 72 байт в UTF-8";
        }

        return null;
    }

    public static String validateChange(String current, String next, String confirmation) {
        String rules = validate(next);
        if (rules != null) return rules;

        if (!next.equals(confirmation)) return "Новые пароли не совпадают";
        if (next.equals(current)) return "Новый пароль должен отличаться от текущего";

        return null;
    }
}
