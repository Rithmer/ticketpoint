package ru.ticketpoint.android.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ru.ticketpoint.android.model.ApiModels;

public final class BookingFilter {
    public static final String HINT = "концерт статус:оплачено vip:да приоритет:высокий метка:студент цена>=5000";

    private static final String PRICE_KEY = "цена";
    private static final String PRICE_OPERATOR_START = "<>=:";

    public final String query;
    public final ApiModels.BookingStatus status;
    public final Boolean vip;
    public final ApiModels.Priority priority;
    public final String tag;
    public final BigDecimal price;
    public final String comparison;

    private BookingFilter(Builder builder) {
        query = builder.words.isEmpty() ? null : String.join(" ", builder.words);
        status = builder.status;
        vip = builder.vip;
        priority = builder.priority;
        tag = builder.tag;
        price = builder.price;
        comparison = builder.comparison;
    }

    public static BookingFilter empty() {
        return new BookingFilter(new Builder());
    }

    public static BookingFilter parse(String input) {
        Builder builder = new Builder();
        if (input == null) return new BookingFilter(builder);

        for (String token : input.trim().split("\\s+")) {
            if (!token.isEmpty()) builder.accept(token);
        }

        return new BookingFilter(builder);
    }

    public Map<String, String> toQuery(boolean archived) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("archived", String.valueOf(archived));

        if (query != null) result.put("q", query);
        if (status != null) result.put("status", status.name());
        if (vip != null) result.put("vip", String.valueOf(vip));
        if (priority != null) result.put("priority", priority.name());
        if (tag != null) result.put("tag", tag);

        if (price != null) {
            result.put("price", price.toPlainString());
            result.put("comparison", comparison);
        }

        return result;
    }

    private static final class Builder {
        private final List<String> words = new ArrayList<>();
        private ApiModels.BookingStatus status;
        private Boolean vip;
        private ApiModels.Priority priority;
        private String tag;
        private BigDecimal price;
        private String comparison;

        void accept(String token) {
            String lower = token.toLowerCase(Locale.ROOT);

            boolean isPriceCondition = lower.length() > PRICE_KEY.length()
                    && lower.startsWith(PRICE_KEY)
                    && PRICE_OPERATOR_START.indexOf(lower.charAt(PRICE_KEY.length())) >= 0;

            if (isPriceCondition) {
                acceptPrice(lower.substring(PRICE_KEY.length()));
                return;
            }

            int colon = lower.indexOf(':');
            if (colon <= 0 || colon == lower.length() - 1) {
                words.add(token);
                return;
            }

            String key = lower.substring(0, colon);
            String value = lower.substring(colon + 1);

            switch (key) {
                case "статус" -> status = parseStatus(value);
                case "vip", "вип" -> vip = parseYesNo(value);
                case "приоритет" -> priority = parsePriority(value);
                case "метка", "тег" -> tag = value;
                default -> words.add(token);
            }
        }

        private void acceptPrice(String expression) {
            String[][] operators = {{">=", "gte"}, {"<=", "lte"}, {">", "gt"}, {"<", "lt"}, {"=", "eq"}, {":", "eq"}};

            for (String[] operator : operators) {
                if (!expression.startsWith(operator[0])) continue;

                price = parsePrice(expression.substring(operator[0].length()));
                comparison = operator[1];

                return;
            }

            throw new IllegalArgumentException("Условие цены: цена>=5000, цена<1000 или цена=2500");
        }
    }

    private static ApiModels.BookingStatus parseStatus(String value) {
        return switch (value) {
            case "новое", "новая", "new" -> ApiModels.BookingStatus.NEW;
            case "подтверждено", "confirmed" -> ApiModels.BookingStatus.CONFIRMED;
            case "оплачено", "paid" -> ApiModels.BookingStatus.PAID;
            case "отменено", "cancelled" -> ApiModels.BookingStatus.CANCELLED;
            default -> throw new IllegalArgumentException(
                    "Неизвестный статус «" + value + "». Доступны: новое, подтверждено, оплачено, отменено");
        };
    }

    private static Boolean parseYesNo(String value) {
        return switch (value) {
            case "да", "yes", "true" -> Boolean.TRUE;
            case "нет", "no", "false" -> Boolean.FALSE;
            default -> throw new IllegalArgumentException("Условие VIP: vip:да или vip:нет");
        };
    }

    private static ApiModels.Priority parsePriority(String value) {
        return switch (value) {
            case "высокий", "high" -> ApiModels.Priority.HIGH;
            case "средний", "medium" -> ApiModels.Priority.MEDIUM;
            case "низкий", "low" -> ApiModels.Priority.LOW;
            default -> throw new IllegalArgumentException(
                    "Неизвестный приоритет «" + value + "». Доступны: высокий, средний, низкий");
        };
    }

    private static BigDecimal parsePrice(String value) {
        try {
            BigDecimal price = new BigDecimal(value.replace(',', '.'));
            if (price.signum() < 0) throw new IllegalArgumentException("Цена в фильтре не может быть отрицательной");

            return price;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Цена в фильтре должна быть числом: «" + value + "»", ex);
        }
    }
}
