<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" isELIgnored="true" %>
<%@ page import="java.util.List,java.util.Map,static rv.Glossary.escape" %>
<%
  boolean homePage=false, picksPage=false;
  String path=request.getRequestURI();
  boolean archive=path.equals("/giveaway-winners.html"), rules=path.equals("/giveaway-rules.html");
  String title=archive ? "Learn & Win Winners" : rules ? "Learn & Win Official Rules" : "Learn & Win RV Accessory Giveaway";
  String description=archive ? "See Professor Jerry’s weekly RV accessory, monthly personalized plaque and quarterly RV miniature drawing results and prize choices."
    : rules ? "Read the entry limits, eligibility, Central time drawing schedule, prize details and seven-day claim process for Professor Jerry’s Learn & Win."
    : "Enter free each day for a chance to win weekly RV accessories, a monthly personalized campsite plaque and a custom miniature of your RV each quarter.";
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
<link rel="stylesheet" href="/assets/css/learn-win.css?v=20">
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
  <% if (Boolean.TRUE.equals(request.getAttribute("showPreviews"))) { %><p class="lw-test"><strong>Staging preview</strong> &middot; Test entries only. No prizes are awarded here.</p><% } %>
  <% if (rules) { %>
    <%@ include file="learn-win-rules.jspf" %>
  <% } else { %>
    <% if (!archive) { %>
    <section class="lw-hero">
      <div class="container">
        <div>
          <p class="eyebrow">Professor Jerry’s RV accessory giveaway</p>
          <div class="lw-title"><img class="lw-badge" src="/assets/images/learn-win-navy.png" width="96" height="96" alt=""><h1>Learn <span>&amp;</span> Win</h1></div>
          <p>Pick up an RV tip and enter free. You could win an RV accessory this week, a personalized campsite plaque this month and a custom miniature of your rig this quarter.</p>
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
      <section id="prizes">
      <% if (java.time.LocalDate.now(java.time.ZoneId.of("America/Chicago")).isBefore(java.time.LocalDate.of(2027,1,11))) { %>
      <p class="lw-note"><strong>Opening drawing</strong> With New Year&#8217;s Day falling on a Friday, we&#8217;re combining the holiday weekend and the first full week. Early entries on December 31 and entries from January 1&ndash;10 count toward the first drawing on Monday, January 11, 2027.</p>
      <% } %>
        <p class="eyebrow">Monday drawings</p>
        <h2>Which accessory would you choose?</h2>
        <p>Each weekly winner picks one of these 3D-printed accessories. Tell us about the available space in your rig when you claim your prize.</p>
        <div class="lw-prizes">
          <article id="medicine-shelf">
          <div class="plaque-gallery" data-labels="Assembled,Connectors,In use,Size" role="group" aria-label="Medicine cabinet organizer photos">
            <div class="plaque-slides" tabindex="0" role="group" aria-label="Organizer views">
              <img id="shelf-photo" src="/assets/images/medicine-shelf.png?v=2" width="900" height="600" alt="Assembled medicine cabinet organizer with round and rectangular openings and a smaller grid shelf">
              <img src="/assets/images/medicine-connectors.png?v=2" width="900" height="600" alt="Two arrows point from the connectors on the right shelf to the matching slots in the left shelf">
              <img src="/assets/images/medicine-in-use.png" width="900" height="600" alt="Bottles and tubes standing upright in the organizer openings">
              <img src="/assets/images/medicine-size.svg?v=2" width="900" height="600" alt="Sample organizer with 7″ and 3.5″ sections, 10.5″ wide overall, 4″ deep and 2.5″ tall. Width and depth are customizable.">
            </div>
            <div class="plaque-thumbs" hidden></div>
            <button type="button" class="show-assembly" hidden>Show how they connect</button>
          </div>
          <h3>Medicine Cabinet Shelf Organizer</h3>
          <p>Keep bottles and tubes upright in your RV medicine cabinet. Choose a PLA or PETG color and request a size up to 14″ wide and 6″ deep. Height is 2.5″.</p>
          <p>Widths from 10″ through 14″ come in two sections. Align both connectors and push the shelves together until the edges meet.</p>
          <p>The sample is 4″ deep and 10.5″ wide (7″ left and 3.5″ right). Toiletries shown for scale only.</p>
          <% String product="shelf"; %>
          <%@ include file="filament-picker.jspf" %>
          </article>
          <article id="kitchen-shelf">
          <div class="plaque-gallery" data-labels="Photo,In use,Size" role="group" aria-label="Kitchen cabinet organizer photos">
            <div class="plaque-slides" tabindex="0" role="group" aria-label="Kitchen shelf views">
              <img id="kitchen-photo" src="/assets/images/kitchen-shelf.png" width="900" height="600" alt="Kitchen shelf with two round cup openings and three long plate slots">
              <img src="/assets/images/kitchen-in-use.png" width="900" height="600" alt="Cups on the left and three groups of plates stored upright on the right">
              <img loading="lazy" src="/assets/images/kitchen-size.svg" width="900" height="600" alt="Kitchen shelf dimensions, 10 inches wide, 10 inches deep and 1.75 inches high">
            </div>
            <div class="plaque-thumbs" hidden></div>
          </div>
          <h3>Kitchen Cabinet Shelf Organizer</h3>
          <p>Store plates upright in three slots and keep cups together in two round openings. Plates and cups are shown for scale only.</p>
          <p>One fixed size, 10″ wide by 10″ deep and 1.75″ high. Choose an available PLA or PETG color.</p>
          <% product="kitchen"; %>
          <%@ include file="filament-picker.jspf" %>
          </article>
          <article id="hanger">
          <div class="plaque-gallery" data-labels="Photo,Size" role="group" aria-label="Closet-Saver Hanger photos">
            <div class="plaque-slides" tabindex="0" role="group" aria-label="Hanger views">
              <img id="hanger-photo" src="/assets/images/closet-saver.png" width="900" height="675" alt="Closet-Saver Hanger with two rows of garment hooks">
              <img loading="lazy" src="/assets/images/closet-saver-size.png" alt="Hanger dimensions, 11 inches tall, 7 inches long and 2.5 inches wide">
            </div>
            <div class="plaque-thumbs" hidden></div>
          </div>
          <h3>Closet-Saver Hanger</h3>
          <p>Hang several garments on one hanger with 14 heavy-duty hooks. Designed for smaller RV closets, it measures 7&Prime; front to back, 2&frac12;&Prime; wide and 11&Prime; tall. Printed in PETG for strength.</p>
          <% product="hanger"; %>
          <%@ include file="filament-picker.jspf" %>
          </article>
          <article id="trash-bin">
          <div class="plaque-gallery" data-labels="Photo,Size" role="group" aria-label="Trash bin photos">
            <div class="plaque-slides" tabindex="0" role="group" aria-label="Trash bin views">
              <img id="bin-photo" src="/assets/images/bathroom-bin.png" alt="Bathroom trash bin with a curved hook for a cabinet door handle">
              <img loading="lazy" src="/assets/images/bathroom-bin-size.png" alt="Trash bin dimensions, 4.5 inches wide, 2 inches deep, 3 inches tall and 7 inches tall with the hook">
            </div>
            <div class="plaque-thumbs" hidden></div>
          </div>
          <h3>Door Handle Bathroom Trash Bin</h3>
          <p>Hang this compact bin from a bathroom cabinet door handle to keep the floor clear. The bin is 4&frac12;&Prime; wide, 2&Prime; deep and 3&Prime; tall (7&Prime; with the hook). Printed in PLA or PETG.</p>
          <% product="bin"; %>
          <%@ include file="filament-picker.jspf" %>
          </article>
          <article id="doorstop">
          <div class="plaque-gallery" data-labels="Photo,Size" role="group" aria-label="Doorstop photos">
            <div class="plaque-slides" tabindex="0" aria-label="Doorstop views" role="group">
              <img id="doorstop-photo" src="/assets/images/rv-doorstop.png?v=2" alt="Flexible wedge with a ridged top and an open center">
              <img loading="lazy" src="/assets/images/rv-doorstop-size.png" alt="Doorstop dimensions, 7 inches long, 2 and a half inches tall and 2 inches wide">
            </div>
            <div class="plaque-thumbs" hidden></div>
          </div>
          <h3>Flexible RV Doorstop</h3>
          <p>This flexible TPU wedge measures 7&Prime; long, 2&frac12;&Prime; tall and 2&Prime; wide. It fits the wide gap beneath many RV bathroom doors. It can also hold open other RV doors with similar clearance.</p>
          <% product="doorstop"; %>
          <%@ include file="filament-picker.jspf" %>
          </article>
          <script src="/assets/js/prize-preview.js?v=5" defer></script>
        </div>
      </section>
      <hr class="lw-prize-divider">
      <section class="lw-plaque" id="monthly-prize">
        <div class="plaque-gallery" data-labels="Front,Angle,Back,Size" role="group" aria-label="Campsite plaque photos">
          <div class="plaque-slides" tabindex="0" aria-label="Plaque views" role="group">
            <img src="/assets/images/campsite-plaque.png" width="900" height="600" alt="Making Memories One Campsite at a Time plaque personalized for Jerry and Penney">
            <img loading="lazy" src="/assets/images/campsite-plaque-angle.png" alt="Angled view showing the raised lettering and camper design">
            <img loading="lazy" src="/assets/images/campsite-plaque-back.png" alt="Back of the plaque showing the recessed keyhole for hanging">
            <img loading="lazy" src="/assets/images/campsite-plaque-size.png?v=2" alt="Plaque dimensions, 8 inches wide by 5 inches high at the top of the arch">
          </div>
          <div class="plaque-thumbs" hidden></div>
          <script defer src="/assets/js/plaque-gallery.js?v=4"></script>
        </div>
        <div>
          <p class="eyebrow">Monthly drawings</p>
          <h2>A campsite plaque with your names</h2>
          <p>On the first of each month, I’ll draw one winner from the previous month’s entries. I’ll 3D print a plaque with your names beneath this line:</p>
          <blockquote>Making Memories One Campsite at a Time</blockquote>
          <p>Want a small wording change? Include it when you claim your plaque. I’ll consider it, but I can’t guarantee it.
            If I decline the request, you’ll still get the plaque with the standard wording and your names.</p>
          <a class="text-link" href="/giveaway-rules.html#plaques">Read the personalization guidelines</a>
        </div>
      </section>
      <hr class="lw-prize-divider">
      <section class="lw-grand lw-plaque">
        <img src="/assets/images/learn-win-photo-soon.svg" width="640" height="400" alt="Custom RV miniature photo coming soon">
        <div>
        <p class="eyebrow">Quarterly grand prize</p>
        <h2>Your rig in miniature</h2>
        <p>Imagine parking a little version of your RV on your desk. I’ll use the winner’s year, make, model and photos to design and 3D print a custom exterior miniature.</p>
        <p>Every eligible daily entry counts toward this drawing, even if you win a weekly accessory or a monthly plaque.</p>
        </div>
      </section>
    <% } else { %>
    <div class="container lw-body">
      <p class="eyebrow">Professor Jerry RV</p>
      <div class="lw-title"><img class="lw-badge" src="/assets/images/learn-win-navy.png" width="96" height="96" alt=""><h1>Learn &amp; Win winners</h1></div>

      <% if (java.time.LocalDate.now(java.time.ZoneId.of("America/Chicago")).isBefore(java.time.LocalDate.of(2027,1,11))) { %>
      <p class="lw-note"><strong>Opening drawing</strong> With New Year&#8217;s Day falling on a Friday, we&#8217;re combining the holiday weekend and the first full week. Early entries on December 31 and entries from January 1&ndash;10 count toward the first drawing on Monday, January 11, 2027.</p>
      <% } %>
      <p>Weekly drawings are on Mondays. We draw for a personalized plaque on the first of each month and a custom RV miniature on January 1, April 1, July 1 and October 1.</p>
    <% } %>
      <section>
        <h2><%= archive ? "Drawing results" : "Recent winners" %></h2>
        <% if (!(request.getAttribute("results") instanceof List<?> results)) { %>
          <p>We couldn’t load the results. Please try again later.</p>
        <% } else if (results.isEmpty()) { %>
          <p>No winners have been selected yet. Check back after the first drawing.</p>
        <% } else { %>
          <div class="lw-scroll"><table>
          <thead><tr><th scope="col">Drawing</th><th scope="col">Winner</th><th scope="col">Prize</th><th scope="col">Status</th></tr></thead>
          <tbody>
          <% for (Object item:results) { Map<?,?> row=(Map<?,?>)item; %>
            <tr><th scope="row"><%= escape(row.get("day").toString()) %><small><%= "Grand".equals(row.get("kind")) ? "Grand prize" : escape(row.get("kind").toString()) %></small></th>
              <td><%= escape(row.get("display_name").toString()) %></td><td><%= escape(row.get("prize").toString()) %></td><td><%= escape(row.get("prize_status").toString()) %></td></tr>
          <% } %>
          </tbody></table></div>
        <% } %>
        <% if (!archive) { %><a class="text-link" href="/giveaway-winners.html">See all drawing results &rarr;</a>
        <% } else { %>
          <p>We show a masked email such as J****@******.com unless the winner chooses a first name and last initial when claiming. If we cannot safely mask an address, we show a winner number.</p>
          <h2>Did you get a winner email?</h2>
          <p>You have seven days from notification to <a href="/giveaway/claim.html">claim your prize</a> with the selected email address.</p>
          <a class="button button-dark" href="/giveaway.html">Explore Learn &amp; Win</a>
        <% } %>
      </section>
      <aside class="lw-note">
        <strong>Professor Jerry RV will NEVER ask for a credit card or payment to claim a prize.</strong>
        We notify winners by email only. Never share your six-digit code.
        <a class="text-link" href="/giveaway-rules.html#prize-safety">How to check a prize notice safely</a>
      </aside>
      <% if (!archive) { %>
      <section><h2>Frequently asked questions</h2>
        <details><summary>When do my entries reset?</summary><p>Weekly entries first reset January 11, 2027, then every Monday, plaque entries on the first day of each month and grand prize entries on January 1, April 1, July 1 and October 1. Each reset happens at midnight Central. One daily entry covers all three drawings.</p></details>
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
