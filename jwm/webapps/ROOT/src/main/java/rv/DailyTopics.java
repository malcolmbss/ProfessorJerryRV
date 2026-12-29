package rv;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

public final class DailyTopics {
    static final LocalDate START = LocalDate.of(2027, 1, 1);
    static final ZoneId CENTRAL = ZoneId.of("America/Chicago");
    public record Topic(String title, String href, String path, String token, String pick) {}
    private final List<Topic> ordered = new ArrayList<>();
    private final Map<String,Topic> byToken = new HashMap<>();
    String title(String token) { return byToken.containsKey(token) ? byToken.get(token).title() : token; }

    DailyTopics(InputStream source) throws IOException {
        try (var reader = new BufferedReader(new InputStreamReader(source, StandardCharsets.UTF_8))) {
            reader.readLine();
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.split("\t");
                URI link = URI.create(fields[3]);
                String token = link.getQuery().substring("topic=".length());
                var topic = new Topic(fields[2], fields[3].substring("https://professorjerryrv.com".length()),
                    link.getPath(), token, link.getFragment());
                if (!START.plusDays(ordered.size()).equals(LocalDate.parse(fields[0]))
                        || !fields[3].startsWith("https://professorjerryrv.com/")
                        || !link.getQuery().matches("topic=[a-f0-9]{16}")
                        || byToken.putIfAbsent(token, topic) != null)
                    throw new IOException("Invalid daily topic on " + fields[0]);
                ordered.add(topic);
            }
        }
        if (ordered.isEmpty()) throw new IOException("Empty daily topic schedule");
    }

    Topic today(LocalDate day) {
        long elapsed = ChronoUnit.DAYS.between(START, day);
        return elapsed < 0 ? null : ordered.get((int)(elapsed % ordered.size()));
    }

    // The link selects content only. It must never determine entry dates or eligibility.
    Topic select(Topic current, String path, String token) {
        Topic selected = token == null ? current : byToken.get(token);
        return selected != null && selected.path().equals(path) ? selected : null;
    }
}
