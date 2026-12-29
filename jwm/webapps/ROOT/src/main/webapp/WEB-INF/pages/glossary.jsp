<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<%@ page import="rv.Glossary,static rv.Glossary.*,jakarta.json.JsonObject,java.util.List" %>
<%
  boolean homePage = false, picksPage = false;
  Glossary catalog = (Glossary) request.getAttribute("catalog");
  JsonObject term = (JsonObject) request.getAttribute("term");
  boolean detail = term != null;
  boolean az = Boolean.TRUE.equals(request.getAttribute("az"));
  int number = detail ? catalog.pageOf(term,false) : (Integer) request.getAttribute("number");
  List<JsonObject> visible = detail ? List.of(term) : catalog.visible(number,az);
  int start = (az ? catalog.alphabetical : catalog.grouped).indexOf(visible.get(0));
  String suffix = (az ? " A–Z" : "") + (number > 1 ? " – Page " + number : "");
  String title = "RV Glossary: Terms, Acronyms & Definitions" + suffix;
  String description = "Look up RV terms and acronyms like GVWR, TPMS and shore power. Browse plain-English definitions by category or A–Z, with photos and practical examples.";
  if (detail) {
    String name = term.getString("name");
    String extra = term.getString("descriptor","").split(" \\(")[0];
    title = name + (name.matches("[A-Z]{2,6}") && !extra.isEmpty() ? " (" + extra + ")" : "") + " | RV Glossary";
    description = name + " — " + term.getString("definition").replaceAll("\\s+", " ");
    if (description.length()>160) description = description.substring(0,description.lastIndexOf(' ',157)) + "…";
  } else if (number>1 || az) {
    description = "RV glossary" + suffix + ". Learn about " + visible.get(0).getString("name") + ", " +
      visible.get(visible.size()/2).getString("name") + " and more in Professor Jerry’s guide to RV terminology.";
  }
%>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<meta name="description" content="<%= escape(description) %>">
<title><%= escape(title) %> | Professor Jerry RV</title>
<link rel="stylesheet" href="assets/css/topic-picker.css">
<link rel="stylesheet" href="assets/css/quick-reads.css?v=7">
<link rel="stylesheet" href="assets/css/glossary.css?v=2">
<% if (!detail) { %><script defer src="/assets/js/glossary.js?v=2"></script><% } %>
</head>
<body>
<a class="skip-link" href="<%= detail ? url(term) : "" %>#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
  <section class="inner-page-heading">
    <div class="container">
      <% if (detail) { %>
        <nav aria-label="Breadcrumb"><a href="/">Home</a> / <a href="/glossary.html">RV Glossary</a></nav>
        <h1><%= escape(term.getString("name")) %></h1>
      <% } else { %>
        <img class="quick-reads-college-logo quick-reads-college-logo-hero" src="assets/images/rv-confidence-college-logo.png" width="1136" height="344" alt="RV Confidence College">
        <h1>RV Glossary of Terms<%= suffix %></h1>
        <% if (number==1) { %>
          <p>Heard a term around the campground and wondered what it meant? I was lost before I ever got to the campground. On my first visit to an RV dealership, I guess the salesman wanted to impress me. He rattled off about 20 terms that went right over my head. I didn’t know enough to know what I didn’t know.</p>
          <p>Browse by category or switch to A-Z to look it up. You can also open the <a href="#topic-filter" data-open-topics>Find a Topic</a> index at the top of the page and type in the term you’re looking for.</p>
          <p>We’re just getting started! Check back for new terms as this glossary grows.</p>
        <% } %>
        <label for="glossary-style">Browse terms</label>
        <select id="glossary-style" disabled>
          <option value="category">By Category</option>
          <option value="az" <%= az ? "selected" : "" %>>A-Z</option>
        </select>
        <noscript><a href="<%= page(1,!az) %>"><%= az ? "By category" : "A–Z" %></a></noscript>
      <% } %>
    </div>
  </section>
  <div class="container quick-reads" id="terms">
    <% if (!detail) {
      if (!az && number==1) { %>
        <nav class="quick-reads-index" id="category-index" aria-labelledby="category-heading">
          <h2 id="category-heading">Category Index</h2>
          <ul>
          <% for (JsonObject category : catalog.categories) {
               String name = category.getString("name"); %>
            <li><a href="<%= page(catalog.pageOf(catalog.first(name),false),false) %>#<%= slug(name) %>"><%= escape(name) %></a></li>
          <% } %>
          </ul>
        </nav>
      <% }
      if (catalog.alphabetical.stream().anyMatch(t -> t.getBoolean("recentlyAdded",false))) { %>
        <nav class="quick-reads-index" id="recent-terms" aria-labelledby="recent-heading">
          <h2 id="recent-heading">Recently Added</h2>
          <ul>
          <% for (JsonObject recent : catalog.alphabetical) { if (recent.getBoolean("recentlyAdded",false)) { %>
            <li><a href="<%= url(recent) %>"><%= escape(recent.getString("name")) %></a></li>
          <% }} %>
          </ul>
        </nav>
      <% } %>
      <%@ include file="glossary-pager.jspf" %>
      <div id="bookmark-pages" hidden data-pages="<%= catalog.pages %>">
        <% for (JsonObject entry : catalog.alphabetical) { %>
          <span data-key="<%= entry.getString("id") %>" data-page="<%= catalog.pageOf(entry,az) %>"></span>
        <% } for (JsonObject category : catalog.categories) {
          String name = category.getString("name"); %>
          <span data-key="<%= slug(name) %>" data-page="<%= catalog.pageOf(catalog.first(name),false) %>"></span>
        <% } %>
      </div>
    <% } %>
    <div id="glossary">
      <% String previous = null;
         for (JsonObject item : visible) {
           String category = item.getString("category");
           if (!detail && !az && !category.equals(previous)) {
             if (previous!=null) out.print("</section>");
             previous = category;
             JsonObject group = catalog.categories.stream().filter(c -> c.getString("name").equals(category)).findFirst().get(); %>
             <section class="term-group" tabindex="-1" id="<%= slug(category) %>">
               <h2><%= escape(category) %></h2><p><%= escape(group.getString("description")) %></p>
           <% } %>
           <%@ include file="glossary-card.jspf" %>
      <% } if (previous!=null) out.print("</section>"); %>
    </div>
    <% if (detail) { %>
      <%@ include file="/WEB-INF/shared/topic-signup.jspf" %>
      <nav class="quick-reads-index" aria-label="Related terms">
        <h2>More in <%= escape(term.getString("category")) %></h2>
        <ul>
        <% for (JsonObject related : catalog.related(term)) { %>
          <li><a href="<%= url(related) %>"><%= escape(related.getString("name")) %></a></li>
        <% } %>
        </ul>
        <a href="<%= page(number,false) %>#<%= term.getString("id") %>">See this term in the full glossary</a>
      </nav>
    <% } else { %>
      <%@ include file="glossary-pager.jspf" %>
    <% } %>
  </div>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
