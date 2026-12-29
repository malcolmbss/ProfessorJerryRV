package rv;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import static rv.Glossary.escape;

final class DrawingPortal {
    static final String ADMIN="/admin/giveaway.html", CLAIM="/giveaway/claim.html";
    private final IdManager accounts;
    private final Giveaway giveaway;
    DrawingPortal(IdManager accounts,Giveaway giveaway) { this.accounts=accounts; this.giveaway=giveaway; }

    static void clearLogin(HttpSession s) {
        for(String name:List.of("admin","claim","adminLogin","claimLogin","portalCsrf","portalNotice"))
            s.removeAttribute(name);
    }
    private record Login(long id,Instant until) implements Serializable {}

    static Long activeAdminId(HttpSession session) {
        if (session != null && session.getAttribute("adminLogin") instanceof Login login
                && login.until().isAfter(Instant.now())) return login.id();
        return null;
    }
    private static String field(HttpServletRequest r,String name) {
        return Objects.toString(r.getParameter(name),"").strip();
    }
    private static String hidden(String name,Object value) {
        return "<input type=hidden name='"+name+"' value=\""+escape(String.valueOf(value))+"\">";
    }
    private static String button(String action,String label) {
        return "<button name=action value='"+action+"'>"+label+"</button>";
    }
    private static String text(Map<String,String> row,String key) {
        return escape(Objects.toString(row.get(key),""));
    }
    private static String input(String name,String label,String attrs) {
        return "<label>"+label+"<input name='"+name+"' "+attrs+"></label>";
    }

    void handle(HttpServletRequest req,HttpServletResponse res,DailyTopics topics) throws IOException {
        res.setHeader("Cache-Control","private, no-store");
        res.setHeader("X-Robots-Tag","noindex, nofollow");
        res.setHeader("Referrer-Policy","no-referrer");
        res.setHeader("Content-Security-Policy","default-src 'none'; style-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'");
        boolean post="POST".equals(req.getMethod());
        if(!post && !"GET".equals(req.getMethod())) {res.sendError(405);return;}
        req.setCharacterEncoding("UTF-8");
        var s=req.getSession();
        synchronized(s) {
            String csrf=(String)s.getAttribute("portalCsrf");
            if(csrf==null) { csrf=UUID.randomUUID().toString(); s.setAttribute("portalCsrf",csrf); }
            if(post && !csrf.equals(req.getParameter("csrf"))) {res.sendError(403);return;}
            boolean admin=ADMIN.equals(req.getRequestURI());
            String purpose=admin?"admin":"claim";
            Login login=(Login)s.getAttribute(purpose+"Login");
            String form="<form method=post>"+hidden("csrf",csrf);
            StringBuilder body=new StringBuilder();
            try {
                if(login!=null && (!login.until().isAfter(Instant.now()) || (admin && !accounts.isAdmin(login.id())))) {
                    s.removeAttribute(purpose+"Login"); login=null;
                }
                if(post) {
                    String notice;
                    if("logout".equals(field(req,"action"))) {
                        clearLogin(s); req.changeSessionId(); notice="Signed out.";
                    } else if(login==null) notice=login(req,s,purpose);
                    else notice=perform(req,login.id(),admin);
                    s.setAttribute("portalNotice",notice);
                } else if(login==null) {
                    body.append("<section><h2>Verify your email</h2>").append(form);
                    var challenge=(Giveaway.Challenge)s.getAttribute(purpose);
                    if(challenge!=null && challenge.active(Instant.now())) {
                        body.append(input("code","Six-digit code","required inputmode=numeric pattern='[0-9]{6}' autocomplete=one-time-code"))
                            .append(button("verify","Sign in")).append("<button formnovalidate name=action value=logout>Start over</button>");
                    } else body.append(input("email","Email address","required type=email maxlength=254 autocomplete=email"))
                        .append(button("send","Send code"));
                    body.append("</form><p>Access lasts 15 minutes. Signing in here does not enter the giveaway.</p></section>");
                } else try(var db=accounts.connection()) {
                    var store=new DrawingStore(db);
                    body.append(form).append(button("logout","Sign out")).append("</form>");
                    if(admin) dashboard(body,store,form,topics,field(req,"reveal"));
                    else claims(body,store,form,login.id());
                }
            } catch(IllegalArgumentException e) {
                if(!post) {res.sendError(400);return;}
                s.setAttribute("portalNotice",e.getClass()==IllegalArgumentException.class ? e.getMessage() : "Check the selected drawing.");
            } catch(SQLException | MessagingException e) {
                req.getServletContext().log("Drawing portal: "+(e instanceof SQLException sql?sql.getSQLState():"mail unavailable"));
                if(!post) {res.sendError(503);return;}
                s.setAttribute("portalNotice","Unable to complete the request. Refresh and check the current status.");
            }
            if(post) {
                res.setStatus(303); res.setHeader("Location",admin?ADMIN:CLAIM); return;
            }
            String title=admin?"Giveaway administration":"Claim your prize";
            res.setContentType("text/html;charset=UTF-8");
            var out=res.getWriter();
            out.print("<!doctype html><html lang=en><head><meta charset=utf-8><meta name=robots content=noindex>"
                +"<meta name=viewport content='width=device-width,initial-scale=1'><title>"+title+" | Professor Jerry RV</title>"
                +"<link rel=stylesheet href=/assets/css/drawing-portal.css></head><body><main><header>Professor Jerry RV &middot; Staging</header><h1>"+title+"</h1>"
                +"<p>Test drawings only. Use sample shipping details. All times Central.</p>");
            if(s.getAttribute("portalNotice") instanceof String notice) out.print("<p role=status>"+escape(notice)+"</p>");
            s.removeAttribute("portalNotice");
            out.print(body+"</main></body></html>");
        }
    }

