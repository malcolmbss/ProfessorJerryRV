package rv;

import com.zaxxer.hikari.*;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.security.*;
import java.util.HexFormat;
import java.util.Properties;

/** Accounts are provisioned only after proof of mailbox ownership. */
final class IdManager implements AutoCloseable {
    private final HikariDataSource pool;
    Connection connection() throws SQLException { return pool.getConnection(); }

    boolean isAdmin(long id) throws SQLException {
        try (var c = connection(); var q = c.prepareStatement("""
            SELECT 1 FROM giveaway.administrators JOIN id_manager.account USING(account_id)
            WHERE account_id=? AND disabled_at IS NULL AND email_verified_at IS NOT NULL
            """)) {
            q.setLong(1,id);
            try (var r = q.executeQuery()) { return r.next(); }
        }
    }

    IdManager(boolean production) throws IOException {
        String database = production ? "pjrv_prod" : "pjrv_staging";
        Properties config = new Properties();
        try (var in = Files.newInputStream(Path.of("/etc/pjrv", production ? "prod.properties" : "staging.properties"))) {
            config.load(in);
        }
        if (!(database + "_app").equals(config.getProperty("username"))
                || !config.getProperty("jdbcUrl","").contains("/" + database + "?sslmode=verify-full&"))
            throw new IOException("Unexpected database configuration");
        var settings = new HikariConfig(config);
        // Tomcat initializes DriverManager before the WAR's drivers are visible.
        settings.setDriverClassName("org.postgresql.Driver");
        settings.setMaximumPoolSize(3);
        settings.setMinimumIdle(0);
        settings.setConnectionTimeout(6000);
        settings.setInitializationFailTimeout(-1);
        settings.addDataSourceProperty("connectTimeout","5");
        settings.addDataSourceProperty("socketTimeout","10");
        pool = new HikariDataSource(settings);
    }

    record Account(long id, String email) implements Serializable {}

    Account verifiedAccount(String email) throws SQLException {
        try (var c = pool.getConnection()) {
            c.setAutoCommit(false);
            try (var create = c.prepareStatement(
                    "INSERT INTO id_manager.account(email) VALUES (?) ON CONFLICT DO NOTHING");
                 var verify = c.prepareStatement("""
                    UPDATE id_manager.account SET email_verified_at = coalesce(email_verified_at, now())
                    WHERE lower(email) = lower(?) AND disabled_at IS NULL RETURNING account_id, email
                    """)) {
                create.setString(1,email);
                create.executeUpdate();
                verify.setString(1,email);
                try (var result = verify.executeQuery()) {
                    if (!result.next()) throw new SQLException("Account unavailable");
                    var account = new Account(result.getLong(1), result.getString(2));
                    c.commit();
                    return account;
                }
            } catch (SQLException failure) {
                c.rollback();
                throw failure;
            }
        }
    }

    record EntryStatus(boolean enteredToday, int weekly, int monthly, int grand, java.time.LocalDate today) {}

    EntryStatus entryStatus(long id) throws SQLException {
        try (var c = pool.getConnection();
             var query = c.prepareStatement("""
                 SELECT entered_today, weekly_entries, monthly_entries, grand_entries,
                        (statement_timestamp() AT TIME ZONE 'America/Chicago')::date
                 FROM (VALUES (1)) AS visitor(dummy)
                 LEFT JOIN giveaway.entry_status ON account_id = ?
                 """)) {
            query.setLong(1,id);
            try (var rows = query.executeQuery()) {
                rows.next();
                return new EntryStatus(rows.getBoolean(1),rows.getInt(2),rows.getInt(3),
                    rows.getInt(4),rows.getObject(5,java.time.LocalDate.class));
            }
        }
    }

    boolean enter(long id, String topic) throws SQLException {
        try (var c = pool.getConnection();
             var insert = c.prepareStatement("""
                 INSERT INTO giveaway.entry(account_id, topic_token)
                 SELECT account_id, ? FROM id_manager.account
                 WHERE account_id = ? AND disabled_at IS NULL AND email_verified_at IS NOT NULL
                   AND account_id NOT IN (SELECT account_id FROM giveaway.administrators)
                 ON CONFLICT DO NOTHING
                 """)) {
            insert.setString(1,topic);
            insert.setLong(2,id);
            return insert.executeUpdate() == 1;
        }
    }

    private static byte[] digest(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(HexFormat.of().parseHex(token));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    String remember(long id) throws SQLException {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        try (var c = pool.getConnection();
             var cleanup = c.createStatement();
             var add = c.prepareStatement("""
                 INSERT INTO id_manager.remember_browser(token_hash, account_id, expires_at)
                 VALUES (?, ?, now() + interval '2160 hours')
                 """)) {
            cleanup.executeUpdate("DELETE FROM id_manager.remember_browser WHERE expires_at <= now()");
            add.setBytes(1,digest(token));
            add.setLong(2,id);
            add.executeUpdate();
        }
        return token;
    }

    Account renew(String token) throws SQLException {
        try (var c = pool.getConnection();
             var update = c.prepareStatement("""
                 UPDATE id_manager.remember_browser b SET expires_at = now() + interval '2160 hours'
                 FROM id_manager.account a WHERE b.token_hash = ? AND b.expires_at > now()
                   AND a.account_id = b.account_id AND a.disabled_at IS NULL
                   AND a.email_verified_at IS NOT NULL RETURNING b.account_id, a.email
                 """)) {
            update.setBytes(1,digest(token));
            try (var result = update.executeQuery()) {
                return result.next() ? new Account(result.getLong(1), result.getString(2)) : null;
            }
        }
    }

    void forget(String token) throws SQLException {
        try (var c = pool.getConnection();
             var delete = c.prepareStatement("DELETE FROM id_manager.remember_browser WHERE token_hash = ?")) {
            delete.setBytes(1,digest(token));
            delete.executeUpdate();
        }
    }

    @Override public void close() { pool.close(); }
}
