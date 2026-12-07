package ru.ticketpoint.android.util;

import org.junit.Test;

import java.math.BigDecimal;

import ru.ticketpoint.android.model.ApiModels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class UiTextTest {
    @Test
    public void translatesStatusesForInterface() {
        assertEquals("Новое", UiText.status(ApiModels.BookingStatus.NEW));
        assertEquals("Оплачено", UiText.status(ApiModels.BookingStatus.PAID));
        assertEquals("—", UiText.status(null));
    }

    @Test
    public void translatesAnalyticsCodesAndKeepsUnknownOnes() {
        assertEquals("Отменено", UiText.statusCode("CANCELLED"));
        assertEquals("Высокий", UiText.priorityCode("HIGH"));
        assertEquals("REFUNDED", UiText.statusCode("REFUNDED"));
    }

    @Test
    public void showsOnlyEventTitleFromAnalyticsKey() {
        assertEquals("Щелкунчик", UiText.eventGroup("3f2a0c1e-0000-4000-8000-000000000001 | Щелкунчик"));
    }

    @Test
    public void formatsWholeAndFractionalRoubles() {
        assertEquals("5000 ₽", UiText.money(new BigDecimal("5000.00")));
        assertEquals("1999,90 ₽", UiText.money(new BigDecimal("1999.9")));
    }

    @Test
    public void formatsLocalDateTimeFromBackend() {
        assertEquals("05.12.2026 19:00", UiText.dateTime("2026-12-05T19:00:00"));
    }

    @Test
    public void parsesEventDateInputToIsoString() {
        assertEquals("2026-12-05T19:30", UiText.parseDateTime("05.12.2026 19:30"));
    }

    @Test
    public void rejectsImpossibleDate() {
        assertThrows(IllegalArgumentException.class, () -> UiText.parseDateTime("31.02.2026 19:00"));
    }

    @Test
    public void translatesAuditEventsAndKeepsUnknownCode() {
        assertEquals("Окончательное удаление", UiText.auditEvent("BOOKING_DELETED"));
        assertEquals("CUSTOM_EVENT", UiText.auditEvent("CUSTOM_EVENT"));
    }
}
