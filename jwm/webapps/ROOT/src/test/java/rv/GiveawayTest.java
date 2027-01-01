package rv;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GiveawayTest {
    @Test void maskedRevealUsesFixedWidthAndOnlyTheFinalSuffix() {
        assertEquals("J****@******.com", DrawingPortal.maskedEmail("jordan@example.COM"));
        assertEquals("J****@******.com", DrawingPortal.maskedEmail("J@a.com"));
        assertEquals("A****@******.uk", DrawingPortal.maskedEmail("amy+rv@example.co.uk"));
        assertEquals("Email hidden", DrawingPortal.maskedEmail("invalid"));
    }

    @Test void claimSwatchesSubmitColorNames() {
        var html=new StringBuilder();
        DrawingPortal.colorPicker(html,"shelf","shelfColor","Shelf color",java.util.List.of(
            new DrawingStore.Color("Black","#000000"),new DrawingStore.Color("Blue & Gold","#446699")));
        String page=html.toString();
        assertEquals(2,page.split("type=radio name=shelfColor",-1).length-1);
        assertEquals(1,page.split(" checked>",-1).length-1);
        assertTrue(page.contains("value=\"Blue &amp; Gold\""));
        assertTrue(page.contains("fill='#446699'"));
    }

    @Test void groupsDrawingCardsByFrequency() throws Exception {
        var html=new StringBuilder();
        DrawingPortal.drawingCards(html,java.util.List.of(
            java.util.Map.of("kind","Grand","draw_date","2027-04-01"),
            java.util.Map.of("kind","Weekly","draw_date","2027-01-11","closed","t","tickets","1")),
            java.util.List.of(java.util.Map.of("kind","Weekly","status","Shipped","draw_date","2027-01-18"),
                java.util.Map.of("kind","Weekly","status","Claimed","draw_date","2026-12-28")),
            "",w -> html.append("</section>"));
        String page=html.toString();
        assertEquals(3,page.split("<details class=drawing-group><summary><h3>",-1).length-1);
        assertEquals(3,page.split("</h3></summary><div class=grid>",-1).length-1);
        assertEquals(3,page.split("</div></details>",-1).length-1);
        assertTrue(page.matches(".*<h3>Weekly drawings</h3>.*Shipped.*2027-01-18.*Ready to Draw.*<h4>2027-01-11</h4>.*Claimed.*2026-12-28.*"
            +"<h3>Monthly drawings</h3>.*No drawings yet.*"
            +"<h3>Quarterly drawings</h3>.*Collecting.*<h4>2027-04-01</h4>.*"));
    }

    @Test void sharedLoginUsesOnlyTheRememberedDeviceCookie() {
        var type=jakarta.servlet.http.HttpServletRequest.class;
        var cookies=new jakarta.servlet.http.Cookie[]{
            new jakarta.servlet.http.Cookie("__Host-pjrv-admin","b".repeat(64)),
            Giveaway.browserCookie("a".repeat(64))};
        var request=type.cast(java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(),
            new Class<?>[]{type},(proxy,method,args)->cookies));
        assertEquals("a".repeat(64),Giveaway.token(request));
        cookies[1]=Giveaway.browserCookie(null);
        assertNull(Giveaway.token(request));
    }

    @Test void drawingDatesFollowTheCurrentEntryPeriods() {
        var december = Giveaway.Drawings.next(LocalDate.of(2026,12,31));
        assertEquals(LocalDate.of(2027,1,11),december.weekly());
        assertEquals(LocalDate.of(2027,4,1),december.grand());
        assertEquals(LocalDate.of(2027,2,1),december.monthly());
        assertEquals(LocalDate.of(2028,3,1),Giveaway.Drawings.next(LocalDate.of(2028,2,29)).monthly());
        var january = Giveaway.Drawings.next(LocalDate.of(2027,1,3));
        for(int day=1;day<=10;day++)
            assertEquals(LocalDate.of(2027,1,11), Giveaway.Drawings.next(LocalDate.of(2027,1,day)).weekly());
        assertEquals(LocalDate.of(2027,1,18), Giveaway.Drawings.next(LocalDate.of(2027,1,11)).weekly());
        assertEquals(LocalDate.of(2027,1,11), Giveaway.Drawings.next(LocalDate.of(2027,1,4)).weekly());
        assertEquals(LocalDate.of(2027,4,1),january.grand());
        assertEquals(LocalDate.of(2027,2,1),january.monthly());
    }

    @Test void rememberedCookieAndCodeLayout() {
        var cookie = Giveaway.browserCookie("a".repeat(64));
        assertEquals(7776000,cookie.getMaxAge());
        assertTrue(cookie.getSecure() && cookie.isHttpOnly());
        assertEquals("Lax",cookie.getAttribute("SameSite"));
        assertEquals("/",cookie.getPath());
        assertNull(cookie.getDomain());
        assertFalse(Giveaway.emailBody("123456", true).contains("staging"));
        assertTrue(Giveaway.emailBody("123456", false).contains("staging"));
        assertTrue(Giveaway.emailBody("123456", true).contains("Never share this code"));
        assertEquals(0,Giveaway.browserCookie(null).getMaxAge());
        assertTrue(Giveaway.emailBody("123456", true).contains("\r\n\r\n123456\r\n\r\n"));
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
