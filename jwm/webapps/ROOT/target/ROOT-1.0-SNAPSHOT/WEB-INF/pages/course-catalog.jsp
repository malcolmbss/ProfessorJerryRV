<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<% boolean homePage = false; boolean picksPage = false; %>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<meta name="description" content="Browse private RV training, consulting, and group seminars from RV Confidence College.">
<title>Course Catalog | RV Confidence College | Professor Jerry RV</title>
<link rel="stylesheet" href="assets/css/rv-confidence-college.css">
<link rel="stylesheet" href="assets/css/course-catalog.css">
</head>
<body>
<a class="skip-link" href="#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
  <section class="inner-page-heading catalog-heading">
    <div class="container">
      <img src="/assets/images/rv-confidence-college-logo.png" alt="RV Confidence College"
           width="1136" height="344" class="rv-confidence-college-logo">
      <h1>Course Catalog</h1>
      <p><a class="text-link" href="services.html#training">Back to RV Confidence College</a></p>
    </div>
  </section>
  <div class="container catalog-list">
    <section class="catalog-group" id="short-online-courses">
      <h2>Short Online Courses</h2>
      <p>Quick reads you can finish in under 10 minutes. <a href="quick-reads.html">Browse the article index</a>.</p>
      <table aria-label="Short Online Courses">
        <thead><tr><th scope="col">Article</th><th scope="col">What it covers</th></tr></thead>
        <tbody>
          <tr>
            <th scope="row"><a href="quick-reads.html#rv-language">Does RVing Come With a New Language?</a></th>
            <td>How to make sense of campground slang and find unfamiliar terms in the RV glossary.</td>
          </tr>
          <tr>
            <th scope="row"><a href="quick-reads.html#rv-rated-smoke-detectors">Why RV-Rated Smoke Detectors Matter</a></th>
            <td>What to look for in an RV smoke alarm.</td>
          </tr>
          <tr>
            <th scope="row"><a href="quick-reads.html#rv-water-heater-anode-rods">What Is an Anode Rod, and Why Should I Care?</a></th>
            <td>The role of an anode rod in RV water heater maintenance.</td>
          </tr>
          <tr>
            <th scope="row"><a href="quick-reads.html#dangerous-rv-pedestal">Is This the Most Dangerous Pedestal You Could Plug Into?</a></th>
            <td>A visual comparison of campsite power pedestal conditions. Article in progress.</td>
          </tr>
          <tr>
            <th scope="row"><a href="quick-reads.html#towing-with-a-smaller-truck">What If I Don't Have a Really Large Truck for Towing?</a></th>
            <td>Choosing a trailer for your truck. Article coming soon.</td>
          </tr>
          <tr>
            <th scope="row"><a href="quick-reads.html#rv-theft-and-burglary">Is My RV at Risk of Being Stolen or Burglarized?</a></th>
            <td>RV theft and break-in prevention. Article coming soon.</td>
          </tr>
        </tbody>
      </table>
    </section>
    <section class="catalog-group">
      <h2>Private One-on-One Courses &amp; Consulting</h2>
      <table aria-label="Private One-on-One Courses &amp; Consulting">
        <thead><tr><th scope="col">Course</th><th scope="col">What it covers</th></tr></thead>
        <tbody>
          <tr>
            <th scope="row"><a href="services.html#prepurchaseconsultation">Pre-Purchase Consultation</a></th>
            <td>Compare RVs, review fit and towing questions, and prepare for the dealership.</td>
          </tr>
          <tr>
            <th scope="row"><a href="services.html#walkthrough">Personalized RV Training Walkthrough</a></th>
            <td>Practice campsite setup and learn how to use the systems on your own RV.</td>
          </tr>
          <tr>
            <th scope="row"><a href="services.html#consulting">RV Consulting &amp; Troubleshooting</a></th>
            <td>Work one-on-one through a specific RV question or problem.</td>
          </tr>
        </tbody>
      </table>
    </section>
    <section class="catalog-group">
      <h2>Group Seminars</h2>
      <table aria-label="Group Seminars">
        <thead><tr><th scope="col">Course</th><th scope="col">What it covers</th></tr></thead>
        <tbody>
          <tr>
            <th scope="row"><a href="services.html#electrical-basics">RV Electrical System Basics</a></th>
            <td>Learn the basic terms and trace how power gets to the equipment in your RV.</td>
          </tr>
          <tr>
            <th scope="row"><a href="services.html#electrical-power-sources">Batteries, Solar, Generators, and Shore Power</a></th>
            <td>See what each power source does and estimate what you need for the way you camp.</td>
          </tr>
          <tr>
            <th scope="row"><a href="services.html#electrical-ac-dc">120V, 12V, Inverters, Converters, 30A/50A</a></th>
            <td>Follow AC and DC power through the RV and learn what converters and inverters do.</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
