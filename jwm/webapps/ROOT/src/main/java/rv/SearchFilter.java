package rv;

import jakarta.json.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import static rv.Glossary.*;

public final class SearchFilter extends HttpFilter {
    private static final String SITE = "https://professorjerryrv.com";
    private static final String BRAND = "Professor Jerry RV";
    private static final String LABEL = "RV Glossary";
    private Glossary glossary;
    private DailyTopics topics;
    private Giveaway giveaway;
    private boolean production;
    private String sitemap;
    private final Map<String,String> routes = new TreeMap<>();

    @Override public void init() {
        var context = getServletContext();
        production = SITE.equals(context.getInitParameter("deploymentOrigin"));
        if (production || "https://staging.professorjerryrv.com".equals(context.getInitParameter("deploymentOrigin"))) {
            try { giveaway = new Giveaway(production); }
            catch (Exception e) { context.log("Signup unavailable: " + e.getClass().getSimpleName()); }
        }
        glossary = new Glossary(context);
        try {
            topics = new DailyTopics(context.getResourceAsStream("/WEB-INF/daily-topics.tsv"));
        } catch (Exception e) {
            context.log("Daily topics unavailable", e);
        }
        routes.put("/", "Home");
        context.getServletRegistrations().values().forEach(reg -> {
            for (String path : reg.getMappings()) {
                if (!path.matches("/[a-z0-9-]+\\.html") || Set.of("/index.html","/contact.html").contains(path)) continue;
                String label = path.substring(1, path.length()-5).replace('-', ' ');
                routes.put(path, path.equals(INDEX) ? LABEL : (Character.toUpperCase(label.charAt(0))
                    + label.substring(1)).replace("Rv ", "RV ").replace("Termsandconditions","Terms and conditions"));
            }
        });
        routes.put("/giveaway.html","Learn & Win");
        routes.put("/giveaway-rules.html","Learn & Win Rules");
        routes.put("/giveaway-winners.html","Learn & Win Winners");
        var xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        routes.keySet().forEach(path -> entry(xml, path));
        QuickRead.visible(false).stream().forEach(a -> entry(xml, a.path()));
        for (int n=2; n<=glossary.pages; n++) entry(xml, page(n,false));
        glossary.alphabetical.forEach(term -> entry(xml, url(term)));
        sitemap = xml.append("</urlset>").toString();
    }

    private static void entry(StringBuilder xml, String path) {
        xml.append("<url><loc>").append(SITE).append(escape(path)).append("</loc></url>\n");
    }

    private static JsonObjectBuilder schema(String type) {
        return Json.createObjectBuilder().add("@context","https://schema.org").add("@type",type);
    }

    private static JsonObjectBuilder crumb(int n, String label, String path) {
        return Json.createObjectBuilder().add("@type","ListItem").add("position",n)
            .add("name",label).add("item",SITE + path);
    }

