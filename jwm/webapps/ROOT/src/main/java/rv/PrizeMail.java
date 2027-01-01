package rv;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.sql.*;
import java.util.logging.Logger;

/** Only notifications explicitly authorized by an administrator can be sent. */
record PrizeMail(IdManager accounts, Session mail, boolean production) implements Runnable {
    private static final Logger LOG=Logger.getLogger(PrizeMail.class.getName());
    @Override public void run() {
        try {
            for(int i=0;i<10 && !Thread.currentThread().isInterrupted();i++) {
                try(var db=accounts.connection()) {
                    db.setAutoCommit(false);
                    if(!next(db)) break;
                    db.commit();
                }
            }
        } catch(SQLException | RuntimeException ex) {
            LOG.warning("Prize queue unavailable: "+(ex instanceof SQLException sql?sql.getSQLState():ex.getClass().getSimpleName()));
        }
    }

    boolean next(Connection db) throws SQLException {
        var rows=new DrawingStore(db).rows("""
            SELECT n.winner_id,n.day_offset,a.email,w.kind,
                   to_char((w.notified_at+interval '168 hours') AT TIME ZONE 'America/Chicago','Mon DD YYYY HH24:MI') deadline
            FROM giveaway.notification n JOIN giveaway.winner w ON w.id=n.winner_id
            JOIN id_manager.account a USING(account_id)
            WHERE n.send_enabled AND n.sent_at IS NULL AND n.due_at<=now() AND n.attempts<5
              AND (n.last_attempt IS NULL OR n.last_attempt < now()-interval '15 minutes')
              AND w.replaced_reason IS NULL AND w.notified_at+interval '168 hours'>now()
              AND a.disabled_at IS NULL AND a.email_verified_at IS NOT NULL
              AND NOT EXISTS (SELECT FROM giveaway.claim WHERE winner_id=w.id)
              AND NOT EXISTS (SELECT FROM giveaway.notification newer WHERE newer.winner_id=w.id
                              AND newer.due_at>n.due_at AND newer.due_at<=now())
            ORDER BY n.due_at LIMIT 1 FOR UPDATE OF n SKIP LOCKED
            """);
        if(rows.isEmpty()) return false;
        var row=rows.getFirst();
        boolean sent=false;
        try {
            var message=new MimeMessage(mail);
            message.setFrom(new InternetAddress("noreply@professorjerryrv.com"));
            message.setRecipient(Message.RecipientType.TO,new InternetAddress(row.get("email"),true));
            message.setSubject((production ? "" : "[STAGING TEST] ") + "Professor Jerry RV "+switch(row.get("day_offset")) {
                case "0" -> "winner selection";
                case "3" -> "claim reminder";
                default -> "final claim reminder";
            });
            message.setText((production ? "" : "This is a staging test. No actual prize is awarded.\r\n\r\n")
                +"Your "+row.get("kind")+" drawing entry was selected. Verify this email address and submit your claim by "
                +row.get("deadline")+" Central.\r\n\r\nhttps://" + (production ? "" : "staging.") + "professorjerryrv.com"+DrawingPortal.CLAIM
                +"\r\n\r\nProfessor Jerry RV will NEVER ask for a credit card, payment or shipping fee to claim a prize. Never share your verification code.");
            Transport.send(message);
            sent=true;
        } catch(MessagingException e) { LOG.warning("Notification delivery failed for winner "+row.get("winner_id")); }
        try(var q=db.prepareStatement("""
            UPDATE giveaway.notification SET attempts=attempts+1,last_attempt=now(),
            sent_at=CASE WHEN ? THEN now() END WHERE winner_id=? AND day_offset=?
            """)) {
            q.setBoolean(1,sent);
            q.setLong(2,Long.parseLong(row.get("winner_id")));
            q.setInt(3,Integer.parseInt(row.get("day_offset")));
            q.executeUpdate();
        }
        return true;
    }
}
