package ru.ticketpoint.android.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PasswordValidatorTest {
    @Test
    public void acceptsPasswordOfMinimumLength() {
        assertNull(PasswordValidator.validate("abcd1234"));
    }

    @Test
    public void rejectsPasswordShorterThanEightCharacters() {
        assertEquals("Пароль должен содержать от 8 до 128 символов", PasswordValidator.validate("abc1234"));
    }

    @Test
    public void rejectsPasswordOfOnlySpaces() {
        assertEquals("Пароль не может состоять только из пробелов", PasswordValidator.validate("          "));
    }

    @Test
    public void rejectsPasswordOverBcryptByteLimit() {
        String cyrillic = "пароль".repeat(7);

        assertEquals(42, cyrillic.length());
        assertEquals("Пароль слишком длинный: не больше 72 байт в UTF-8", PasswordValidator.validate(cyrillic));
    }

    @Test
    public void rejectsChangeWhenConfirmationDiffers() {
        assertEquals("Новые пароли не совпадают", PasswordValidator.validateChange("old-secret", "new-secret", "new-secreT"));
    }

    @Test
    public void rejectsChangeToSamePassword() {
        assertEquals(
                "Новый пароль должен отличаться от текущего",
                PasswordValidator.validateChange("same-secret", "same-secret", "same-secret"));
    }
}
