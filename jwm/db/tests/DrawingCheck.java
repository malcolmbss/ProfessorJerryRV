package rv;

import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;

// Run only inside the isolated rollback harness in check-drawings.sh.
class DrawingCheck {
    interface Step { void run() throws SQLException; }
    static void blocked(Step step) throws SQLException {
        try { step.run(); throw new AssertionError("Expected refusal"); }
        catch (IllegalArgumentException expected) { }
    }
    public static void main(String[] args) throws Exception {
        var env=System.getenv();
        try(var db=DriverManager.getConnection(env.get("FLYWAY_URL"),env.get("FLYWAY_USER"),env.get("FLYWAY_PASSWORD"));
            var sql=db.createStatement()) {
            if(!"pjrv_staging".equals(db.getCatalog())) throw new AssertionError();
            db.setAutoCommit(false);
            try {
                for(String file:args) sql.execute(Files.readString(Path.of(file)));
                sql.execute("""
                    INSERT INTO check_id.account(email,email_verified_at)
                    SELECT 'fixture'||n||'@example.invalid',now() FROM generate_series(1,4) n;
                    INSERT INTO check_id.account_role VALUES (1,'GIVEAWAY_ADMIN');
                    INSERT INTO check_draw.entry(account_id,entered_at,topic_token)
                    SELECT n,d,'1234567890abcdef' FROM generate_series(1,4) n CROSS JOIN
                      generate_series(timestamp '2026-09-07 18:00',timestamp '2026-09-20 18:00',interval '1 day') d
                    """);
                var store=new DrawingStore(db);
                var monday=LocalDate.of(2026,9,14);
                if(store.periods().stream().noneMatch(p->"2026-09-14".equals(p.get("draw_date"))
                        && "21".equals(p.get("tickets")) && "3".equals(p.get("people")))) throw new AssertionError("pool");
                blocked(()->store.draw(1,"Weekly",LocalDate.of(2099,1,1),0,""));
                long id=store.draw(1,"Weekly",monday,0,"");
                String result="SELECT display_name FROM check_draw.public_results WHERE draw_date=date '2026-09-14'";
                if(!"Awaiting confirmation".equals(store.rows(result).getFirst().get("display_name"))) throw new AssertionError("pending");
                blocked(()->store.draw(1,"Weekly",monday,0,""));
                store.notifyWinner(1,id,false);
                blocked(()->store.draw(1,"Weekly",monday,id,"too early"));
                var first=store.history().getFirst();
                if(!"7".equals(first.get("winner_entries"))) throw new AssertionError();
                long who=Long.parseLong(first.get("account_id"));
                blocked(()->store.claim(1,id,"Test","Sample","Shelf","","",false));
                store.claim(who,id,"Test","Sample","Shelf","","",false);
                if(!"Name withheld".equals(store.rows(result).getFirst().get("display_name"))) throw new AssertionError("private");
                sql.execute("UPDATE check_draw.claim SET name='First Middle Last', publicity=true WHERE winner_id="+id);
                if(!"First L.".equals(store.rows(result).getFirst().get("display_name"))) throw new AssertionError("initial");
                sql.execute("UPDATE check_draw.claim SET name='test@example.invalid' WHERE winner_id="+id);
                if(!"Name withheld".equals(store.rows(result).getFirst().get("display_name"))) throw new AssertionError("email");
                store.ship(1,id);
                if(!"Shipped".equals(store.history().getFirst().get("status"))) throw new AssertionError();
                long second=store.draw(1,"Weekly",monday.plusWeeks(1),0,"");
                if(!"14".equals(store.history().getFirst().get("ticket_count"))) throw new AssertionError("repeat win");
                store.notifyWinner(1,second,false);
                sql.execute("UPDATE check_draw.winner SET notified_at=now()-interval '8 days' WHERE id="+second);
                store.draw(1,"Weekly",monday.plusWeeks(1),second,"expired");
                if(store.rows("SELECT * FROM check_draw.public_results").size()!=2) throw new AssertionError("replaced");
                System.out.println("Public results privacy and alternate checks passed");
                store.draw(1,"Grand",LocalDate.of(2026,10,1),0,"");
                if(!"42".equals(store.history().getFirst().get("ticket_count"))) throw new AssertionError("grand");
                System.out.println("Passed: eligibility, daily weights, duplicate and early rejection, claims, shipping, alternate, grand prize");
            } finally { db.rollback(); }
        }
    }
}