    @Override protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI();
        boolean staging = !production || req.getServerName().equalsIgnoreCase("staging.professorjerryrv.com");
        if (staging) res.setHeader("X-Robots-Tag","noindex");
        if (path.equals(DrawingPortal.ADMIN) || path.equals(DrawingPortal.INVENTORY) || path.equals(DrawingPortal.CLAIM)) {
            if (giveaway == null) { res.sendError(404); return; }
            giveaway.portal.handle(req,res,topics);
            return;
        }
        if (path.equals("/robots.txt") || path.equals("/sitemap.xml")) {
            boolean robots = path.endsWith(".txt");
            res.setContentType(robots ? "text/plain;charset=UTF-8" : "application/xml;charset=UTF-8");
            res.getWriter().write(robots ? "User-agent: *\nAllow: /\n" +
                (staging ? "Disallow: /assets/images/\n" : "Sitemap: " + SITE + "/sitemap.xml\n") : sitemap);
            return;
        }
        if (path.equals("/index.html") || path.equals("/index.jsp")) path = "/";
        if (giveaway != null && "GET".equals(req.getMethod())
                && (routes.containsKey(path) || path.startsWith("/quick-reads/") || path.startsWith("/glossary/")))
            giveaway.visit(req,res);
        if (giveaway != null && (path.equals("/giveaway.html") || path.equals("/giveaway-winners.html"))) {
            res.setHeader("Cache-Control","private, no-store");
            giveaway.results(req,path.equals("/giveaway-winners.html"));
        }
        if (topics != null && (path.equals("/") || path.equals("/giveaway.html") || path.equals("/rv-picks.html")
                || path.startsWith("/glossary/") || path.startsWith("/quick-reads/"))) {
            if (!res.containsHeader("Cache-Control")) res.setHeader("Cache-Control", "no-cache");
            var current = topics.today(java.time.LocalDate.now(DailyTopics.CENTRAL));
            if (current == null && (staging || java.time.LocalDate.now(DailyTopics.CENTRAL).equals(DailyTopics.START.minusDays(1)))) current = topics.today(DailyTopics.START);
            if (current != null) {
                req.setAttribute("dailyTopic", current);
                var selected = topics.select(current, path, req.getParameter("topic"));
                if (selected != null && giveaway != null && giveaway.handle(req,res,selected)) return;
            }
        }
        String label = routes.get(path);
        var graph = Json.createArrayBuilder();
        req.setAttribute("showPreviews", !production);
        QuickRead article = null;
        if (path.startsWith("/quick-reads/")) {
            for (QuickRead candidate : QuickRead.visible(!production)) {
                if (candidate.path().equals(path)) article = candidate;
            }
            if (article == null) { res.sendError(404); return; }
            label = article.title();
            req.setAttribute("article",article);
            req.setAttribute("catalog",glossary);
            req.setAttribute("shareImage",SITE + article.imagePath());
            if (article.published()) {
                graph.add(schema("Article").add("headline",label).add("articleSection",article.category())
                    .add("description",article.summary()).add("mainEntityOfPage",SITE + path)
                    .add("image",SITE + article.imagePath())
                    .add("author",Json.createObjectBuilder().add("@type","Person")
                        .add("name","Professor Jerry").add("url",SITE + "/about.html"))
                    .add("publisher",Json.createObjectBuilder().add("@type","Organization")
                        .add("name",BRAND).add("url",SITE + "/")));
            }
        }
        boolean detail = path.startsWith("/glossary/");
        boolean az = path.equals(INDEX) && "az".equals(req.getParameter("view"));
        if (detail || path.equals(INDEX)) {
            req.setAttribute("catalog", glossary);
            if (detail) {
                String file = path.substring("/glossary/".length());
                JsonObject term = file.endsWith(".html") ? glossary.byId.get(file.substring(0,file.length()-5)) : null;
                if (term == null) { res.sendError(404); return; }
                label = term.getString("name");
                req.setAttribute("term",term);
                graph.add(schema("DefinedTerm").add("name",label).add("url",SITE + path)
                    .add("description",term.getString("definition")).add("inDefinedTermSet",SITE + INDEX));
            } else {
                int n;
                try { n = Integer.parseInt(Objects.requireNonNullElse(req.getParameter("page"),"1")); }
                catch (NumberFormatException ex) { n = 0; }
                if (n<1 || n>glossary.pages) { res.sendError(404); return; }
                req.setAttribute("number", n);
                req.setAttribute("az",az);
                path = page(n,az);
                label = LABEL + (az ? " A–Z" : "") + (n>1 ? " – Page " + n : "");
                graph.add(schema("DefinedTermSet").add("name",label).add("url",SITE + path));
            }
        }
        if (label != null) {
            if (path.equals("/")) {
                graph.add(schema("Organization").add("name",BRAND).add("url",SITE+"/")
                    .add("logo",SITE+"/assets/images/logo-banner.png")
                    .add("sameAs",Json.createArrayBuilder().add("https://www.facebook.com/ProfessorJerryRV")
                        .add("https://www.youtube.com/channel/UC1BE1_693tD3UU0xYY4NORQ")));
            } else {
                var items = Json.createArrayBuilder().add(crumb(1,"Home","/"));
                if (detail) items.add(crumb(2,LABEL,INDEX));
                if (article != null) items.add(crumb(2,"Quick Reads",QuickRead.INDEX));
                items.add(crumb(detail || article != null ? 3 : 2,label,path));
                graph.add(schema("BreadcrumbList").add("itemListElement",items));
            }
            req.setAttribute("canonical",escape(SITE + path));
            req.setAttribute("schemaJson",graph.build().toString().replace("<","\\u003c"));
            req.setAttribute("noindex",staging || az || (article != null && !article.published()));
        }
        chain.doFilter(req,res);
    }

    @Override public void destroy() {
        if (giveaway != null) giveaway.close();
    }
}
