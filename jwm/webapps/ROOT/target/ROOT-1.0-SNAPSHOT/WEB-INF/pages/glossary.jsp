<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<% boolean homePage = false; boolean picksPage = false; %>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<meta name="description" content="Look up RV terms by category or in alphabetical order.">
<title>RV Glossary of Terms | RV Confidence College | Professor Jerry RV</title>
<link rel="stylesheet" href="assets/css/topic-picker.css">
<link rel="stylesheet" href="assets/css/quick-reads.css?v=7">
<link rel="stylesheet" href="assets/css/glossary.css">
<script defer src="assets/js/glossary.js"></script>
</head>
<body>
<a class="skip-link" href="#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
  <section class="inner-page-heading">
    <div class="container">
      <img class="quick-reads-college-logo quick-reads-college-logo-hero" src="assets/images/rv-confidence-college-logo.png" width="1136" height="344" alt="RV Confidence College">
      <h1>RV Glossary of Terms</h1>
      <p>Heard a term around the campground and wondered what it meant? I was lost before I ever got to the campground. On my first visit to an RV dealership, I guess the salesman wanted to impress me. He rattled off about 20 terms that went right over my head. I didn’t know enough to know what I didn’t know.</p>
      <p>Browse by category or switch to A-Z to look it up. You can also open the <a href="#topic-filter" data-open-topics>Find a Topic</a> index at the top of the page and type in the term you’re looking for.</p>
      <p>We’re just getting started! Check back for new terms as this glossary grows.</p>
      <label for="glossary-style">Browse terms</label>
      <select id="glossary-style" disabled>
        <option value="category">By Category</option>
        <option value="az">A-Z</option>
      </select>
    </div>
  </section>
  <div class="container quick-reads">
    <nav class="quick-reads-index" id="category-index" aria-labelledby="category-heading" tabindex="-1" hidden>
      <h2 id="category-heading">Category Index</h2>
      <ul></ul>
    </nav>
    <nav class="quick-reads-index" id="recent-terms" aria-labelledby="recent-heading" hidden>
      <h2 id="recent-heading">Recently Added</h2>
      <ul></ul>
    </nav>
    <nav class="glossary-pages" aria-label="Glossary pages" tabindex="-1"></nav>
    <div id="glossary">
      <p role="status">Loading terms…</p>
    </div>
    <nav class="glossary-pages" aria-label="Glossary pages"></nav>
  </div>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
