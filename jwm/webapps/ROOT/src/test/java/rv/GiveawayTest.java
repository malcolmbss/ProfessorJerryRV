package rv;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GiveawayTest {
    @Test void drawingDatesFollowTheCurrentEntryPeriods() {
        var december = Giveaway.Drawings.next(LocalDate.of(2026,12,31));
        assertEquals(LocalDate.of(2027,1,4),december.weekly());
        assertEquals(LocalDate.of(2027,1,1),december.grand());
        var january = Giveaway.Drawings.next(LocalDate.of(2027,1,3));
        assertEquals(LocalDate.of(2027,1,4),january.weekly());
        assertEquals(LocalDate.of(2027,1,11), Giveaway.Drawings.next(LocalDate.of(2027,1,4)).weekly());
        assertEquals(LocalDate.of(2027,4,1),january.grand());
    }

    @Test void rememberedCookieAndCodeLayout() {
        var cookie = Giveaway.browserCookie("a".repeat(64));
        assertEquals(7776000,cookie.getMaxAge());
        assertTrue(cookie.getSecure() && cookie.isHttpOnly());
        assertEquals("Lax",cookie.getAttribute("SameSite"));
        assertEquals("/",cookie.getPath());
        assertNull(cookie.getDomain());
        assertEquals(0,Giveaway.browserCookie(null).getMaxAge());
        assertTrue(Giveaway.emailBody("123456").contains("\r\n\r\n123456\r\n\r\n"));
    }
    @Test void singleUseAndExpiry() {
        Instant now = Instant.EPOCH;
        var challenge = new Giveaway.Challenge("rv@example.invalid","123456",now);
        assertFalse(challenge.accept("000000",now));
        assertTrue(challenge.accept("123456",now.plusSeconds(599)));
        assertFalse(challenge.accept("123456",now.plusSeconds(599)));
        var expired = new Giveaway.Challenge("rv@example.invalid","123456",now);
        assertFalse(expired.accept("123456",now.plusSeconds(600)));
    }

    @Test void fiveFailedAttemptsInvalidateCode() {
        var challenge = new Giveaway.Challenge("rv@example.invalid","123456",Instant.EPOCH);
        for (int i=0;i<5;i++) assertFalse(challenge.accept("wrong",Instant.EPOCH));
        assertFalse(challenge.accept("123456",Instant.EPOCH));
    }
}