    private String login(HttpServletRequest r,HttpSession s,String purpose) throws SQLException,MessagingException {
        boolean admin=purpose.equals("admin");
        if("send".equals(field(r,"action"))) {
            String email=field(r,"email");
            String query=admin?"SELECT 1 FROM giveaway.administrators JOIN id_manager.account USING(account_id) "
                :"SELECT 1 FROM giveaway.winner JOIN id_manager.account USING(account_id) ";
            try(var db=accounts.connection()) {
                if(new DrawingStore(db).rows(query+" WHERE disabled_at IS NULL AND lower(email)=lower(?)",email).isEmpty())
                    return "Use an authorized email address.";
            }
            return giveaway.send(s,email,purpose);
        }
        var pending=(Giveaway.Challenge)s.getAttribute(purpose);
        if(!"verify".equals(field(r,"action")) || pending==null || !pending.accept(field(r,"code"),Instant.now()))
            return "Invalid or expired code. Try again or request a new code.";
        s.removeAttribute(purpose);
        var account=accounts.verifiedAccount(pending.email);
        if(admin && !accounts.isAdmin(account.id())) return "Access denied.";
        r.changeSessionId();
        s.removeAttribute("portalCsrf");
        s.setAttribute(purpose+"Login",new Login(account.id(),Instant.now().plusSeconds(900)));
        return "Email verified.";
    }

    private String perform(HttpServletRequest r,long actor,boolean admin) throws SQLException {
        String action=field(r,"action");
        long id=Long.parseLong(field(r,"id"));
        try(var db=accounts.connection()) {
            db.setAutoCommit(false);
            var store=new DrawingStore(db);
            try {
                if(!admin && action.equals("claim")) {
                    store.claim(actor,id,field(r,"name"),field(r,"address"),field(r,"prize"),field(r,"details"),
                        field(r,"photo"),"yes".equals(field(r,"publicity")));
                } else if(admin && action.equals("draw") && "yes".equals(field(r,"confirm"))) {
                    store.draw(actor,field(r,"kind"),LocalDate.parse(field(r,"date")),id,field(r,"reason"));
                } else if(admin && action.equals("notify")) store.notifyWinner(actor,id,"yes".equals(field(r,"sendMail")));
                else if(admin && action.equals("ship")) store.ship(actor,id);
                else throw new IllegalArgumentException("Choose an available action.");
                db.commit();
                return switch(action) {
                    case "draw" -> "Winner recorded. See drawing history below.";
                    case "notify" -> "Seven-day test claim period started. " + ("yes".equals(field(r,"sendMail"))?"Test emails queued.":"Preview only.");
                    case "ship" -> "Marked shipped.";
                    default -> "Your test claim was recorded.";
                };
            } catch(SQLException | RuntimeException e) {
                db.rollback(); throw e;
            }
        }
    }

    private static String drawForm(String form,Map<String,String> row,boolean alternate) {
        return "<details><summary>"+(alternate?"Select alternate":"Select winner")+"</summary>"+form
            +hidden("kind",row.get("kind"))+hidden("date",row.get("draw_date"))+hidden("id",alternate?row.get("id"):0)
            +(alternate?input("reason","Reason for replacement","required maxlength=400"):"")
            +"<label><input type=checkbox name=confirm value=yes required> Confirm permanent random selection</label>"
            +button("draw",alternate?"Draw alternate":"Draw winner")+"</form></details>";
    }

