<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<% boolean homePage = false; boolean picksPage = false; %>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<meta name="description" content="Browse quick-read RV safety and maintenance articles from RV Confidence College.">
<title>Quick-Read Articles | RV Confidence College | Professor Jerry RV</title>
<link rel="stylesheet" href="assets/css/topic-picker.css">
<link rel="stylesheet" href="assets/css/quick-reads.css?v=8">
</head>
<body>
<a class="skip-link" href="#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
  <section class="inner-page-heading">
    <div class="container">
      <img class="quick-reads-college-logo quick-reads-college-logo-hero" src="assets/images/rv-confidence-college-logo.png" width="1136" height="344" alt="RV Confidence College">
      <h1>Quick-Read Articles</h1>
      <p>Short Online Courses you can read in under 10 minutes.</p>
      <p><a class="text-link" href="course-catalog.html#short-online-courses">View the course catalog</a></p>
    </div>
  </section>
  <div class="container quick-reads">
    <nav class="quick-reads-index" aria-labelledby="article-index">
      <img class="quick-reads-college-logo" src="assets/images/rv-confidence-college-logo.png" width="1136" height="344" alt="RV Confidence College">
      <h2 id="article-index">Article Index</h2>
      <ul>
        <li><a href="#rv-language">Does RVing Come With a New Language?</a></li>
        <li><a href="#rv-rated-smoke-detectors">Why RV-Rated Smoke Detectors Matter</a></li>
        <li><a href="#rv-water-heater-anode-rods">What Is an Anode Rod, and Why Should I Care?</a></li>
        <li><a href="#dangerous-rv-pedestal">Is This the Most Dangerous Pedestal You Could Plug Into?</a></li>
        <li><a href="#rv-theft-and-burglary">Is My RV at Risk of Being Stolen or Burglarized?</a></li>
        <li><a href="#towing-with-a-smaller-truck">What If I Don't Have a Really Large Truck for Towing?</a></li>
      </ul>
    </nav>
<%@ include file="/WEB-INF/quick-reads/rv-language.jspf" %>
<%@ include file="/WEB-INF/quick-reads/rv-rated-smoke-detectors.jspf" %>
<%@ include file="/WEB-INF/quick-reads/rv-water-heater-anode-rods.jspf" %>
<%@ include file="/WEB-INF/quick-reads/dangerous-rv-pedestal.jspf" %>
<%@ include file="/WEB-INF/quick-reads/rv-theft-and-burglary.jspf" %>
<%@ include file="/WEB-INF/quick-reads/towing-with-a-smaller-truck.jspf" %>
  </div>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
