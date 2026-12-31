package rv;

import java.security.SecureRandom;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class DrawingStore {
    public record Color(String name,String hex) {}
    static final String SHELF="Shelf", KITCHEN="Kitchen Cabinet Shelf Organizer", HANGER="Closet-Saver Hanger", BIN="Cabinet handle trash bin", DOORSTOP="Flexible RV Doorstop";

    List<Color> colors(String prize) throws SQLException {
        var palette=switch(prize) {
            case DOORSTOP -> rows("""
                SELECT name,hex FROM giveaway.filament_color
                JOIN giveaway.tpu_inventory ON color=name
                WHERE available ORDER BY lower(name)='black' DESC,position,name
                """);
            case HANGER,SHELF,KITCHEN,BIN -> rows("SELECT name,hex FROM giveaway.accessory_colors WHERE hanger OR NOT ? ORDER BY (? AND lower(name)='black') DESC,position,name",HANGER.equals(prize),!HANGER.equals(prize));
            default -> throw new IllegalArgumentException("Unknown accessory.");
        };
        return palette
            .stream().map(row -> new Color(row.get("name"),row.get("hex"))).toList();
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private final Connection db;
    DrawingStore(Connection db) { this.db=db; }

    private PreparedStatement prepare(String sql,Object... args) throws SQLException {
        var q=db.prepareStatement(sql);
        for(int n=0;n<args.length;n++) q.setObject(n+1,args[n]);
        return q;
    }
    List<Map<String,String>> rows(String sql,Object... args) throws SQLException {
        try(var q=prepare(sql,args);var r=q.executeQuery()) {
            var result=new ArrayList<Map<String,String>>();
            var md=r.getMetaData();
            while(r.next()) {
                var row=new HashMap<String,String>();
                for(int i=1;i<=md.getColumnCount();i++)
                    row.put(md.getColumnLabel(i),r.getString(i));
                result.add(row);
            }
            return result;
        }
    }
    private void change(String sql,Object... args) throws SQLException {
        try(var q=prepare(sql,args)) {
            if(q.executeUpdate()!=1) throw new IllegalArgumentException("This action is no longer available.");
        }
    }
    private void audit(long winner,long actor,String event) throws SQLException {
        change("INSERT INTO giveaway.audit_log(winner_id,actor,event) VALUES (?,?,?)",winner,actor,event);
    }
    private void lock() throws SQLException {
        if(db.getAutoCommit()) throw new IllegalStateException("Transaction required");
        // Serialize cross-period repeat-winner checks as well as competing clicks.
        try(var q=db.createStatement()) { q.execute("SELECT pg_advisory_xact_lock(721404)"); }
    }

    List<Map<String,String>> inventory() throws SQLException {
        return rows("""
            SELECT c.name,c.hex,c.revision,a.carried AS pla,p.carried AS petg,t.carried AS tpu,
                   t.carried AND NOT t.available AS tpu_out,
                   a.carried AND NOT a.available AS pla_out,p.carried AND NOT p.available AS petg_out
            FROM giveaway.filament_color c
            LEFT JOIN giveaway.pla_inventory a ON a.color=c.name
            LEFT JOIN giveaway.petg_inventory p ON p.color=c.name
            LEFT JOIN giveaway.tpu_inventory t ON t.color=c.name
            ORDER BY lower(c.name)
            """);
    }

    void saveColor(String name,String hex,long revision,boolean pla,boolean plaOut,boolean petg,boolean petgOut,boolean tpu,boolean tpuOut)
            throws SQLException {
        lock();
        if(name.isBlank() || name.length()>50 || name.chars().anyMatch(Character::isISOControl)
                || !hex.matches("#[0-9a-fA-F]{6}"))
            throw new IllegalArgumentException("Enter a color name and select a swatch.");
        if(!pla && !petg && !tpu) throw new IllegalArgumentException("Select at least one material.");
        if(revision == -1) {
            if(!rows("SELECT 1 FROM giveaway.filament_color WHERE lower(name)=lower(?)",name).isEmpty())
                throw new IllegalArgumentException("That color already exists. Update its row below.");
            change("INSERT INTO giveaway.filament_color(name,hex) VALUES (?,?)",name,hex);
        } else {
            change("UPDATE giveaway.filament_color SET hex=?,revision=revision+1 WHERE name=? AND revision=?",
                hex,name,revision);
        }
        stock("pla_inventory",name,pla,plaOut);
        stock("petg_inventory",name,petg,petgOut);
        stock("tpu_inventory",name,tpu,tpuOut);
    }

    boolean renameColor(String name,String next,long revision) throws SQLException {
        if(next.isBlank() || next.length()>50 || next.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Enter a valid color name.");
        lock();
        if(!rows("SELECT 1 FROM giveaway.filament_color WHERE lower(name)=lower(?) AND name<>?",next,name).isEmpty())
            return false;
        change("UPDATE giveaway.filament_color SET name=?,revision=revision+1 WHERE name=? AND revision=?",next,name,revision);
        return true;
    }

    void deleteColor(String name,long revision) throws SQLException {
        lock();
        if(rows("SELECT 1 FROM giveaway.filament_color WHERE name=? AND revision=? FOR UPDATE",name,revision).isEmpty())
            throw new IllegalArgumentException("Color changed or removed. Review the current inventory.");
        for(String table:List.of("pla_inventory","petg_inventory","tpu_inventory")) {
            try(var q=prepare("DELETE FROM giveaway."+table+" WHERE color=?",name)) { q.executeUpdate(); }
        }
        change("DELETE FROM giveaway.filament_color WHERE name=? AND revision=?",name,revision);
    }

    private void stock(String table,String name,boolean carried,boolean out) throws SQLException {
        change("INSERT INTO giveaway."+table+" (color,carried,available) VALUES (?,?,?) "+
            "ON CONFLICT (color) DO UPDATE SET carried=excluded.carried,available=excluded.available",
            name,carried,carried && !out);
    }

    List<Map<String,String>> periods() throws SQLException {
        return rows("""
            SELECT p.*, w.id, count(t.account_id) tickets,count(distinct t.account_id) people
            FROM giveaway.periods p
            LEFT JOIN giveaway.winner w ON w.kind=p.kind AND w.draw_date=p.draw_date AND w.replaced_reason IS NULL
            LEFT JOIN giveaway.tickets t ON p.kind=t.kind AND p.draw_date=t.draw_date
            WHERE w.id IS NULL
            GROUP BY p.kind,p.draw_date,p.first_day,p.closed,w.id
            ORDER BY p.closed DESC,p.draw_date
            """);
    }

    long draw(long actor,String kind,LocalDate date,long alternate,String reason) throws SQLException {
        lock();
        if(rows("SELECT 1 FROM giveaway.periods WHERE kind=? AND draw_date=? AND closed",kind,date).isEmpty())
            throw new IllegalArgumentException("This entry period is not closed.");
        if(alternate!=0) {
            if(reason.isBlank() || reason.length()>400) throw new IllegalArgumentException("Provide an alternate selection reason.");
            change("""
                UPDATE giveaway.winner SET replaced_reason=? WHERE id=? AND kind=? AND draw_date=?
                AND replaced_reason IS NULL AND notified_at + interval '168 hours' <= now()
                AND NOT EXISTS (SELECT FROM giveaway.claim WHERE winner_id=?)
                """,reason,alternate,kind,date,alternate);
            audit(alternate,actor,"Replaced: "+reason);
        }
        if(!rows("SELECT 1 FROM giveaway.winner WHERE kind=? AND draw_date=? AND replaced_reason IS NULL",kind,date).isEmpty())
            throw new IllegalArgumentException("This drawing already has a winner.");
        var pool=rows("""
            SELECT account_id,entry_day FROM giveaway.tickets WHERE kind=? AND draw_date=?
            ORDER BY entry_day,account_id
            """,kind,date);
        if(pool.isEmpty()) throw new IllegalArgumentException("No eligible entries remain.");
        var ticket=pool.get(RANDOM.nextInt(pool.size()));
        var account=ticket.get("account_id");
        long people=pool.stream().map(t->t.get("account_id")).distinct().count();
        long entries=pool.stream().filter(t->account.equals(t.get("account_id"))).count();
        var inserted=rows("""
            INSERT INTO giveaway.winner(kind,draw_date,account_id,entry_day,selected_by,ticket_count,participant_count,winner_entries)
            VALUES (?,?,?,?,?,?,?,?) RETURNING id
            """,kind,date,Long.parseLong(account),LocalDate.parse(ticket.get("entry_day")),actor,pool.size(),people,entries);
        long id=Long.parseLong(inserted.getFirst().get("id"));
        audit(id,actor,alternate==0?"Selected":"Alternate selected");
        return id;
    }

    void notifyWinner(long actor,long id,boolean send) throws SQLException {
        lock();
        change("""
            UPDATE giveaway.winner SET notified_at=now()
            WHERE id=? AND notified_at IS NULL AND replaced_reason IS NULL
            """,id);
        for(int day:new int[]{0,3,6})
            change("INSERT INTO giveaway.notification(winner_id,day_offset,due_at,send_enabled) VALUES (?,?,now()+? * interval '24 hours',?)",id,day,day,send);
        audit(id,actor,send?"Staging emails authorized":"Preview claim window started");
    }

    void claim(long actor,long id,String name,String address,String prize,String details,String photo,boolean publicity,String wording,String color)
            throws SQLException {
        lock();
        boolean shelf=SHELF.equals(prize) || KITCHEN.equals(prize), hanger=HANGER.equals(prize), bin=BIN.equals(prize), doorstop=DOORSTOP.equals(prize);
        if((shelf || hanger || bin || doorstop) && colors(prize).stream().noneMatch(c -> c.name().equals(color)))
            throw new IllegalArgumentException("Choose an available color for your prize.");
        if (wording.length()>160 || wording.contains("\n") || wording.contains("\r"))
            throw new IllegalArgumentException("Use one short line for your wording request.");
        if(name.isBlank() || address.isBlank() || name.length()>120 || address.length()>500 || details.length()>1000
            || photo.length()>1000 || (!photo.isEmpty() && !photo.matches("https://[^\\s]+")))
            throw new IllegalArgumentException("Check the name, address and optional HTTPS photo link.");
        change("""
            INSERT INTO giveaway.claim(winner_id,name,address,prize,details,photo_link,publicity,plaque_wording,hanger_color,bin_color,doorstop_color,shelf_color)
            SELECT w.id,?,?,?,?,?,?,CASE WHEN w.kind='Monthly' THEN nullif(trim(?),'') END,?,?,?,?
            FROM giveaway.winner w JOIN giveaway.prize p ON p.kind=w.kind
            WHERE w.id=? AND w.account_id=? AND p.name=? AND w.replaced_reason IS NULL
              AND w.notified_at+interval '168 hours'>now() AND (w.kind='Weekly' OR trim(?)<>'')
            ON CONFLICT DO NOTHING
            """,name,address,prize,details,photo,publicity,wording,hanger?color:null,bin?color:null,doorstop?color:null,shelf?color:null,id,actor,prize,details);
        audit(id,actor,"Claimed");
    }
    void ship(long actor,long id) throws SQLException {
        lock();
        change("""
            UPDATE giveaway.winner SET shipped_at=now() WHERE id=? AND shipped_at IS NULL
            AND replaced_reason IS NULL AND EXISTS (SELECT FROM giveaway.claim WHERE winner_id=?)
            """,id,id);
        audit(id,actor,"Shipped");
    }
    List<Map<String,String>> history() throws SQLException {
        return rows("""
            SELECT w.*,a.email,e.topic_token,c.name,c.address,c.prize,c.details,c.photo_link,c.publicity,c.plaque_wording,c.hanger_color,c.bin_color,c.doorstop_color,c.shelf_color,
               CASE WHEN w.replaced_reason IS NOT NULL THEN 'Replaced'
                 WHEN shipped_at IS NOT NULL THEN 'Shipped' WHEN c.winner_id IS NOT NULL THEN 'Claimed'
                 WHEN notified_at IS NULL THEN 'Selected'
                 WHEN notified_at+interval '168 hours'<=now() THEN 'Expired' ELSE 'Awaiting claim' END AS status,
               to_char((notified_at+interval '168 hours') AT TIME ZONE 'America/Chicago','Mon DD YYYY HH24:MI') deadline
            FROM giveaway.winner w JOIN id_manager.account a USING(account_id)
            JOIN giveaway.entry e USING(account_id,entry_day)
            LEFT JOIN giveaway.claim c ON c.winner_id=w.id ORDER BY w.id DESC
            """);
    }
}