    private void dashboard(StringBuilder b,DrawingStore store,String form,DailyTopics topics,String reveal) throws SQLException {
        var history=store.history();
        if(!reveal.isEmpty()) {
            for(var w:history) if(reveal.equals(w.get("id"))) {
                b.append("<section class=reveal><h2>We have a winner!</h2><strong>")
                    .append(escape(w.get("email").substring(0,1))).append("***</strong><p>")
                    .append(text(w,"kind")).append(" drawing &middot; ").append(text(w,"draw_date"))
                    .append("</p><p>Winning entry &middot; ").append(text(w,"entry_day")).append(" &middot; ")
                    .append(escape(topics.title(w.get("topic_token")))).append("</p><p>")
                    .append(text(w,"winner_entries")).append(" entries in this drawing</p></section>");
            }
            b.append("<a href='").append(ADMIN).append("'>Back to dashboard</a>"); return;
        }
        b.append("<p>One chance per eligible entry. Weekly winners may win once per quarter. Grand prize winners may win once per year. "
            +"The last entry day determines the period. Administrators are excluded.</p><h2>Drawings</h2><div class=grid>");
        for(var p:store.periods()) {
            boolean closed="t".equals(p.get("closed"));
            boolean empty="0".equals(p.get("tickets"));
            b.append("<section><small>").append(closed?(empty?"No eligible entries":"Ready to draw"):"Collecting entries")
                .append("</small><h3>").append(text(p,"kind")).append(" &middot; ").append(text(p,"draw_date"))
                .append("</h3><p>").append("Weekly".equals(p.get("kind"))?"Accessory of choice":"Custom RV miniature")
                .append("</p><p>").append(text(p,"first_day")).append(" through ").append(LocalDate.parse(p.get("draw_date")).minusDays(1))
                .append("</p><strong>").append(text(p,"people")).append(" participants &middot; ").append(text(p,"tickets"))
                .append(" eligible entries</strong>");
            if(closed && !empty) b.append(drawForm(form,p,false));
            b.append("</section>");
        }
        b.append("</div><h2>Drawing history</h2>");
        if(history.isEmpty()) b.append("<p>No winners selected yet.</p>");
        for(var w:history) {
            long id=Long.parseLong(w.get("id"));
            String status=w.get("status");
            b.append("<section><small>").append(status).append("</small><h3>").append(text(w,"kind")).append(" &middot; ")
                .append(text(w,"draw_date")).append("</h3><strong>").append(text(w,"email")).append("</strong> &middot; ")
                .append("<a href='?reveal=").append(id).append("'>Masked reveal</a><p>")
                .append(text(w,"participant_count")).append(" participants &middot; ").append(text(w,"ticket_count"))
                .append(" entries &middot; Winning entry ").append(text(w,"entry_day")).append(" &middot; ")
                .append(escape(topics.title(w.get("topic_token")))).append("</p>");
            if(w.get("deadline")!=null) b.append("<p>Claim deadline &middot; ").append(text(w,"deadline")).append("</p>");
            if(status.equals("Selected")) b.append(form).append(hidden("id",id))
                .append("<label><input type=checkbox name=sendMail value=yes> Send actual test email to the winner and reminders on days 3 and 6 if unclaimed. Leave unchecked for preview only.</label>")
                .append(button("notify","Start seven-day claim period")).append("</form>");
            if(status.equals("Expired")) b.append(drawForm(form,w,true));
            if(w.get("name")!=null) {
                b.append("<details><summary>Fulfillment &middot; ").append(text(w,"prize")).append("</summary><p>")
                    .append(text(w,"name")).append("</p><pre>").append(text(w,"address")).append("</pre><p>")
                    .append(text(w,"details")).append(" ").append(text(w,"photo_link")).append("</p><p>Public announcement permission &middot; ")
                    .append("t".equals(w.get("publicity"))?"Yes":"No").append("</p>");
                if(status.equals("Claimed")) b.append(form).append(hidden("id",id)).append(button("ship","Mark shipped")).append("</form>");
                b.append("</details>");
            }
            if(w.get("deadline")!=null) {
                b.append("<details><summary>Notification history and previews</summary>");
                for(var n:store.rows("""
                    SELECT day_offset,to_char(due_at AT TIME ZONE 'America/Chicago','Mon DD YYYY HH24:MI') due,
                    CASE WHEN sent_at IS NOT NULL THEN 'Sent' WHEN NOT send_enabled THEN 'Preview only'
                         WHEN c.claimed_at IS NOT NULL OR now()>=w.notified_at+interval '168 hours' THEN 'Closed'
                         WHEN attempts>=5 THEN 'Delivery failed' WHEN attempts>0 THEN 'Retry pending'
                         ELSE 'Queued' END state
                    FROM giveaway.notification LEFT JOIN giveaway.claim c USING(winner_id) JOIN giveaway.winner w ON w.id=winner_id
                    WHERE winner_id=? ORDER BY day_offset
                    """,id)) {
                    b.append("<p>").append(text(n,"due")).append(" &middot; ").append(text(n,"state")).append(" &middot; ")
                        .append(switch(n.get("day_offset")) {
                            case "0" -> "Your entry was selected!";
                            case "3" -> "Remember to claim your prize.";
                            default -> "Final reminder to claim your prize.";
                        }).append(" Verify your winning email by ").append(text(w,"deadline"))
                        .append(" Central at <a href='").append(CLAIM).append("'>Claim your prize</a>.</p>");
                }
                b.append("</details>");
            }
            b.append("<details><summary>Activity log</summary>");
            for(var log:store.rows("""
                SELECT event,actor,to_char(recorded_at AT TIME ZONE 'America/Chicago','YYYY-MM-DD HH24:MI') stamp
                FROM giveaway.audit_log WHERE winner_id=? ORDER BY recorded_at
                """,id))
                b.append("<p>").append(text(log,"stamp")).append(" &middot; Account ").append(text(log,"actor"))
                    .append(" &middot; ").append(text(log,"event")).append("</p>");
            b.append("</details></section>");
        }
        stats(b,store,topics);
    }

