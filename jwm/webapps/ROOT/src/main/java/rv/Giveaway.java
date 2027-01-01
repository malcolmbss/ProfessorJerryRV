package rv;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

final class Giveaway implements AutoCloseable {
    private final String rulesVersion;
    final boolean production;
    public record Result(String date,String kind,String name,String prize) {}
    private static final DateTimeFormatter DRAW_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu", Locale.US);
    record Drawings(LocalDate weekly, LocalDate monthly, LocalDate grand) {
        static Drawings next(LocalDate today) {
            if (today.equals(DailyTopics.START.minusDays(1))) today = DailyTopics.START;
            int months = 3 - (today.getMonthValue() - 1) % 3;
            LocalDate monday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
            return new Drawings(monday.equals(LocalDate.of(2027,1,4)) ? monday.plusWeeks(1) : monday,
                today.withDayOfMonth(1).plusMonths(1), today.withDayOfMonth(1).plusMonths(months));
        }
    }
    private final IdManager accounts;
    private final SecureRandom random = new SecureRandom();
    private final Map<String,Instant> sent = new HashMap<>();
    private final Session mail;
    private final java.util.concurrent.ScheduledExecutorService reminders =
        java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    final DrawingPortal portal;

    Giveaway(boolean production) throws IOException {
        this.production = production;
        rulesVersion = production ? "learn-win-2027-2" : "learn-win-staging-3";
        accounts = new IdManager(production);
        portal = new DrawingPortal(accounts,this);
        Properties props = new Properties();
        props.setProperty("mail.smtp.host","127.0.0.1");
        props.setProperty("mail.smtp.port","587");
        for (String timeout : List.of("connectiontimeout","timeout","writetimeout"))
            props.setProperty("mail.smtp." + timeout,"6000");
        mail = Session.getInstance(props);
        reminders.scheduleWithFixedDelay(new PrizeMail(accounts,mail,production),30,60,java.util.concurrent.TimeUnit.SECONDS);
    }

    static final class Challenge {
        final String email;
        final Instant expires;
        private final String code;
        private int attempts = 5;
        Challenge(String email, String code, Instant now) {
            this.email = email;
            this.code = code;
            expires = now.plusSeconds(600);
        }
        boolean active(Instant now) { return attempts > 0 && now.isBefore(expires); }
        boolean accept(String input, Instant now) {
            if (!active(now)) return false;
            attempts--;
            if (!code.equals(input)) return false;
            attempts = 0;
            return true;
        }
    }

    private synchronized boolean permit(String email, Instant now) {
        sent.values().removeIf(t -> !now.isBefore(t));
        if (sent.size() >= 30) return false;
        return sent.putIfAbsent(email.toLowerCase(Locale.ROOT),now.plusSeconds(60)) == null;
    }

    String send(HttpSession session, String email, String purpose) throws MessagingException {
        if (email.length() > 254 || !email.matches("[a-zA-Z0-9_+%.'-]+@[a-zA-Z0-9.-]+[.][a-zA-Z]{2,}"))
            return "Please enter a valid email address.";
        InternetAddress recipient;
        try { recipient = new InternetAddress(email,true); }
        catch (AddressException e) { return "Please enter a valid email address."; }
        if (!permit(email,Instant.now())) return "Please wait a minute before requesting another code.";
        String code = Integer.toString(100000 + random.nextInt(900000));
        var message = new MimeMessage(mail);
        message.setFrom(new InternetAddress("noreply@professorjerryrv.com"));
        message.setRecipient(Message.RecipientType.TO,recipient);
        message.setSubject(production ? "Professor Jerry RV verification code" : "Professor Jerry RV staging verification code");
        message.setText(("admin".equals(purpose) ? "Administrator sign-in.\r\n\r\n" : "") + emailBody(code, production));
        Transport.send(message);
        session.setAttribute(purpose,new Challenge(email,code,Instant.now()));
        return "Check your email for a six-digit code.";
    }

    static String emailBody(String code, boolean production) {
        return "Your Professor Jerry RV verification code is\r\n\r\n" + code
            + "\r\n\r\nEnter it in the same browser within 10 minutes. Never share this code with anyone, including Professor Jerry.\r\n\r\n"
            + (production ? "" : "This is a staging test of the RV Accessory Giveaway. No prize entry will be awarded. ")
            + "If you didn't request this code, ignore this email.";
    }

    private static final String COOKIE = "__Host-pjrv-remember";

    static Cookie browserCookie(String token) {
        Cookie cookie = new Cookie(COOKIE, token == null ? "" : token);
        cookie.setPath("/");
        cookie.setSecure(true);
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite","Lax");
        cookie.setMaxAge(token == null ? 0 : 90 * 86400);
        return cookie;
    }

