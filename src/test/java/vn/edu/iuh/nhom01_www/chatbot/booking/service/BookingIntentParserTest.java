package vn.edu.iuh.nhom01_www.chatbot.booking.service;

import org.junit.jupiter.api.Test;
import vn.edu.iuh.nhom01_www.chatbot.booking.dto.BookingIntent;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingIntentParserTest {

    @Test
    void extractTomorrowUsesVietnamTimezoneEvenWhenJvmRunsInUtc() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            BookingIntentParser parser = new BookingIntentParser();
            LocalDate expectedTomorrowVn = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1);

            BookingIntent intent = parser.parse("Đặt 2 vé đến Đà Lạt ngày mai", Collections.emptyList());

            assertEquals("Đà Lạt", intent.getArrivalLocation());
            assertEquals(2, intent.getPassengerCount());
            assertEquals(expectedTomorrowVn, intent.getDepartureDate());
        } finally {
            TimeZone.setDefault(original);
        }
    }
}
