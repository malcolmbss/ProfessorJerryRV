package rv;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import static rv.Glossary.escape;

final class DrawingPortal {
    static final String INVENTORY="/admin/filament.html";
    static final String ADMIN="/admin/giveaway.html", CLAIM="/giveaway/claim.html";
    private final IdManager accounts;
    private final Giveaway giveaway;
    DrawingPortal(IdManager accounts,Giveaway giveaway) { this.accounts=accounts; this.giveaway=giveaway; }

    static void clearLogin(HttpSession s) {
        for(String name:List.of("admin","claim","adminLogin","claimLogin","portalCsrf","portalNotice"))
            s.removeAttribute(name);
    }
    private record Login(long id,Instant until) implements Serializable {}

    private static String claimDetails(HttpServletRequest r) {
        String notes=field(r,"details");
        if (!DrawingStore.SHELF.equals(field(r,"prize"))) return notes;
        String width=field(r,"shelfWidth"), depth=field(r,"shelfDepth");
        if (!validSize(width,14) || !validSize(depth,6))
            throw new IllegalArgumentException("Enter positive dimensions up to 14 inches wide and 6 inches deep.");
        return width+" in wide x "+depth+" in deep. "+notes;
    }

    private static boolean validSize(String value,int max) {
        try {
            if (!value.matches("[0-9]*[.]?[0-9]+")) return false;
            var size=new java.math.BigDecimal(value);
            return size.signum()>0 && size.compareTo(java.math.BigDecimal.valueOf(max))<=0;
        } catch (NumberFormatException e) {
            return false;
        }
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

    void handle(HttpServletRequest req,HttpServletResponse res,DailyTopics topics) throws IOException, jakarta.servlet.ServletException {
        res.setHeader("Cache-Control","private, no-store");
        res.setHeader("X-Robots-Tag","noindex, nofollow");
        res.setHeader("Referrer-Policy","no-referrer");
        boolean inventory=INVENTORY.equals(req.getRequestURI());
        boolean admin=inventory || ADMIN.equals(req.getRequestURI());
        boolean autosave=inventory && "POST".equals(req.getMethod()) && "1".equals(req.getHeader("X-Filament-Autosave"));
        res.setHeader("Content-Security-Policy","default-src 'none'; style-src 'self'; img-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none';"+(admin?" script-src 'self'; connect-src 'self'":""));
        boolean post="POST".equals(req.getMethod());
        if(!post && !"GET".equals(req.getMethod())) {res.sendError(405);return;}
        req.setCharacterEncoding("UTF-8");
        var s=req.getSession();
        synchronized(s) {
            String csrf=(String)s.getAttribute("portalCsrf");
            if(csrf==null) { csrf=UUID.randomUUID().toString(); s.setAttribute("portalCsrf",csrf); }
            if(post && !csrf.equals(req.getParameter("csrf"))) {res.sendError(403);return;}
            String purpose=admin?"admin":"claim";
            Login claim=admin?null:(Login)s.getAttribute("claimLogin");
            String form="<form method=post>"+hidden("csrf",csrf);
            StringBuilder body=new StringBuilder();
            try {
                if(claim!=null && !claim.until().isAfter(Instant.now())) {
                    s.removeAttribute("claimLogin");
                    claim=null;
                }
                Long actor=admin?giveaway.adminId(req,res)
                                :(claim==null?null:Long.valueOf(claim.id()));
                if(inventory && !post && "1".equals(req.getHeader("X-Filament-Refresh"))) {
                    if(actor==null) { res.setStatus(401); return; }
                    res.setContentType("text/plain;charset=UTF-8");
                    res.getWriter().print(csrf);
                    return;
                }
                if(post) {
                    if(autosave) {
                        if(actor==null) { res.setStatus(401); return; }
                        if("renameColor".equals(field(req,"action"))) {
                            try(var db=accounts.connection()) {
                                db.setAutoCommit(false);
                                try {
                                    boolean saved=new DrawingStore(db).renameColor(field(req,"name"),field(req,"nextName"),Long.parseLong(field(req,"id")));
                                    db.commit();
                                    res.setStatus(saved?204:422);
                                } catch(SQLException | RuntimeException e) {
                                    db.rollback(); throw e;
                                }
                            }
                            return;
                        }
                        if(!"stock".equals(field(req,"action")) || Long.parseLong(field(req,"id"))<0) {
                            res.setStatus(400); return;
                        }
                        perform(req,actor,true);
                        res.setStatus(204);
                        return;
                    }
                    String notice;
                    if("logout".equals(field(req,"action"))) {
                        if(admin) giveaway.signOut(req,res);
                        else { clearLogin(s); req.changeSessionId(); }
                        notice="Signed out.";
                    } else if("restart".equals(field(req,"action"))) {
                        s.removeAttribute(purpose);
                        notice="Enter your email to request a new code.";
                    } else if(actor==null) notice=login(req,res,s,purpose);
                    else notice=perform(req,actor,admin);
                    s.setAttribute("portalNotice",notice);
                } else if(actor==null) {
                    body.append("<section><h2>Verify your email</h2>").append(form);
                    var challenge=(Giveaway.Challenge)s.getAttribute(purpose);
                    if(challenge!=null && challenge.active(Instant.now())) {
                        body.append(input("code","Six-digit code","required inputmode=numeric pattern='[0-9]{6}' autocomplete=one-time-code"))
                            .append(admin?"<label><input type=checkbox name=remember value=yes checked> Remember me on this device for 90 days after each visit</label>":"")
                            .append(button("verify","Sign in")).append("<button formnovalidate name=action value=restart>Start over</button>");
                    } else body.append(input("email","Email address","required type=email maxlength=254 autocomplete=email"))
                        .append(button("send","Send code"));
                    body.append("</form><p>").append(admin
                        ?"Remember Me keeps you signed in to drawings, filament inventory and daily entries for 90 days after each visit. Use it only on a trusted device."
                        :"Prize claim access lasts 15 minutes.").append(" Signing in here does not enter the giveaway.</p></section>");
                } else try(var db=accounts.connection()) {
                    var store=new DrawingStore(db);
                    body.append("<div class=admin-tools>");
                    if(admin && !inventory) body.append("<a class=manage-filaments href='"+INVENTORY+"'>Manage Filaments</a>");
                    body.append(form).append(button("logout","Sign out")).append("</form></div>");
                    if(inventory) inventory(body,store,form);
                    else if(admin) {
                        dashboard(body,store,form,topics,field(req,"reveal"));
                    }
                    else claims(body,store,form,actor);
                }
            } catch(IllegalArgumentException e) {
                if(autosave) {res.setStatus(409);return;}
                if(!post) {res.sendError(400);return;}
                s.setAttribute("portalNotice",e.getClass()==IllegalArgumentException.class ? e.getMessage() : "Check the selected drawing.");
            } catch(SQLException | MessagingException e) {
                req.getServletContext().log("Drawing portal: "+(e instanceof SQLException sql?sql.getSQLState():"mail unavailable"));
                if(autosave) {res.setStatus(503);return;}
                if(!post) {res.sendError(503);return;}
                s.setAttribute("portalNotice","Unable to complete the request. Refresh and check the current status.");
            }
            if(post) {
                res.setStatus(303); res.setHeader("Location",inventory?INVENTORY:admin?ADMIN:CLAIM); return;
            }
            String title=inventory?"Filament inventory":admin?"Giveaway administration":"Claim your prize";
            res.setContentType("text/html;charset=UTF-8");
            var out=res.getWriter();
            out.print("<!doctype html><html lang=en><head><meta charset=utf-8><meta name=robots content=noindex>"
                +"<meta name=viewport content='width=device-width,initial-scale=1'><title>"+title+" | Professor Jerry RV</title>"
                +(admin?"<link rel=stylesheet href=/assets/css/styles.css?v=learn-win-2>":"")
                +"<link rel=stylesheet href=/assets/css/drawing-portal.css?v=16></head><body>");
            if(admin) req.getRequestDispatcher("/WEB-INF/shared/admin-header.jsp").include(req,res);
            out.print("<main id=main><header>"
                +"<a href='/giveaway.html'><img src='/assets/images/learn-win-navy.png' width=72 height=72 alt='Learn and Win'></a>"
                +"Professor Jerry RV"+(giveaway.production?"":" &middot; Staging")+"</header><h1>"+title+"</h1>"
                +(inventory || giveaway.production?"":"<p>Test drawings only. Use sample shipping details. All times Central.</p>"));
            if(!admin) out.print("<p><strong>We will NEVER ask for a credit card or payment to claim a prize.</strong> "
                +"Never share your verification code. <a href='/giveaway-rules.html#prize-safety'>Check a prize notice safely</a>.</p>");
            if(s.getAttribute("portalNotice") instanceof String notice) out.print("<p role=status>"+escape(notice)+"</p>");
            s.removeAttribute("portalNotice");
            out.print(body+"</main></body></html>");
        }
    }

    private String login(HttpServletRequest r,HttpServletResponse res,HttpSession s,String purpose) throws SQLException,MessagingException {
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
        if(admin) giveaway.signedIn(r,res,account);
        else {
            r.changeSessionId();
            s.removeAttribute("portalCsrf");
            s.setAttribute("claimLogin",new Login(account.id(),Instant.now().plusSeconds(900)));
        }
        return "Email verified.";
    }

    private String perform(HttpServletRequest r,long actor,boolean admin) throws SQLException {
        String action=field(r,"action");
        boolean inventory=admin && INVENTORY.equals(r.getRequestURI());
        if(inventory != (action.equals("stock") || action.equals("deleteColor"))) throw new IllegalArgumentException("Choose an available action.");
        long id=Long.parseLong(field(r,"id"));
        try(var db=accounts.connection()) {
            db.setAutoCommit(false);
            var store=new DrawingStore(db);
            try {
                if(inventory && action.equals("deleteColor")) {
                    if(!"yes".equals(field(r,"confirmed"))) throw new IllegalArgumentException("Confirm deletion first.");
                    store.deleteColor(field(r,"name"),id);
                } else if(inventory) {
                    store.saveColor(field(r,"name"),field(r,"hex"),id,
                        "yes".equals(field(r,"pla")),"yes".equals(field(r,"pla_out")),
                        "yes".equals(field(r,"petg")),"yes".equals(field(r,"petg_out")),
                        "yes".equals(field(r,"tpu")),"yes".equals(field(r,"tpu_out")));
                } else if(!admin && action.equals("claim")) {
                    store.claim(actor,id,field(r,"name"),field(r,"address"),field(r,"prize"),claimDetails(r),
                        field(r,"photo"),"yes".equals(field(r,"publicity")),field(r,"wording"),
                        field(r,switch(field(r,"prize")) {
                            case DrawingStore.SHELF,DrawingStore.KITCHEN -> "shelfColor";
                            case DrawingStore.BIN -> "binColor";
                            case DrawingStore.DOORSTOP -> "doorstopColor";
                            default -> "color";
                        }));
                } else if(admin && action.equals("draw") && "yes".equals(field(r,"confirm"))) {
                    store.draw(actor,field(r,"kind"),LocalDate.parse(field(r,"date")),id,field(r,"reason"));
                } else if(admin && action.equals("notify")) store.notifyWinner(actor,id,"yes".equals(field(r,"sendMail")));
                else if(admin && action.equals("ship")) store.ship(actor,id);
                else throw new IllegalArgumentException("Choose an available action.");
                db.commit();
                return switch(action) {
                    case "deleteColor" -> field(r,"name")+" removed from inventory.";
                    case "stock" -> field(r,"name")+" saved. Prize colors updated.";
                    case "draw" -> "Winner recorded. See drawing history below.";
                    case "notify" -> "Seven-day claim period started. " + ("yes".equals(field(r,"sendMail"))?"Emails queued.":"Preview only.");
                    case "ship" -> "Marked shipped.";
                    default -> "Your claim was recorded.";
                };
            } catch(SQLException | RuntimeException e) {
                db.rollback(); throw e;
            }
        }
    }

    private static void inventory(StringBuilder b,DrawingStore store,String form) throws SQLException {
        b.append("<p><a href='"+ADMIN+"'>&larr; Giveaway administration</a></p>")
            .append("<p>Hangers use PETG. Shelves and trash bins use PLA or PETG. Doorstops use TPU. Check each material you carry. ")
            .append("For a temporary shortage, leave the material checked and select Out of stock. ")
            .append("Clear Out of stock when you restock. Use Edit to rename a color. Swatch and stock changes save automatically.</p>")
            .append("<section class=stock><h2>Add a color</h2>");
        colorRow(b,form,Map.of("hex","#bad5ef","revision","-1"));
        b.append("</section><section class=stock id=current-colors><h2>Current colors</h2><script defer src=/assets/js/filament.js?v=5></script>");
        for(var row:store.inventory()) colorRow(b,form,row);
        b.append("</section>");
    }

    private static void colorRow(StringBuilder b,String form,Map<String,String> row) {
        boolean add=!row.containsKey("name");
        b.append(form).append(hidden("id",row.get("revision")))
            .append("<label><input type=color aria-label='Choose color' name=hex value='").append(text(row,"hex")).append("'></label>");
        if(add) b.append(input("name","Color name","required maxlength=50"));
        else b.append(hidden("name",row.get("name"))).append("<div><strong>").append(text(row,"name"))
            .append("</strong> <button type=button class=edit-name title='Edit color name' hidden><svg aria-hidden='true' width='20' height='20' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><path d='M3 21l1-5L17 3a2.83 2.83 0 0 1 4 4L8 20z M14 6l4 4'/></svg></button>")
            .append("<div class=name-editor hidden><input type=text aria-label='New color name' maxlength=50 required disabled>")
            .append("<button type=button>Save</button> <button type=button>Cancel</button></div></div>");
        for(String material:List.of("pla","petg","tpu")) {
            b.append("<div>");
            for(String key:List.of(material,material+"_out")) {
                b.append("<label><input type=checkbox value=yes name=").append(key)
                    .append("t".equals(row.get(key))?" checked":"").append("> ")
                    .append(key.equals(material)?material.toUpperCase(Locale.ROOT):"Out of stock").append("</label>");
            }
            b.append("</div>");
        }
        if(add) b.append(button("stock","Add color"));
        else b.append(hidden("action","stock")).append("<div class=row-actions><output aria-live=polite></output><button type=button class=remove-color title='Delete color' hidden><svg aria-hidden='true' width='20' height='20' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><path d='M3 6h18 M9 6V3h6v3 M5 6l1 15h12l1-15 M10 10v7 M14 10v7'/></svg></button></div><noscript><button>Update</button></noscript>");
        b.append("</form>");
    }

    private static String drawForm(String form,Map<String,String> row,boolean alternate) {
        return "<details><summary>"+(alternate?"Select alternate":"Select winner")+"</summary>"+form
            +hidden("kind",row.get("kind"))+hidden("date",row.get("draw_date"))+hidden("id",alternate?row.get("id"):0)
            +(alternate?input("reason","Reason for replacement","required maxlength=400"):"")
            +"<label><input type=checkbox name=confirm value=yes required> Confirm permanent random selection</label>"
            +button("draw",alternate?"Draw alternate":"Draw winner")+"</form></details>";
    }

    interface WinnerDetails {
        void render(Map<String,String> winner) throws SQLException;
    }

    static void colorPicker(StringBuilder b,String product,String field,String label,List<DrawingStore.Color> colors) {
        b.append("<fieldset class=").append(product).append("-color><legend>").append(label)
            .append("</legend><div class=swatches>");
        if(colors.isEmpty()) b.append("No colors currently available");
        for(int i=0;i<colors.size();i++) {
            var color=colors.get(i);
            String name=escape(color.name());
            b.append("<label title=\"").append(name).append("\"><input type=radio name=").append(field)
                .append(" value=\"").append(name).append("\" aria-label=\"").append(name).append("\"")
                .append(i==0?" checked>":">")
                .append("<svg aria-hidden=true viewBox='0 0 32 32'><circle cx='16' cy='16' r='16' fill='")
                .append(color.hex()).append("'/></svg><span>").append(name).append("</span></label>");
        }
        b.append("</div></fieldset>");
    }

    private static void cardTitle(StringBuilder b,String status,Map<String,String> row) {
        String tone=switch(status) {
            case "Ready to Draw" -> "ready";
            case "Collecting" -> "collecting";
            case "Claimed" -> "claimed";
            case "Awaiting claim" -> "pending";
            case "Selected" -> "selected";
            case "Shipped" -> "shipped";
            case "Replaced" -> "replaced";
            case "Expired" -> "expired";
            default -> "closed";
        };
        b.append("<section class=").append(tone).append("><small>").append(escape(status))
            .append("</small><h4>").append(text(row,"draw_date")).append("</h4>");
    }

    static void drawingCards(StringBuilder b,List<Map<String,String>> periods,List<Map<String,String>> history,
                             String form,WinnerDetails details) throws SQLException {
        var cards=new ArrayList<>(periods);
        cards.addAll(history);
        cards.sort(Comparator.comparing((Map<String,String> row) -> LocalDate.parse(row.get("draw_date"))).reversed());
        for(String kind:List.of("Weekly","Monthly","Grand")) {
            String heading=kind.equals("Grand")?"Quarterly":kind;
            b.append("<details class=drawing-group><summary><h3>").append(heading)
                .append(" drawings</h3></summary><div class=grid>");
            boolean found=false;
            for(var p:cards) {
                if(!kind.equals(p.get("kind"))) continue;
                found=true;
                if(p.containsKey("status")) {
                    cardTitle(b,p.get("status"),p);
                    details.render(p);
                    continue;
                }
                boolean closed="t".equals(p.get("closed"));
                boolean empty="0".equals(p.get("tickets"));
                cardTitle(b,closed?(empty?"No eligible entries":"Ready to Draw"):"Collecting",p);
                b.append("<p>").append(switch(p.get("kind")) {
                        case "Weekly" -> "Accessory of choice";
                        case "Monthly" -> "Personalized campsite plaque";
                        default -> "Custom RV miniature";
                    })
                    .append("</p><p>").append(text(p,"first_day")).append(" through ").append(LocalDate.parse(p.get("draw_date")).minusDays(1))
                    .append("</p><strong>").append(text(p,"people")).append(" participants &middot; ").append(text(p,"tickets"))
                    .append(" eligible entries</strong>");
                if(closed && !empty) b.append(drawForm(form,p,false));
                b.append("</section>");
            }
            if(!found) b.append("<p>No drawings yet.</p>");
            b.append("</div></details>");
        }
    }

    static String maskedEmail(String email) {
        if (email == null || !email.matches("[A-Za-z0-9][^@]*@[^@]+[.][A-Za-z]{2,63}"))
            return "Email hidden";
        return Character.toUpperCase(email.charAt(0)) + "****@******."
            + email.substring(email.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
    }

    private void dashboard(StringBuilder b,DrawingStore store,String form,DailyTopics topics,String reveal) throws SQLException {
        var history=store.history();
        if(!reveal.isEmpty()) {
            for(var w:history) if(reveal.equals(w.get("id"))) {
                b.append("<section class=reveal><h2>We have a winner!</h2><strong>")
                    .append(escape(maskedEmail(w.get("email")))).append("</strong><p>")
                    .append(text(w,"kind")).append(" drawing &middot; ").append(text(w,"draw_date"))
                    .append("</p><p>Winning entry &middot; ").append(text(w,"entry_day")).append(" &middot; ")
                    .append(escape(topics.title(w.get("topic_token")))).append("</p><p>")
                    .append(text(w,"winner_entries")).append(" entries in this drawing</p></section>");
            }
            b.append("<a href='").append(ADMIN).append("'>Back to dashboard</a>"); return;
        }
        b.append("<p>One chance per eligible entry. Weekly winners may win once per quarter. Each month has a separate plaque drawing. Grand prize winners may win once per year. "
            +"The last entry day determines the period. Administrators are excluded.</p><h2>Drawings</h2>");
        drawingCards(b,store.periods(),history,form,w -> winnerDetails(b,store,form,topics,w));
        stats(b,store,topics);
    }

    private void winnerDetails(StringBuilder b,DrawingStore store,String form,DailyTopics topics,
                               Map<String,String> w) throws SQLException {
        long id=Long.parseLong(w.get("id"));
        String status=w.get("status");
        b.append("<strong>").append(text(w,"email")).append("</strong> &middot; ")
            .append("<a href='?reveal=").append(id).append("'>Masked reveal</a><p>")
            .append(text(w,"participant_count")).append(" participants &middot; ").append(text(w,"ticket_count"))
            .append(" entries &middot; Winning entry ").append(text(w,"entry_day")).append(" &middot; ")
            .append(escape(topics.title(w.get("topic_token")))).append("</p>");
        if(w.get("deadline")!=null) b.append("<p>Claim deadline &middot; ").append(text(w,"deadline")).append("</p>");
        if(status.equals("Selected")) b.append(form).append(hidden("id",id))
            .append("<label><input type=checkbox name=sendMail value=yes> Send email to the winner and reminders on days 3 and 6 if unclaimed. Leave unchecked for preview only.</label>")
            .append(button("notify","Start seven-day claim period")).append("</form>");
        if(status.equals("Expired")) b.append(drawForm(form,w,true));
        if(w.get("name")!=null) {
            b.append("<details><summary>Fulfillment &middot; ").append(text(w,"prize")).append("</summary><p>")
                .append(text(w,"name")).append("</p><pre>").append(text(w,"address")).append("</pre><p>")
                .append("Monthly".equals(w.get("kind"))?"Names on plaque &middot; ":"")
                .append(text(w,"details")).append(" ").append(text(w,"photo_link")).append("</p>");
            if(w.get("doorstop_color")!=null)
                b.append("<p>Doorstop color &middot; ").append(text(w,"doorstop_color")).append("</p>");
            if(w.get("shelf_color")!=null)
                b.append("<p>Shelf color &middot; ").append(text(w,"shelf_color")).append("</p>");
            if(w.get("bin_color")!=null)
                b.append("<p>Trash bin color &middot; ").append(text(w,"bin_color")).append("</p>");
            if(w.get("hanger_color")!=null)
                b.append("<p>Hanger color &middot; ").append(text(w,"hanger_color")).append("</p>");
            if ("Monthly".equals(w.get("kind"))) {
                b.append("<p>Standard wording &middot; Making Memories One Campsite at a Time</p>");
                if(w.get("plaque_wording")!=null)
                    b.append("<p><strong>Optional request for review</strong> &middot; ").append(text(w,"plaque_wording"))
                        .append("</p><p>Use the standard wording unless you approve the request.</p>");
            }
            b.append("<p>Permission to display name &middot; ")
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
            SELECT l.event,a.email,to_char(l.recorded_at AT TIME ZONE 'America/Chicago','YYYY-MM-DD HH24:MI') stamp
            FROM giveaway.audit_log l JOIN id_manager.account a ON a.account_id=l.actor
            WHERE l.winner_id=? ORDER BY l.recorded_at
            """,id))
            b.append("<p>").append(text(log,"stamp")).append(" &middot; ").append(text(log,"email"))
                .append(" &middot; ").append(text(log,"event")).append("</p>");
        b.append("</details></section>");
    }

    private void stats(StringBuilder b,DrawingStore store,DailyTopics topics) throws SQLException {
        b.append("<details class=drawing-group><summary><h2>Participation this week</h2></summary><section>");
        var stats=store.rows("""
            WITH counts AS (
                SELECT account_id,count(*) days,min(entry_day) first_day
                FROM giveaway.entry WHERE entry_day >= (SELECT first_day FROM giveaway.periods WHERE kind='Weekly' AND NOT closed)
                AND entry_day <= (now() AT TIME ZONE 'America/Chicago')::date
                AND account_id NOT IN (SELECT account_id FROM giveaway.administrators) GROUP BY account_id
            )
            SELECT count(*) FILTER(WHERE days>1) returning_count,count(*) FILTER(WHERE days=(SELECT draw_date-first_day FROM giveaway.periods WHERE kind='Weekly' AND NOT closed)) perfect,
                   count(*) FILTER(WHERE NOT EXISTS(SELECT FROM giveaway.entry e WHERE e.account_id=c.account_id
                        AND e.entry_day<c.first_day)) newcomers FROM counts c
            """).getFirst();
        b.append("<p>First-time participants &middot; ").append(text(stats,"newcomers"))
            .append(" &nbsp; Multiple days &middot; ").append(text(stats,"returning_count"))
            .append(" &nbsp; Every day in the drawing period &middot; ").append(text(stats,"perfect")).append("</p><ol>");
        for(var t:store.rows("""
            SELECT topic_token,count(*) total FROM giveaway.entry
            WHERE entry_day >= (SELECT first_day FROM giveaway.periods WHERE kind='Weekly' AND NOT closed)
                AND entry_day <= (now() AT TIME ZONE 'America/Chicago')::date
            AND account_id NOT IN (SELECT account_id FROM giveaway.administrators)
            GROUP BY topic_token ORDER BY total DESC,topic_token
            """))
            b.append("<li>").append(escape(topics.title(t.get("topic_token")))).append(" &middot; ").append(text(t,"total")).append("</li>");
        b.append("</ol></section></details>");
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
                b.append(DrawingStore.HANGER.equals(p.get("name"))?"<option class=hanger>":
                    DrawingStore.DOORSTOP.equals(p.get("name"))?"<option class=doorstop>":
                    DrawingStore.KITCHEN.equals(p.get("name"))?"<option class=kitchen>":
                    DrawingStore.SHELF.equals(p.get("name"))?"<option class=shelf value='Shelf'>":
                    DrawingStore.BIN.equals(p.get("name"))?"<option class=bin>":"<option>").append(DrawingStore.SHELF.equals(p.get("name")) ? "Medicine Cabinet Shelf Organizer" : text(p,"name")).append("</option>");
            b.append("</select></label>");
            if ("Weekly".equals(w.get("kind"))) {
                b.append("""
                    <div class=medicine-size>
                      <label>Total width in inches (up to 14)<input inputmode=decimal name=shelfWidth value=10.5></label>
                      <label>Depth in inches (up to 6)<input inputmode=decimal name=shelfDepth value=4></label>
                      Height is 2.5 inches. Widths of 10 to 14 inches come in two connected sections.
                    </div>
                    """);
                colorPicker(b,"shelf","shelfColor","Shelf color (PLA or PETG)",store.colors(DrawingStore.SHELF));
                colorPicker(b,"hanger","color","Hanger color (PETG)",store.colors(DrawingStore.HANGER));
                colorPicker(b,"bin","binColor","Trash bin color (PLA or PETG)",store.colors(DrawingStore.BIN));
                colorPicker(b,"doorstop","doorstopColor","Doorstop color (TPU)",store.colors(DrawingStore.DOORSTOP));
            }
            if ("Monthly".equals(w.get("kind"))) {
                b.append(input("details","Names for the bottom of the plaque, exactly as you want them printed","required maxlength=120"))
                    .append("<p>Standard wording: <strong>Making Memories One Campsite at a Time</strong></p>")
                    .append(input("wording","Optional minor wording change","maxlength=160"))
                    .append("<p>Requests are subject to Professor Jerry’s approval. If declined, the standard wording will be used. ")
                    .append("<a href='/giveaway-rules.html#plaques' target='_blank' rel='noopener'>Personalization guidelines</a></p>");
            } else b.append(input("details",grand?"RV year, make and model":"Dimensions or compatibility notes",
                "maxlength=1000"+(grand?" required":"")));
            if(grand) b.append(input("photo","Optional HTTPS link to RV photos","type=url maxlength=1000"));
            b.append("<label><input type=checkbox name=publicity value=yes> Show my first name and last initial on the public winners page instead of my masked email or winner number. Leave unchecked to keep my name private.</label>")
                .append(button("claim","Submit claim")).append("</form></section>");
        }
    }
}
