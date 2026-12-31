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
                var inventoryTest=db.setSavepoint();
                var shade=new DrawingStore.Color("Test coral","#ff7755");
                store.saveColor(shade.name(),shade.hex(),-1,true,false,true,false,false,false);
                blocked(()->store.saveColor("TEST CORAL",shade.hex(),-1,true,false,true,false,false,false));
                blocked(()->store.saveColor("None",shade.hex(),-1,false,false,false,false,false,false));
                if(!store.colors(DrawingStore.HANGER).contains(shade)) throw new AssertionError("new PETG");
                store.saveColor(shade.name(),shade.hex(),0,true,false,true,true,false,false);
                if(store.colors(DrawingStore.HANGER).contains(shade) || !store.colors(DrawingStore.BIN).contains(shade))
                    throw new AssertionError("PLA fallback");
                blocked(()->store.saveColor(shade.name(),shade.hex(),0,true,false,true,false,false,false));
                store.saveColor(shade.name(),shade.hex(),1,true,true,false,false,false,false);
                if(store.colors(DrawingStore.BIN).contains(shade) || store.inventory().stream().noneMatch(row ->
                    shade.name().equals(row.get("name")) && "t".equals(row.get("pla_out"))))
                    throw new AssertionError("out of stock");
                store.saveColor(shade.name(),shade.hex(),2,false,false,true,false,false,false);
                if(!store.colors(DrawingStore.HANGER).contains(shade)) throw new AssertionError("restock");
                blocked(()->store.deleteColor(shade.name(),2));
                store.deleteColor(shade.name(),3);
                if(store.colors(DrawingStore.BIN).contains(shade) || store.inventory().stream().anyMatch(row ->
                    shade.name().equals(row.get("name")))) throw new AssertionError("delete");
                System.out.println("Passed: stale deletion refused and temporary filament removed");
                db.rollback(inventoryTest);
                System.out.println("Passed: inventory add, stock, restock, duplicate and stale updates");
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
                blocked(()->store.claim(1,id,"Test","Sample","Shelf","","",false,"",""));
                blocked(()->store.claim(who,id,"Test","Sample","Closet-Saver Hanger","","",false,"","Unknown"));
                blocked(()->store.claim(who,id,"Test","Sample",DrawingStore.HANGER,"","",false,"","Pink"));
                var save=db.setSavepoint();
                blocked(()->store.claim(who,id,"Test","Sample",DrawingStore.DOORSTOP,"","",false,"","Gold"));
                store.claim(who,id,"Test","Sample",DrawingStore.DOORSTOP,"","",false,"","Black");
                if(!"Black".equals(store.history().getFirst().get("doorstop_color"))) throw new AssertionError("doorstop");
                db.rollback(save);
                store.saveColor("TPU test","#abcdef",-1,false,false,false,false,true,false);
                if(store.colors(DrawingStore.BIN).stream().anyMatch(x->x.name().equals("TPU test"))
                    || store.colors(DrawingStore.DOORSTOP).size()!=2
                    || !store.colors(DrawingStore.DOORSTOP).getFirst().name().equals("Black")) throw new AssertionError("TPU inventory");
                store.saveColor("TPU test","#abcdef",0,false,false,false,false,true,true);
                if(store.colors(DrawingStore.DOORSTOP).size()!=1) throw new AssertionError("TPU stock");
                db.rollback(save);
                System.out.println("Passed: TPU inventory, default black, stock and claims");
                sql.execute("INSERT INTO check_draw.pla_inventory(color) VALUES ('Gold')");
                if(store.colors(DrawingStore.BIN).stream().filter(c->c.name().equals("Gold")).count()!=1) throw new AssertionError("duplicate");
                store.claim(who,id,"Test","Sample",DrawingStore.BIN,"","",false,"","Pink");
                if(!"Pink".equals(store.history().getFirst().get("bin_color"))) throw new AssertionError("bin color");
                db.rollback(save);
                System.out.println("Passed: material restrictions, duplicate colors and pink bin claim");
                store.claim(who,id,"Test","Sample","Closet-Saver Hanger","","",false,"","Gold");
                if(!"Gold".equals(store.history().getFirst().get("hanger_color"))) throw new AssertionError("color");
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
                var october=LocalDate.of(2026,10,1);
                long plaque=store.draw(1,"Monthly",october,0,"");
                var record=store.history().getFirst();
                if(!"42".equals(record.get("ticket_count"))) throw new AssertionError("monthly tickets");
                long recipient=Long.parseLong(record.get("account_id"));
                String prize="Personalized campsite plaque";
                store.notifyWinner(1,plaque,false);
                blocked(()->store.claim(recipient,plaque,"Test","Sample",prize,"","",false,"",""));
                store.claim(recipient,plaque,"Test","Sample",prize,"Pat & Lee","",false,"Happy campers","");
                if(!"Happy campers".equals(store.history().getFirst().get("plaque_wording"))) throw new AssertionError("wording");
                if(!store.rows("SELECT * FROM check_draw.public_results WHERE kind='Monthly' AND display_name='Name withheld' AND prize=?",prize).isEmpty())
                    System.out.println("Passed: monthly draw, personalization and privacy");
                else throw new AssertionError("private plaque");
                blocked(()->store.draw(1,"Monthly",october,0,""));
                System.out.println("Passed: eligibility, daily weights, duplicate and early rejection, claims, shipping, alternate, grand prize");
            } finally { db.rollback(); }
        }
    }
}