    static String token(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) for (Cookie cookie : cookies)
            if (COOKIE.equals(cookie.getName()) && cookie.getValue().matches("[0-9a-f]{64}"))
                return cookie.getValue();
        return null;
    }

    private IdManager.Account currentAccount(HttpServletRequest req,HttpServletResponse res) throws SQLException {
        String token=token(req);
        if(token!=null) {
            var account=accounts.renew(token);
            res.addCookie(browserCookie(account==null?null:token));
            if(account!=null) req.setAttribute("rememberedAccount",account);
            return account;
        }
        var session=req.getSession(false);
        return session==null?null:(IdManager.Account)session.getAttribute("signedInAccount");
    }

    Long adminId(HttpServletRequest req,HttpServletResponse res) throws SQLException {
        var account=currentAccount(req,res);
        return account!=null && accounts.isAdmin(account.id()) ? account.id() : null;
    }

    void visit(HttpServletRequest req,HttpServletResponse res) {
        if(token(req)==null && req.getSession(false)==null) return;
        try {
            boolean admin=adminId(req,res)!=null;
            if(admin || req.getAttribute("rememberedAccount")!=null ||
                    (req.getSession(false)!=null && req.getSession(false).getAttribute("signedInAccount")!=null))
                res.setHeader("Cache-Control","private, no-store");
            req.setAttribute("participantAdmin",admin);
            if(admin) req.setAttribute("showAdministration",true);
        } catch (SQLException e) {
            res.setHeader("Cache-Control","private, no-store");
            req.getServletContext().log("Account lookup unavailable: " + e.getSQLState());
        }
    }

    void signOut(HttpServletRequest req,HttpServletResponse res) throws SQLException {
        var session=req.getSession();
        String previous=token(req);
        if(previous!=null) accounts.forget(previous);
        res.addCookie(browserCookie(null));
        DrawingPortal.clearLogin(session);
        session.removeAttribute("challenge");
        session.removeAttribute("signedInAccount");
        session.removeAttribute("signupCsrf");
        req.changeSessionId();
    }

    void signedIn(HttpServletRequest req,HttpServletResponse res,IdManager.Account account) throws SQLException {
        var session=req.getSession();
        String previous=token(req);
        if(previous!=null) accounts.forget(previous);
        req.changeSessionId();
        DrawingPortal.clearLogin(session);
        session.removeAttribute("challenge");
        session.removeAttribute("signupCsrf");
        if ("yes".equals(req.getParameter("remember"))) {
            res.addCookie(browserCookie(accounts.remember(account.id())));
            session.removeAttribute("signedInAccount");
        } else {
            res.addCookie(browserCookie(null));
            session.setAttribute("signedInAccount",account);
        }
    }

    private String submit(HttpServletRequest req, HttpServletResponse res, HttpSession session, String topic)
            throws MessagingException, SQLException {
        String action = req.getParameter("action");
        if ("reset".equals(action)) {
            signOut(req,res);
            return "Enter an email address to start again.";
        }
        var account = currentAccount(req,res);
        if (account == null && "send".equals(action))
            return send(session,Objects.toString(req.getParameter("email"),"").strip(),"challenge");
        if (account == null && "verify".equals(action)) {
            var pending = (Challenge)session.getAttribute("challenge");
            if (pending == null || !pending.active(Instant.now())) return "Request a new code to continue.";
            if (!pending.accept(req.getParameter("code"),Instant.now()))
                return pending.active(Instant.now()) ? "Incorrect code. Try again." : "Please request a new code.";
            session.removeAttribute("challenge");
            account = accounts.verifiedAccount(pending.email);
            signedIn(req,res,account);
        } else if (account == null || !"enter".equals(action)) return "Please try again.";
        if (accounts.isAdmin(account.id())) return null;
        if (!accepted(account.id(), rulesVersion.equals(req.getParameter("agree"))))
            return "Please read and accept the Learn & Win rules before entering.";
        return accounts.enter(account.id(),topic)
            ? "Your entry for today has been successfully registered."
            : null; // A duplicate uses the normal daily status after redirect.
    }

    private boolean accepted(long id,boolean agree) throws SQLException {
        try (var c = accounts.connection()) {
            if (agree) try (var q=c.prepareStatement("""
                INSERT INTO giveaway.rules_acceptance(account_id,version) VALUES (?,?) ON CONFLICT DO NOTHING
                """)) {
                q.setLong(1,id);
                q.setString(2,rulesVersion);
                q.executeUpdate();
                return true;
            }
            return !new DrawingStore(c).rows("SELECT 1 FROM giveaway.rules_acceptance WHERE account_id=? AND version=?",
                    id,rulesVersion).isEmpty();
        }
    }

    private void totals(HttpServletRequest req,long id) throws SQLException {
        var status=accounts.entryStatus(id);
        req.setAttribute("canEnter",!status.enteredToday());
        req.setAttribute("weeklyEntries",status.weekly());
        req.setAttribute("monthlyEntries",status.monthly());
        req.setAttribute("grandEntries",status.grand());
        var drawings=Drawings.next(status.today());
        req.setAttribute("weeklyDrawing",drawings.weekly().format(DRAW_DATE));
        req.setAttribute("monthlyDrawing",drawings.monthly().format(DRAW_DATE));
        req.setAttribute("grandDrawing",drawings.grand().format(DRAW_DATE));
    }

    void results(HttpServletRequest req,boolean archive) {
        try (var c = accounts.connection()) {
            var rows = new DrawingStore(c).rows("""
                SELECT to_char(draw_date,'FMMonth FMDD, YYYY') AS day,kind,display_name,prize,prize_status
                FROM giveaway.public_results ORDER BY draw_date DESC,kind
                """ + (archive ? "" : " LIMIT 3"));
            req.setAttribute("results",rows);
            if (!archive) {
                var store=new DrawingStore(c);
                req.setAttribute("hangerColors",store.colors(DrawingStore.HANGER));
                req.setAttribute("binColors",store.colors(DrawingStore.BIN));
                req.setAttribute("doorstopColors",store.colors(DrawingStore.DOORSTOP));
            }
        } catch (SQLException e) {
            req.getServletContext().log("Public results unavailable: " + e.getSQLState());
        }
        if (!archive && !Boolean.TRUE.equals(req.getAttribute("participantAdmin"))) {
            var account = (IdManager.Account)req.getAttribute("rememberedAccount");
            if (account==null && req.getSession(false)!=null)
                account=(IdManager.Account)req.getSession(false).getAttribute("signedInAccount");
            if (account!=null) try { totals(req,account.id()); }
            catch(SQLException e) { req.getServletContext().log("Totals unavailable: "+e.getSQLState()); }
        }
    }

    boolean handle(HttpServletRequest req, HttpServletResponse res, DailyTopics.Topic topic) throws IOException {
        res.setHeader("Cache-Control","private, no-store");
        var session = req.getSession();
        synchronized (session) {
            String csrf = (String)session.getAttribute("signupCsrf");
            if (csrf == null) {
                csrf = UUID.randomUUID().toString();
                session.setAttribute("signupCsrf",csrf);
            }
            if ("POST".equals(req.getMethod())) {
                if (!csrf.equals(req.getParameter("csrf"))) { res.sendError(403); return true; }
                String message;
                try { message = submit(req,res,session,topic.token()); }
                catch (MessagingException | SQLException e) {
                    req.getServletContext().log("Signup failed: " + e.getClass().getSimpleName()
                        + (e instanceof SQLException sql ? " " + sql.getSQLState() : ""));
                    message = "We couldn't complete that step. Please try again in a minute.";
                }
                session.setAttribute("signupNotice",message);
                res.setStatus(303);
                res.setHeader("Location",topic.href().split("#")[0] + "#daily-signup");
                return true;
            }
            req.setAttribute("signupTopic",topic);
            req.setAttribute("rulesVersion",rulesVersion);
            req.setAttribute("signupCsrf",csrf);
            req.setAttribute("signupNotice",session.getAttribute("signupNotice"));
            session.removeAttribute("signupNotice");
            var pending = (Challenge)session.getAttribute("challenge");
            var account = (IdManager.Account)req.getAttribute("rememberedAccount");
            if (account == null) account = (IdManager.Account)session.getAttribute("signedInAccount");
            if (account != null) {
                req.setAttribute("signupEmail",account.email());
                try {
                    if (Boolean.TRUE.equals(req.getAttribute("participantAdmin"))) {
                        req.setAttribute("signupAction","admin");
                        return false;
                    }
                    totals(req,account.id());
                    if (Boolean.TRUE.equals(req.getAttribute("canEnter")))
                        req.setAttribute("needsAgreement",!accepted(account.id(),false));
                } catch (SQLException e) {
                    req.getServletContext().log("Entry status unavailable: " + e.getSQLState());
                }
            }
            req.setAttribute("signupAction",account != null ? "enter"
                : pending != null && pending.active(Instant.now()) ? "verify" : "send");
            return false;
        }
    }
    @Override public void close() {
        reminders.shutdownNow();
        accounts.close();
    }
}
