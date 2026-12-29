<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<%@ page import="rv.QuickRead,rv.Glossary,static rv.Glossary.escape" %>
<%
  boolean homePage = false, picksPage = false;
  QuickRead article = (QuickRead) request.getAttribute("article");
  String title = article == null ? "Quick Reads on RV Safety, Maintenance and Terminology" : article.title();
  String description = article == null
      ? "Read Professor Jerry’s short guides to campsite power, smoke detectors, water heater maintenance and the language you’ll hear at RV dealerships."
      : article.summary();
%>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<title><%= escape(title) %> | Professor Jerry RV</title>
<meta name="description" content="<%= escape(description) %>">
<meta property="og:title" content="<%= escape(title) %>">
<meta property="og:description" content="<%= escape(description) %>">
<meta property="og:site_name" content="Professor Jerry RV">
<meta property="og:url" content="<%= request.getAttribute("canonical") %>">
<meta property="og:type" content="<%= article != null && article.published() ? "article" : "website" %>">
<meta property="og:image" content="<%= article == null ? "https://professorjerryrv.com/assets/images/site-preview.png" : request.getAttribute("shareImage") %>">
<meta property="og:image:alt" content="<%= article == null ? "Professor Jerry RV" : escape(article.alt()) %>">
<meta name="twitter:card" content="summary_large_image">
<% if (article == null) { %>
  <script defer src="/assets/js/quick-reads.js"></script>
<% } else if (article.published()) { %>
  <meta name="author" content="Professor Jerry">
<% } %>
<link rel="stylesheet" href="assets/css/topic-picker.css">
<link rel="stylesheet" href="assets/css/quick-reads.css?v=9">
</head>
<body>
<a class="skip-link" href="<%= article == null ? "" : article.path() %>#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
<% if (article == null) { %>
  <section class="inner-page-heading">
    <div class="container">
      <img class="quick-reads-college-logo quick-reads-college-logo-hero" src="assets/images/rv-confidence-college-logo.png" width="1136" height="344" alt="RV Confidence College">
      <h1 id="article-index">Quick Reads</h1>
      <p>Practical RV lessons you can read in under 10 minutes.</p>
      <a class="text-link" href="/course-catalog.html#short-online-courses">View the course catalog</a>
    </div>
  </section>
  <div class="container quick-reads read-library">
    <% for (QuickRead entry : QuickRead.visible(Boolean.TRUE.equals(request.getAttribute("showPreviews")))) { %>
      <article class="quick-read-card read-preview" id="<%= entry.id() %>">
        <img src="<%= entry.imagePath() %>" alt="<%= escape(entry.alt()) %>" loading="lazy">
        <div>
          <p class="eyebrow"><%= escape(entry.category()) %><%= entry.published() ? "" : " · Coming soon" %></p>
          <h2 id="<%= entry.headingId() %>"><a href="<%= entry.path() %>"><%= escape(entry.title()) %></a></h2>
          <p><%= escape(entry.summary()) %></p>
          <a class="text-link" href="<%= entry.path() %>"><%= entry.published() ? "Read more" : "View preview" %><span class="sr-only"> about <%= escape(entry.title()) %></span></a>
        </div>
      </article>
    <% } %>
  </div>
<% } else {
     Glossary catalog = (Glossary) request.getAttribute("catalog"); %>
  <div class="container quick-reads">
    <nav aria-label="Breadcrumb"><a href="/">Home</a> / <a href="/quick-reads.html">Quick Reads</a> / <%= escape(article.category()) %></nav>
    <article class="quick-read-card read-detail" id="<%= article.id() %>" aria-labelledby="<%= article.headingId() %>">
      <p class="eyebrow"><%= escape(article.category()) %></p>
      <h1 id="<%= article.headingId() %>"><%= escape(article.title()) %></h1>
      <% if (article.published()) { %>
        <p class="read-author">By <a href="/about.html">Professor Jerry</a></p>
      <% } %>
      <% if (article.id().equals("rv-language")) { %>
        <%@ include file="/WEB-INF/quick-reads/rv-language.jspf" %>
      <%  } else if (article.id().equals("rv-rated-smoke-detectors")) { %>
        <%@ include file="/WEB-INF/quick-reads/rv-rated-smoke-detectors.jspf" %>
      <%  } else if (article.id().equals("rv-water-heater-anode-rods")) { %>
        <%@ include file="/WEB-INF/quick-reads/rv-water-heater-anode-rods.jspf" %>
      <%  } else if (article.id().equals("dangerous-rv-pedestal")) { %>
        <%@ include file="/WEB-INF/quick-reads/dangerous-rv-pedestal.jspf" %>
      <%  } else if (article.id().equals("rv-theft-and-burglary")) { %>
        <%@ include file="/WEB-INF/quick-reads/rv-theft-and-burglary.jspf" %>
      <% } else if (article.id().equals("how-level-do-i-really-need-to-be")) { %>
        <%@ include file="/WEB-INF/quick-reads/how-level-do-i-really-need-to-be.jspf" %>
      <%  } else if (article.id().equals("towing-with-a-smaller-truck")) { %>
        <%@ include file="/WEB-INF/quick-reads/towing-with-a-smaller-truck.jspf" %>
      <% } else if (article.id().equals("replacing-your-propane-tank")) { %>
        <%@ include file="/WEB-INF/quick-reads/replacing-your-propane-tank.jspf" %>
      <% } else if (article.id().equals("are-chocks-enough")) { %>
        <%@ include file="/WEB-INF/quick-reads/are-chocks-enough.jspf" %>
      <% } else if (!article.published()) { %>
        <p><strong>Coming soon</strong></p>
        <p><%= escape(article.summary()) %></p>
        <img src="<%= article.imagePath() %>" alt="<%= escape(article.alt()) %>" style="width:100%; height:auto">
        <% if (article.id().equals("diy-rv-winterizing")) { %>
          <img src="/assets/images/rv-antifreeze.png" alt="RV antifreeze for winterizing the plumbing" style="max-width:100%; height:auto">
        <% } %>
      <% } %>
      <%@ include file="/WEB-INF/shared/topic-signup.jspf" %>
    </article>
    <nav class="quick-reads-index read-links" aria-label="Further reading">
      <h2>Related RV terms</h2>
      <ul>
        <% for (String id : article.terms()) { %>
          <li><a href="/glossary/<%= id %>.html"><%= escape(catalog.byId.get(id).getString("name")) %></a></li>
        <% } %>
      </ul>
      <h2>More Quick Reads</h2>
      <ul>
        <% for (QuickRead other : QuickRead.ALL) { if (other.published() && other != article) { %>
          <li><a href="<%= other.path() %>"><%= escape(other.title()) %></a></li>
        <% }} %>
      </ul>
      <a href="/quick-reads.html">All Quick Reads</a> · <a href="/course-catalog.html">RV training courses</a>
    </nav>
  </div>
<% } %>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