    private void stats(StringBuilder b,DrawingStore store,DailyTopics topics) throws SQLException {
        b.append("<h2>Participation this week</h2><section>");
        var stats=store.rows("""
            WITH counts AS (
                SELECT account_id,count(*) days,min(entry_day) first_day
                FROM giveaway.entry WHERE entry_day>=date_trunc('week',now() AT TIME ZONE 'America/Chicago')::date
                AND account_id NOT IN (SELECT account_id FROM giveaway.administrators) GROUP BY account_id
            )
            SELECT count(*) FILTER(WHERE days>1) returning_count,count(*) FILTER(WHERE days=7) perfect,
                   count(*) FILTER(WHERE NOT EXISTS(SELECT FROM giveaway.entry e WHERE e.account_id=c.account_id
                        AND e.entry_day<c.first_day)) newcomers FROM counts c
            """).getFirst();
        b.append("<p>First-time participants &middot; ").append(text(stats,"newcomers"))
            .append(" &nbsp; Multiple days &middot; ").append(text(stats,"returning_count"))
            .append(" &nbsp; All seven days &middot; ").append(text(stats,"perfect")).append("</p><ol>");
        for(var t:store.rows("""
            SELECT topic_token,count(*) total FROM giveaway.entry
            WHERE entry_day>=date_trunc('week',now() AT TIME ZONE 'America/Chicago')::date
            AND account_id NOT IN (SELECT account_id FROM giveaway.administrators)
            GROUP BY topic_token ORDER BY total DESC,topic_token
            """))
            b.append("<li>").append(escape(topics.title(t.get("topic_token")))).append(" &middot; ").append(text(t,"total")).append("</li>");
        b.append("</ol></section>");
    }

    private void claims(StringBuilder b,DrawingStore store,String form,long actor) throws SQLException {
        var available=store.rows("""
            SELECT id,kind,draw_date FROM giveaway.winner w WHERE account_id=? AND replaced_reason IS NULL
            AND notified_at+interval '168 hours'>now() AND NOT EXISTS (SELECT FROM giveaway.claim WHERE winner_id=w.id)
            """,actor);
        if(available.isEmpty()) b.append("<p>No unclaimed prizes are available for this email.</p>");
        for(var w:available) {
            boolean grand="Grand".equals(w.get("kind"));
            b.append("<section><h2>").append(text(w,"kind")).append(" &middot; ").append(text(w,"draw_date"))
                .append("</h2>").append(form).append(hidden("id",w.get("id")))
                .append(input("name","Full name","required maxlength=120"))
                .append("<label>Shipping address<textarea name=address maxlength=500 required></textarea></label><label>Prize<select name=prize>");
            for(var p:store.rows("SELECT name FROM giveaway.prize WHERE kind=? ORDER BY name",w.get("kind")))
                b.append("<option>").append(text(p,"name")).append("</option>");
            b.append("</select></label>").append(input("details",grand?"RV year, make and model":"Dimensions or compatibility notes",
                "maxlength=1000"+(grand?" required":"")));
            if(grand) b.append(input("photo","Optional HTTPS link to RV photos","type=url maxlength=1000"));
            b.append("<label><input type=checkbox name=publicity value=yes> You may announce my first name and last initial.</label>")
                .append(button("claim","Submit test claim")).append("</form></section>");
        }
    }
}
