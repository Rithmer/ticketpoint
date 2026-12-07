package ru.ticketpoint.android.util;

import org.junit.Test;

import java.util.List;
import java.util.Set;

import ru.ticketpoint.android.model.ApiModels.BookingStatus;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class BookingRulesTest {
    @Test
    public void newBookingStartsOnlyAsNew() {
        assertEquals(List.of(BookingStatus.NEW), BookingRules.selectableStatuses(null, false));
    }

    @Test
    public void managerCanPayConfirmedBookingOrCancelIt() {
        assertEquals(
                List.of(BookingStatus.CONFIRMED, BookingStatus.PAID, BookingStatus.CANCELLED),
                BookingRules.selectableStatuses(BookingStatus.CONFIRMED, false));
    }

    @Test
    public void cancelledBookingCannotChangeStatus() {
        assertEquals(List.of(BookingStatus.CANCELLED), BookingRules.selectableStatuses(BookingStatus.CANCELLED, false));
    }

    @Test
    public void buyerCanOnlyCancelUnpaidBooking() {
        assertEquals(List.of(BookingStatus.NEW, BookingStatus.CANCELLED), BookingRules.selectableStatuses(BookingStatus.NEW, true));
        assertEquals(List.of(BookingStatus.PAID), BookingRules.selectableStatuses(BookingStatus.PAID, true));
    }

    @Test
    public void emptyTicketNumberIsAllowedAndLowercaseIsNormalized() {
        assertNull(BookingRules.validateTicketNumber(""));
        assertNull(BookingRules.validateTicketNumber("tp-2026-001"));
    }

    @Test
    public void ticketNumberWithSpacesOrLeadingDashIsRejected() {
        assertEquals(
                "До 40 латинских букв, цифр и дефисов, начиная с буквы или цифры",
                BookingRules.validateTicketNumber("TP 001"));
        assertEquals(
                "До 40 латинских букв, цифр и дефисов, начиная с буквы или цифры",
                BookingRules.validateTicketNumber("-TP001"));
    }

    @Test
    public void tagsAreTrimmedLowercasedAndDeduplicated() {
        assertEquals(Set.of("студент", "vip-ложа"), BookingRules.parseTags(" Студент, VIP-ложа,, студент "));
    }

    @Test
    public void moreThanTwentyTagsAreRejected() {
        StringBuilder raw = new StringBuilder();
        for (int i = 1; i <= 21; i++) raw.append("tag").append(i).append(',');

        assertThrows(IllegalArgumentException.class, () -> BookingRules.parseTags(raw.toString()));
    }
}
