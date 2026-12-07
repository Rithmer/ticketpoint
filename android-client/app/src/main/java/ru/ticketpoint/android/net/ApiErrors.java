package ru.ticketpoint.android.net;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Map;

import javax.net.ssl.SSLException;

import okhttp3.ResponseBody;
import retrofit2.Response;
import ru.ticketpoint.android.model.ApiModels;

public final class ApiErrors {
    private static final Gson GSON = new Gson();
    private static final Locale RUSSIAN = Locale.forLanguageTag("ru-RU");
    private static final Map<String, String> FIELD_LABELS = Map.ofEntries(
            Map.entry("login", "логин"),
            Map.entry("password", "пароль"),
            Map.entry("name", "имя"),
            Map.entry("role", "роль"),
            Map.entry("ticketNumber", "номер билета"),
            Map.entry("customerId", "покупатель"),
            Map.entry("eventId", "мероприятие"),
            Map.entry("status", "статус"),
            Map.entry("description", "описание"),
            Map.entry("tags", "метки"),
            Map.entry("title", "название"),
            Map.entry("venue", "площадка"),
            Map.entry("startsAt", "начало"),
            Map.entry("price", "цена"),
            Map.entry("body", "текст заметки"),
            Map.entry("currentPassword", "текущий пароль"),
            Map.entry("newPassword", "новый пароль"),
            Map.entry("temporaryPassword", "временный пароль"),
            Map.entry("user.login", "логин"),
            Map.entry("user.name", "имя"),
            Map.entry("user.role", "роль")
    );

    private ApiErrors() {
    }

    public static String message(Response<?> response) {
        String fallback = "Сервер ответил ошибкой " + response.code();
        ResponseBody body = response.errorBody();
        if (body == null) return fallback;

        ApiModels.ApiError error;
        try {
            error = GSON.fromJson(body.charStream(), ApiModels.ApiError.class);
        } catch (JsonParseException ex) {
            return fallback;
        }

        if (error == null || error.message == null) return fallback;

        StringBuilder text = new StringBuilder(error.message);

        if (error.fields != null) {
            for (Map.Entry<String, String> field : error.fields.entrySet()) {
                text.append('\n').append(label(field.getKey())).append(": ").append(lowerFirst(field.getValue()));
            }
        }

        if (error.correlationId != null && !error.correlationId.isBlank()) {
            text.append("\nКод запроса: ").append(error.correlationId);
        }

        return text.toString();
    }

    public static String throwable(Throwable error) {
        if (error instanceof SocketTimeoutException) return "Сервер не ответил вовремя. Повторите попытку.";
        if (error instanceof UnknownHostException || error instanceof ConnectException) {
            return "Не удалось подключиться к серверу TicketPoint. Проверьте, что backend запущен.";
        }
        if (error instanceof SSLException) return "Не удалось установить защищённое соединение.";
        if (error instanceof IOException) return "Ошибка сети. Проверьте подключение и повторите попытку.";

        return "Не удалось выполнить действие.";
    }

    private static String label(String field) {
        return FIELD_LABELS.getOrDefault(field, field);
    }

    private static String lowerFirst(String value) {
        if (value == null || value.isEmpty()) return "";

        return value.substring(0, 1).toLowerCase(RUSSIAN) + value.substring(1);
    }
}
