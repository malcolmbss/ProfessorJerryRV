package rv;

import jakarta.json.Json;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DailyTopicsTest {
    @Test void publishedInventoryAndOldLinks() throws Exception {
        Path web = Path.of("src/main/webapp");
        var schedule = new DailyTopics(Files.newInputStream(web.resolve("WEB-INF/daily-topics.tsv")));
        var paths = new HashSet<String>();
        try (var reader = Json.createReader(Files.newInputStream(web.resolve("assets/glossary.json")))) {
            reader.readArray().forEach(t -> paths.add(Glossary.url(t.asJsonObject())));
        }
        QuickRead.visible(false).forEach(a -> paths.add(a.path()));
        var picks = java.util.regex.Pattern.compile("items/([a-z0-9-]+)\\.jspf")
            .matcher(Files.readString(web.resolve("WEB-INF/picks/items.jspf")));
        while (picks.find()) paths.add("/rv-picks.html#" + picks.group(1));
        var start = DailyTopics.START;
        var first = schedule.today(start);
        assertNull(schedule.today(start.minusDays(1)));
        int count = paths.size();
        for (int i = 0; i < count; i++) {
            var t = schedule.today(start.plusDays(i));
            assertTrue(paths.remove(t.path() + (t.pick() == null ? "" : "#" + t.pick())), t.href());
            assertEquals(t, schedule.select(t, t.path(), null));
            assertEquals(t, schedule.select(schedule.today(start.plusDays(i+2)), t.path(), t.token()));
            assertNull(schedule.select(t, "/", t.token()));
            assertNull(schedule.select(t, t.path(), "invalid"));
        }
        assertTrue(paths.isEmpty());
        assertEquals(first, schedule.today(start.plusDays(count)));
    }
}
