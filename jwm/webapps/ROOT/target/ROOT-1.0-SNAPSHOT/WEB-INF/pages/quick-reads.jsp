<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<% boolean homePage = false; boolean picksPage = false; %>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<meta name="description" content="Browse quick-read RV safety and maintenance articles from RV Confidence College.">
<title>Quick-Read Articles | RV Confidence College | Professor Jerry RV</title>
<link rel="stylesheet" href="assets/css/quick-reads.css">
</head>
<body>
<a class="skip-link" href="#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main">
  <section class="inner-page-heading">
    <div class="container">
      <p class="eyebrow">RV Confidence College</p>
      <h1>Quick-Read Articles</h1>
      <p>Short Online Courses you can read in under 10 minutes.</p>
      <p><a class="text-link" href="course-catalog.html#short-online-courses">View the course catalog</a></p>
    </div>
  </section>
  <div class="container quick-reads">
    <nav class="quick-reads-index" aria-labelledby="article-index">
      <h2 id="article-index">Article Index</h2>
      <ul>
        <li><a href="#rv-rated-smoke-detectors">Why RV-Rated Smoke Detectors Matter</a></li>
        <li><a href="#rv-water-heater-anode-rods">What Is an Anode Rod, and Why Should I Care?</a></li>
      </ul>
    </nav>
    <article class="quick-read-card" id="rv-rated-smoke-detectors" aria-labelledby="smoke-heading">
      <p class="eyebrow">RV Safety</p>
      <h2 id="smoke-heading">Why RV-Rated Smoke Detectors Matter</h2>
      <img class="quick-read-image" src="assets/images/rv-smoke-alarm-header.png"
           width="1254" height="1254" alt="White smoke detector with a large question mark and the words RV-Rated?">
      <p>Are you aware that the last bump your RV hit on the highway could have totally disabled your smoke detector? Just like everything else in your RV, your smoke detector gets bounced around while driving. Residential smoke detectors are not designed for bouncing. If you have a residential smoke detector installed in your RV, a big bump in the road could possibly cause the battery to become unseated and lose its connection. That is why you should only use <strong>RV-rated</strong> smoke detectors in your RV. <strong>RV-rated</strong> smoke detectors have a locking mechanism that holds the battery in place while driving on rough roads. Unfortunately, the RV rating statement is typically in very small print on the smoke detector itself, and the fact that it is not <strong>RV-rated</strong> is rarely mentioned in online catalogs. Most smoke detectors in Amazon and other stores are <strong>not</strong> <strong>RV-rated</strong>. I found only one a few months ago. So look closely for the <strong>RV-rated</strong> statement before purchasing.</p>
      <p>Now would be a good time to twist that smoke detector loose and look for the <strong>RV-rated</strong> statement. Also check the date on your detector and check the battery.</p>
      <p>Your smoke detector is just one of many items I inspect with the "Health and Wellness" option in my <a href="services.html#essentials-inspection">Essentials RV Inspection</a>.</p>
    </article>
    <article class="quick-read-card" id="rv-water-heater-anode-rods" aria-labelledby="anode-heading">
      <p class="eyebrow">RV Maintenance</p>
      <h2 id="anode-heading">What Is an Anode Rod, and Why Should I Care?</h2>
      <img class="quick-read-image" src="assets/images/rv-anode-rods-header.png"
           width="2172" height="724" alt="New and worn anode rods with the worn rod reduced to a thin core" loading="lazy">
      <p>Some RV water heaters have a steel tank containing an anode rod. The rod is designed to corrode first, helping protect the tank from corrosion and rust. If yours is down to a bare wire like the one pictured, it&rsquo;s time to replace it.</p>
      <p>A water heater flush helps clear out sediment that settles at the bottom of the tank. It&rsquo;s also a good time to check and replace the anode rod if your RV water heater uses one and it's worn.</p>
      <p>Learn more about my RV water heater flush service <a href="https://professorjerryrv.com/services.html#waterheaterflush">here</a>.</p>
    </article>
  </div>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body>
</html>
