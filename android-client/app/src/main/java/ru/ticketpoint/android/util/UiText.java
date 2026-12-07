package ru.ticketpoint.android.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Map;

import ru.ticketpoint.android.model.ApiModels;

public final class UiText {
    public static final String DATE_TIME_PATTERN = "dd.MM.uuuu HH:mm";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN)
            .withResolverStyle(ResolverStyle.STRICT);
    private static final String EMPTY = "—";

    private static final Map<String, String> AUDIT_EVENTS = Map.ofEntries(
            Map.entry("LOGIN_SUCCESS", "Вход в аккаунт"),
            Map.entry("LOGIN_FAILED", "Неудачная попытка входа"),
            Map.entry("LOGOUT", "Выход из аккаунта"),
            Map.entry("USER_REGISTERED", "Регистрация покупателя"),
            Map.entry("USER_CREATED", "Создание пользователя"),
            Map.entry("USER_UPDATED", "Изменение пользователя"),
            Map.entry("PASSWORD_CHANGED", "Смена пароля"),
            Map.entry("PASSWORD_RESET", "Сброс пароля"),
            Map.entry("REFRESH_REUSE", "Повторное использование сеанса"),
            Map.entry("BOOKING_CREATED", "Создание бронирования"),
            Map.entry("BOOKING_UPDATED", "Изменение бронирования"),
            Map.entry("BOOKING_ARCHIVED", "Архивирование"),
            Map.entry("BOOKING_RESTORED", "Восстановление"),
            Map.entry("BOOKING_DELETED", "Окончательное удаление"),
            Map.entry("EVENT_CREATED", "Создание мероприятия"),
            Map.entry("EVENT_UPDATED", "Изменение мероприятия"),
            Map.entry("CUSTOMER_CREATED", "Создание профиля покупателя"),
            Map.entry("NOTE_SAVED", "Сохранение заметки"),
            Map.entry("NOTE_DELETED", "Удаление заметки"),
            Map.entry("BOOKING_BULK_ARCHIVE", "Массовое архивирование"),
            Map.entry("BOOKING_BULK_RESTORE", "Массовое восстановление"),
            Map.entry("BOOKING_BULK_SET_STATUS", "Массовое изменение статуса"),
            Map.entry("BOOKING_BULK_ADD_TAG", "Добавление метки"),
            Map.entry("BOOKING_BULK_REMOVE_TAG", "Удаление метки")
    );

    private UiText() {
    }

    public static String role(ApiModels.Role role) {
        if (role == null) return EMPTY;

        return switch (role) {
            case ADMIN -> "Администратор";
            case MANAGER -> "Менеджер";
            case USER -> "Покупатель";
            case VIEWER -> "Наблюдатель";
        };
    }

    public static String status(ApiModels.BookingStatus status) {
        if (status == null) return EMPTY;

        return switch (status) {
            case NEW -> "Новое";
            case CONFIRMED -> "Подтверждено";
            case PAID -> "Оплачено";
            case CANCELLED -> "Отменено";
        };
    }

    public static String priority(ApiModels.Priority priority) {
        if (priority == null) return EMPTY;

        return switch (priority) {
            case HIGH -> "Высокий";
            case MEDIUM -> "Средний";
            case LOW -> "Низкий";
        };
    }

    public static String statusCode(String code) {
        for (ApiModels.BookingStatus status : ApiModels.BookingStatus.values()) {
            if (status.name().equals(code)) return status(status);
        }

        return code;
    }

    public static String priorityCode(String code) {
        for (ApiModels.Priority priority : ApiModels.Priority.values()) {
            if (priority.name().equals(code)) return priority(priority);
        }

        return code;
    }

    public static String eventGroup(String key) {
        if (key == null) return EMPTY;

        int separator = key.indexOf(" | ");

        return separator < 0 ? key : key.substring(separator + 3);
    }

    public static String yesNo(boolean value) {
        return value ? "Да" : "Нет";
    }

    public static String money(BigDecimal amount) {
        if (amount == null) return EMPTY;

        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        boolean isWhole = rounded.stripTrailingZeros().scale() <= 0;
        String number = isWhole ? rounded.setScale(0, RoundingMode.UNNECESSARY).toPlainString() : rounded.toPlainString();

        return number.replace('.', ',') + " ₽";
    }

    public static String dateTime(String iso) {
        if (iso == null || iso.isBlank()) return EMPTY;

        try {
            return LocalDateTime.parse(iso).format(DATE_TIME);
        } catch (DateTimeParseException notLocal) {
            return instant(iso);
        }
    }

    public static String parseDateTime(String input) {
        try {
            return LocalDateTime.parse(input.trim(), DATE_TIME).toString();
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Укажите дату и время в формате 05.12.2026 19:00", ex);
        }
    }

    public static String auditEvent(String eventType) {
        if (eventType == null) return EMPTY;

        return AUDIT_EVENTS.getOrDefault(eventType, eventType);
    }

    public static String event(ApiModels.Event event) {
        return event.title + " · " + dateTime(event.startsAt);
    }

    private static String instant(String iso) {
        try {
            Instant instant = OffsetDateTime.parse(iso).toInstant();

            return instant.atZone(ZoneId.systemDefault()).format(DATE_TIME);
        } catch (DateTimeParseException ex) {
            return iso;
        }
    }
}
