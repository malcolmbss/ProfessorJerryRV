package rv;

import jakarta.json.*;
import jakarta.servlet.ServletContext;
import java.text.Collator;
import java.util.*;
import java.util.stream.Collectors;

public final class Glossary {
    public static final String INDEX = "/glossary.html";
    private static final int SIZE = 10;
    public final List<JsonObject> alphabetical, grouped, categories;
    public final Map<String,JsonObject> byId;
    public final int pages;

    private static List<JsonObject> read(ServletContext context, String file) {
        var order = Collator.getInstance(Locale.ENGLISH);
        try (var reader = Json.createReader(context.getResourceAsStream("/assets/" + file + ".json"))) {
            return reader.readArray().getValuesAs(JsonObject.class).stream()
                .sorted(Comparator.comparing(o -> o.getString("name"), order)).toList();
        }
    }

    public Glossary(ServletContext context) {
        alphabetical = read(context, "glossary");
        byId = alphabetical.stream().collect(Collectors.toUnmodifiableMap(t -> t.getString("id"), t -> t));
        if (byId.keySet().stream().anyMatch(id -> !id.matches("[a-z0-9-]+")))
            throw new IllegalArgumentException("Invalid glossary slug");
        var groups = alphabetical.stream().collect(Collectors.groupingBy(t -> t.getString("category")));
        categories = read(context, "glossary-categories").stream()
            .filter(c -> groups.containsKey(c.getString("name"))).toList();
        grouped = categories.stream().flatMap(c -> groups.get(c.getString("name")).stream()).toList();
        if (grouped.size() != alphabetical.size()) throw new IllegalArgumentException("Check glossary categories");
        pages = (grouped.size() + SIZE - 1) / SIZE;
    }

    public static String slug(String category) {
        return "category-" + category.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    public static String url(JsonObject term) {
        return "/glossary/" + term.getString("id") + ".html";
    }

    public static String page(int n, boolean az) {
        if (n == 1) return INDEX + (az ? "?view=az" : "");
        return INDEX + (az ? "?view=az&page=" : "?page=") + n;
    }

    public int pageOf(JsonObject term, boolean az) {
        return (az ? alphabetical : grouped).indexOf(term) / SIZE + 1;
    }

    public List<JsonObject> visible(int n, boolean az) {
        var all = az ? alphabetical : grouped;
        return all.subList((n - 1) * SIZE, Math.min(n * SIZE, all.size()));
    }

    public JsonObject first(String category) {
        return grouped.stream().filter(t -> t.getString("category").equals(category)).findFirst().orElseThrow();
    }

    public List<JsonObject> related(JsonObject term) {
        String category = term.getString("category");
        String id = term.getString("id");
        var family = Set.of("microlite", "minilite", "ultralite");
        var plugs = Set.of("four-way-plug", "seven-way-plug");
        return alphabetical.stream().filter(t -> !t.equals(term) && t.getString("category").equals(category))
            .sorted(Comparator.comparingInt(t -> {
                String other = t.getString("id");
                if (plugs.contains(id) && plugs.contains(other)) return 0;
                if (family.contains(id) && family.contains(other)) return 0;
                if (term.getString("definition").toLowerCase(Locale.ROOT)
                        .contains(t.getString("name").toLowerCase(Locale.ROOT))) return 1;
                return Math.abs(grouped.indexOf(t) - grouped.indexOf(term)) + 1;
            })).limit(4).toList();
    }

    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
