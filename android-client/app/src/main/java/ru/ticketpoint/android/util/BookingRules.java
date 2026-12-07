package ru.ticketpoint.android.util;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import ru.ticketpoint.android.model.ApiModels.BookingStatus;

public final class BookingRules {
    public static final int MAX_TAGS = 20;
    public static final int MAX_TAG_LENGTH = 50;
    private static final String TICKET_NUMBER_PATTERN = "[A-Z0-9][A-Z0-9-]{0,39}";

    private BookingRules() {
    }

    public static List<BookingStatus> selectableStatuses(BookingStatus current, boolean isBuyer) {
        if (current == null) return List.of(BookingStatus.NEW);

        if (isBuyer) {
            boolean isCancellable = current == BookingStatus.NEW || current == BookingStatus.CONFIRMED;

            return isCancellable ? List.of(current, BookingStatus.CANCELLED) : List.of(current);
        }

        return switch (current) {
            case NEW -> List.of(BookingStatus.NEW, BookingStatus.CONFIRMED, BookingStatus.CANCELLED);
            case CONFIRMED -> List.of(BookingStatus.CONFIRMED, BookingStatus.PAID, BookingStatus.CANCELLED);
            case PAID -> List.of(BookingStatus.PAID, BookingStatus.CANCELLED);
            case CANCELLED -> List.of(BookingStatus.CANCELLED);
        };
    }

    public static String validateTicketNumber(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.trim().toUpperCase(Locale.ROOT).matches(TICKET_NUMBER_PATTERN)) return null;

        return "До 40 латинских букв, цифр и дефисов, начиная с буквы или цифры";
    }

    public static Set<String> parseTags(String raw) {
        Set<String> tags = new LinkedHashSet<>();
        if (raw == null) return tags;

        for (String part : raw.split(",")) {
            String tag = part.trim().toLowerCase(Locale.ROOT);
            if (tag.isEmpty()) continue;

            if (tag.length() > MAX_TAG_LENGTH) {
                throw new IllegalArgumentException("Метка «" + tag + "» длиннее 50 символов");
            }

            tags.add(tag);
        }

        if (tags.size() > MAX_TAGS) throw new IllegalArgumentException("Можно добавить не больше 20 меток");

        return tags;
    }
}
