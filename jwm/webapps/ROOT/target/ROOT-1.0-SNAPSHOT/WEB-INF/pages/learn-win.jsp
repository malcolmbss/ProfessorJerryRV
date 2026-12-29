<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<%@ page import="java.util.List,java.util.Map,static rv.Glossary.escape" %>
<%
  boolean homePage=false, picksPage=false;
  String path=request.getRequestURI();
  boolean archive=path.equals("/giveaway-winners.html"), rules=path.equals("/giveaway-rules.html");
  String title=archive ? "Learn & Win Winners" : rules ? "Learn & Win Official Rules" : "Learn & Win RV Accessory Giveaway";
  String description=archive ? "See weekly RV accessory and quarterly custom miniature drawing results, prize choices and claim status from Professor Jerry RV."
    : rules ? "Read the entry limits, eligibility, Central time drawing schedule, prize details and seven-day claim process for Professor Jerry’s Learn & Win."
    : "Explore an RV topic each day for a chance to win useful RV accessories each week and a custom miniature of your RV each quarter. Entry is free.";
%>
<%@ include file="/WEB-INF/shared/head-start.jspf" %>
<title><%= escape(title) %> | Professor Jerry RV</title>
<meta name="description" content="<%= escape(description) %>">
<meta property="og:title" content="<%= escape(title) %>">
<meta property="og:description" content="<%= escape(description) %>">
<meta property="og:type" content="website">
<meta property="og:url" content="<%= request.getAttribute("canonical") %>">
<meta property="og:image" content="https://professorjerryrv.com/assets/images/site-preview.png">
<link rel="stylesheet" href="/assets/css/topic-picker.css">
<link rel="stylesheet" href="/assets/css/learn-win.css">
</head>
<body>
<a class="skip-link" href="#main">Skip to content</a>
<%@ include file="/WEB-INF/shared/header.jspf" %>
<main id="main" class="lw">
  <div class="lw-bar"><nav class="container" aria-label="Learn and Win">
    <a href="/giveaway.html" <%= !archive && !rules ? "aria-current=\"page\"" : "" %>>How it works</a>
    <a href="/giveaway-winners.html" <%= archive ? "aria-current=\"page\"" : "" %>>Winners</a>
    <a href="/giveaway-rules.html" <%= rules ? "aria-current=\"page\"" : "" %>>Official rules</a>
  </nav></div>
  <p class="lw-test"><strong>Staging preview</strong> &middot; Test entries only. No prizes are awarded here.</p>
  <% if (rules) { %>
    <%@ include file="learn-win-rules.jspf" %>
  <% } else { %>
    <% if (!archive) { %>
    <section class="lw-hero">
      <div class="container">
        <div>
          <p class="eyebrow">Professor Jerry’s RV accessory giveaway</p>
          <h1>Learn <span>&amp;</span> Win</h1>
          <p>Pick up an RV tip today. Your free entry gives you a chance to win this week’s accessory and this quarter’s custom miniature of your rig.</p>
          <% if (request.getAttribute("dailyTopic") instanceof rv.DailyTopics.Topic feature) { %>
          <a class="lw-feature" href="<%= escape(feature.href()) %>">
            <small>Topic of the Day &middot; Read and enter</small>
            <strong><%= escape(feature.title()) %> &rarr;</strong>
          </a>
          <% } else { %><p>Check back for the next featured topic.</p><% } %>
          <small>No purchase necessary. One entry per day.</small>
        </div>
        <img src="/assets/images/professorjerry.png" alt="" width="1199" height="1312">
      </div>
    </section>
    <div class="container lw-body">
      <% if (request.getAttribute("weeklyEntries") != null) { %>
      <section class="daily-signup">
        <h2>Your entries</h2>
        <%@ include file="/WEB-INF/shared/entry-counts.jspf" %>
        <% if (Boolean.FALSE.equals(request.getAttribute("canEnter"))) { %><p>You’re entered for today. Come back tomorrow!</p><% } %>
      </section>
      <% } %>
      <section>
        <h2>How to enter</h2>
        <ol class="lw-steps">
          <li><h3>Explore today’s topic</h3>Follow the link above to a glossary term, a Quick Read or one of my Amazon RV Picks.</li>
          <li><h3>Verify your email</h3>Find the Learn &amp; Win box on that page. Enter your email, then use the six-digit code in the same browser and accept the rules.</li>
          <li><h3>Come back tomorrow</h3>If this device remembers you, choose <strong>Enter for today</strong>. You can earn up to seven entries in a full week.</li>
        </ol>
      </section>
      <section>
        <p class="eyebrow">Monday drawings</p>
        <h2>Which accessory would you choose?</h2>
        <p>Each weekly winner picks one of these 3D-printed accessories. Tell us about the available space in your rig when you claim your prize.</p>
        <div class="lw-prizes">
          <article><svg aria-hidden="true" viewBox="0 0 120 72"><path d="M21 15v39l67 10 13-12V13M21 40l65 9 15-12M86 49v15M21 15l65 8 15-10M86 23v12"/><path d="M33 41V24l10 2v17m2 0 4-15 8 2-4 14"/></svg>
          <h3>RV shelf</h3><p>Give the small things that collect on the counter a place of their own.</p></article>
          <article><svg aria-hidden="true" viewBox="0 0 120 72"><path d="M52 15a8 8 0 1 1 11 7l-3 2v7L18 52q-7 7 3 7h78q10 0 3-7L60 31"/></svg>
          <h3>Hangers</h3><p>Keep everyday items organized and within reach in a small space.</p></article>
          <article><svg aria-hidden="true" viewBox="0 0 120 72"><path d="M16 64V8h88v56M35 14v5h50v-5M44 27V17m32 10V17M30 27h60l-6 38H36zM31 34h58M50 43v12m10-12v12m10-12v12"/></svg>
          <h3>Cabinet trash bin</h3><p>Hang a small bin from a bathroom cabinet handle and keep the floor clear.</p></article>
        </div>
      </section>
      <section class="lw-grand">
        <p class="eyebrow">Quarterly grand prize</p>
        <h2>Your rig in miniature</h2>
        <p>Imagine parking a little version of your RV on your desk. I’ll use the winner’s year, make, model and photos to design and 3D print a custom exterior miniature.</p>
        <p>Every eligible daily entry counts toward this drawing, even if you win a weekly accessory.</p>
      </section>
    <% } else { %>
    <div class="container lw-body">
      <p class="eyebrow">Professor Jerry RV</p>
      <h1>Learn &amp; Win winners</h1>
      <p>Weekly drawings are on Mondays. Grand prize drawings are on January 1, April 1, July 1 and October 1.</p>
    <% } %>
      <section>
        <h2><%= archive ? "Drawing results" : "Recent winners" %></h2>
        <% if (!(request.getAttribute("results") instanceof List<?> results)) { %>
          <p>We couldn’t load the results. Please try again later.</p>
        <% } else if (results.isEmpty()) { %>
          <p>No winners have been selected yet. Check back after the first drawing.</p>
        <% } else { %>
          <div class="lw-scroll"><table>
          <thead><tr><th scope="col">Drawing</th><th scope="col">Winner</th><th scope="col">Prize</th></tr></thead>
          <tbody>
          <% for (Object item:results) { Map<?,?> row=(Map<?,?>)item; %>
            <tr><th scope="row"><%= escape(row.get("day").toString()) %><small><%= "Grand".equals(row.get("kind")) ? "Grand prize" : "Weekly" %></small></th>
              <td><%= escape(row.get("display_name").toString()) %></td><td><%= escape(row.get("prize").toString()) %></td></tr>
          <% } %>
          </tbody></table></div>
        <% } %>
        <% if (!archive) { %><a class="text-link" href="/giveaway-winners.html">See all drawing results &rarr;</a>
        <% } else { %>
          <p>We post a first name and last initial only after a winner claims a prize and gives permission. Otherwise, the listing stays anonymous.</p>
          <h2>Did you get a winner email?</h2>
          <p>You have seven days from notification to <a href="/giveaway/claim.html">claim your prize</a> with the selected email address. We never ask you to pay a fee or give us a credit card.</p>
          <a class="button button-dark" href="/giveaway.html">Explore Learn &amp; Win</a>
        <% } %>
      </section>
      <% if (!archive) { %>
      <section><h2>Frequently asked questions</h2>
        <details><summary>When do my entries reset?</summary><p>Weekly entries reset at midnight Monday, Central time. Grand prize entries reset at midnight on January 1, April 1, July 1 and October 1. No second signup is needed.</p></details>
        <details><summary>Can I enter from an older Facebook post?</summary><p>Yes. The post opens its original topic. Your entry counts for the day you submit it. Visiting several topics won’t earn extra entries.</p></details>
        <details><summary>Do I have to buy anything or follow a page?</summary><p>No. You don’t need to buy anything, visit Amazon, follow a page, share a post or join a mailing list.</p></details>
        <details><summary>How will I know if I win?</summary><p>Look for an email from noreply@professorjerryrv.com. You have seven days to claim your prize. We’ll cover standard shipping to eligible destinations.</p></details>
        <details><summary>Will I need a new code every day?</summary><p>Leave Remember Me checked on your own device. Each visit renews your sign-in for 90 days. Sign out on shared devices.</p></details>
        <p><a class="text-link" href="/giveaway-rules.html">Read the full Learn &amp; Win rules &rarr;</a></p>
      </section>
      <% } %>
    </div>
  <% } %>
</main>
<%@ include file="/WEB-INF/shared/footer.jspf" %>
<%@ include file="/WEB-INF/shared/scripts.jspf" %>
</body></html>
