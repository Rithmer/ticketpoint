package ru.ticketpoint.android.util;

import org.junit.Test;

import java.util.Map;

import ru.ticketpoint.android.model.ApiModels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class BookingFilterTest {
    @Test
    public void turnsSmartFilterIntoQueryParameters() {
        BookingFilter filter = BookingFilter.parse("Рок концерт статус:Оплачено vip:да приоритет:высокий метка:студент цена>=5000");

        Map<String, String> query = filter.toQuery(false);

        assertEquals(Map.of(
                "archived", "false",
                "q", "Рок концерт",
                "status", "PAID",
                "vip", "true",
                "priority", "HIGH",
                "tag", "студент",
                "price", "5000",
                "comparison", "gte"
        ), query);
    }

    @Test
    public void parsesPriceWithCommaAndStrictComparison() {
        BookingFilter filter = BookingFilter.parse("цена<1999,50");

        assertEquals("1999.50", filter.toQuery(true).get("price"));
        assertEquals("lt", filter.comparison);
    }

    @Test
    public void emptyInputSendsOnlyArchiveFlag() {
        assertEquals(Map.of("archived", "true"), BookingFilter.parse("   ").toQuery(true));
    }

    @Test
    public void keepsWordWithUnknownPrefixInSearchText() {
        BookingFilter filter = BookingFilter.parse("зал:большой");

        assertEquals("зал:большой", filter.query);
        assertEquals(null, filter.status);
    }

    @Test
    public void wordStartingWithPriceKeyStaysInSearchText() {
        assertEquals("ценам", BookingFilter.parse("ценам").query);
    }

    @Test
    public void rejectsUnknownStatus() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> BookingFilter.parse("статус:бронь"));

        assertEquals("Неизвестный статус «бронь». Доступны: новое, подтверждено, оплачено, отменено", error.getMessage());
    }

    @Test
    public void rejectsNonNumericPrice() {
        assertThrows(IllegalArgumentException.class, () -> BookingFilter.parse("цена>дорого"));
    }

    @Test
    public void statusCodesAreAcceptedAsWell() {
        assertEquals(ApiModels.BookingStatus.CANCELLED, BookingFilter.parse("статус:cancelled").status);
    }
}
