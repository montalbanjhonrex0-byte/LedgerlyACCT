import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;

class DataStore {
    private final StoreContext app;
    final File dataDir = new File(System.getProperty("user.home"), "LedgerlyData");
    final File databaseFile = new File(dataDir, "ledgerly.db");
    final File usersFile = new File(dataDir, "users.dat");
    final File sessionFile = new File(dataDir, "session.txt");
    private final String jdbcUrl;
    private static final java.time.format.DateTimeFormatter AUDIT_STAMP =
    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    DataStore(StoreContext app) {
        this.app = app;
        if (!dataDir.exists() && !dataDir.mkdirs()) throw new IllegalStateException("Cannot create Ledgerly data folder: " + dataDir);
        jdbcUrl = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
        initialize();
    }

    private Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(jdbcUrl);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("PRAGMA busy_timeout = 5000");
        }
        return c;
    }

    private void initialize() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute("PRAGMA journal_mode = WAL");
            s.execute("CREATE TABLE IF NOT EXISTS users (email TEXT PRIMARY KEY COLLATE NOCASE, full_name TEXT NOT NULL, password_hash TEXT NOT NULL, country TEXT, currency_code TEXT, currency_symbol TEXT, currency_name TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS workbooks (workbook_id TEXT PRIMARY KEY, user_email TEXT NOT NULL COLLATE NOCASE, workbook_name TEXT NOT NULL, created_at TEXT, updated_at TEXT, FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_workbooks_user_updated ON workbooks(user_email, updated_at)");
            s.execute("CREATE TABLE IF NOT EXISTS journal_lines (line_id INTEGER PRIMARY KEY AUTOINCREMENT, workbook_id TEXT NOT NULL, entry_id TEXT, entry_date TEXT, account_name TEXT, description TEXT, account_type TEXT, entry_side TEXT, amount REAL NOT NULL, adjusting INTEGER NOT NULL DEFAULT 0, voided INTEGER NOT NULL DEFAULT 0, line_order INTEGER NOT NULL, FOREIGN KEY(workbook_id) REFERENCES workbooks(workbook_id) ON DELETE CASCADE)");
            s.execute("CREATE TABLE IF NOT EXISTS app_metadata (meta_key TEXT PRIMARY KEY, meta_value TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS audit_log (audit_id INTEGER PRIMARY KEY AUTOINCREMENT, user_email TEXT NOT NULL COLLATE NOCASE, logged_at TEXT NOT NULL, action TEXT NOT NULL, ref TEXT, details TEXT)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_audit_log_user ON audit_log(user_email, audit_id)");
            s.execute("CREATE TRIGGER IF NOT EXISTS audit_log_no_update BEFORE UPDATE ON audit_log BEGIN SELECT RAISE(ABORT, 'Audit records cannot be edited'); END");
            s.execute("CREATE TRIGGER IF NOT EXISTS audit_log_no_delete BEFORE DELETE ON audit_log BEGIN SELECT RAISE(ABORT, 'Audit records cannot be deleted'); END");
            s.execute("CREATE INDEX IF NOT EXISTS idx_journal_lines_workbook ON journal_lines(workbook_id, line_order)");
            s.execute("CREATE TABLE IF NOT EXISTS app_metadata (meta_key TEXT PRIMARY KEY, meta_value TEXT)");
        } catch (SQLException e) { throw new IllegalStateException("Unable to initialize Ledgerly SQLite database: " + e.getMessage(), e); }
    }

    String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    void loadUsers() {
        app.replaceUsers(new LinkedHashMap<>());
        try (Connection c = connect(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT email, full_name, password_hash, country, currency_code, currency_symbol, currency_name FROM users ORDER BY full_name")) {
            while (rs.next()) {
                String country = rs.getString("country");
                CurrencyInfo ci = new CurrencyInfo(rs.getString("currency_code"), rs.getString("currency_symbol"), rs.getString("currency_name"));
                User u = new User(rs.getString("full_name"), rs.getString("email"), rs.getString("password_hash"), country, ci);
                app.users().put(u.email.toLowerCase(Locale.ROOT), u);
            }
        } catch (SQLException e) { throw new IllegalStateException("Unable to load accounts from SQLite: " + e.getMessage(), e); }

        if (app.users().isEmpty() && usersFile.isFile()) importLegacyUsers();
        migrateLegacyWorkbooks();
    }

    @SuppressWarnings("unchecked")
    private void importLegacyUsers() {
        try (ObjectInputStream in = new LegacyObjectInputStream(new FileInputStream(usersFile))) {
            Object obj = in.readObject();
            if (obj instanceof Map) {
                Map<String, User> legacy = (Map<String, User>) obj;
                for (User u : legacy.values()) if (u != null && u.email != null) app.users().put(u.email.toLowerCase(Locale.ROOT), u);
                saveUsers();
                System.out.println("Imported " + app.users().size() + " legacy Ledgerly account(s) into SQLite. Original users.dat was kept.");
            }
        } catch (Exception ex) {
            System.err.println("Legacy account import skipped: " + ex.getMessage());
        }
    }

    void saveUsers() {
        String sql = "INSERT INTO users(email, full_name, password_hash, country, currency_code, currency_symbol, currency_name) VALUES(?,?,?,?,?,?,?) ON CONFLICT(email) DO UPDATE SET full_name=excluded.full_name, password_hash=excluded.password_hash, country=excluded.country, currency_code=excluded.currency_code, currency_symbol=excluded.currency_symbol, currency_name=excluded.currency_name";
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement(sql)) {
            for (User u : app.users().values()) {
                p.setString(1, u.email); p.setString(2, u.name); p.setString(3, u.hash); p.setString(4, u.country);
                p.setString(5, u.code); p.setString(6, u.symbol); p.setString(7, u.currencyName); p.addBatch();
            }
            p.executeBatch();
        } catch (SQLException e) { throw new IllegalStateException("Unable to save account information: " + e.getMessage(), e); }
    }

    private File userFolder(String email) { return new File(dataDir, hash(email.trim().toLowerCase(Locale.ROOT)).substring(0, 16)); }

    private void migrateLegacyWorkbooks() {
        for (User u : app.users().values()) {
            File folder = userFolder(u.email);
            File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".dat"));
            if (files == null) continue;
            for (File f : files) {
                TransactionBook book = readLegacyBook(f);
                if (book != null && !workbookExists(book.id)) {
                    saveBookForUser(u.email, book);
                    System.out.println("Imported legacy workbook: " + book.name + " (" + u.email + ")");
                }
            }
        }
    }

    private boolean workbookExists(String id) {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("SELECT 1 FROM workbooks WHERE workbook_id=?")) {
            p.setString(1, id); try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { throw new IllegalStateException("Unable to check workbook: " + e.getMessage(), e); }
    }

    void saveBook(TransactionBook book) {
        if (app.currentUser() == null) throw new IllegalStateException("Sign in before saving a workbook.");
        saveBookForUser(app.currentUser().email, book);
    }

    private void saveBookForUser(String email, TransactionBook book) {
        String upsert = "INSERT INTO workbooks(workbook_id,user_email,workbook_name,created_at,updated_at) VALUES(?,?,?,?,?) ON CONFLICT(workbook_id) DO UPDATE SET workbook_name=excluded.workbook_name, updated_at=excluded.updated_at WHERE workbooks.user_email=excluded.user_email";
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement(upsert)) {
                p.setString(1, book.id); p.setString(2, email); p.setString(3, book.name); p.setString(4, book.createdAt); p.setString(5, book.updatedAt); p.executeUpdate();
            }
            try (PreparedStatement d = c.prepareStatement("DELETE FROM journal_lines WHERE workbook_id=?")) { d.setString(1, book.id); d.executeUpdate(); }
            try (PreparedStatement p = c.prepareStatement("INSERT INTO journal_lines(workbook_id,entry_id,entry_date,account_name,description,account_type,entry_side,amount,adjusting,voided,line_order) VALUES(?,?,?,?,?,?,?,?,?,?,?)")) {
                int order = 0;
                for (BookEntry e : book.entries) {
                    p.setString(1, book.id); p.setString(2, e.entryId); p.setString(3, e.date); p.setString(4, e.account); p.setString(5, e.description);
                    p.setString(6, e.type); p.setString(7, e.entrySide); p.setDouble(8, e.amount); p.setInt(9, e.adjusting ? 1 : 0); p.setInt(10, e.voided ? 1 : 0); p.setInt(11, order++); p.addBatch();
                }
                p.executeBatch();
            }
            c.commit();
        } catch (SQLException e) { throw new IllegalStateException("Unable to save workbook to SQLite: " + e.getMessage(), e); }
    }

    TransactionBook readBook(String id) {
        if (app.currentUser() == null) return null;
        String sql = "SELECT workbook_id,workbook_name,created_at,updated_at FROM workbooks WHERE workbook_id=? AND user_email=?";
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, id); p.setString(2, app.currentUser().email);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return null;
                TransactionBook b = new TransactionBook(rs.getString("workbook_name"));
                b.id = rs.getString("workbook_id"); b.createdAt = rs.getString("created_at"); b.updatedAt = rs.getString("updated_at");
                try (PreparedStatement lines = c.prepareStatement("SELECT entry_id,entry_date,account_name,description,account_type,entry_side,amount,adjusting,voided FROM journal_lines WHERE workbook_id=? ORDER BY line_order")) {
                    lines.setString(1, b.id);
                    try (ResultSet lr = lines.executeQuery()) { while (lr.next()) {
                        BookEntry e = new BookEntry(lr.getString("entry_date"), lr.getString("account_name"), lr.getString("description"), lr.getString("account_type"), lr.getString("entry_side"), lr.getDouble("amount"));
                        e.entryId = lr.getString("entry_id"); e.adjusting = lr.getInt("adjusting") != 0; e.voided = lr.getInt("voided") != 0; b.entries.add(e);
                    }}
                }
                return b;
            }
        } catch (SQLException e) { throw new IllegalStateException("Unable to open workbook from SQLite: " + e.getMessage(), e); }
    }

    private TransactionBook readLegacyBook(File f) {
        try (ObjectInputStream in = new LegacyObjectInputStream(new FileInputStream(f))) { return (TransactionBook) in.readObject(); }
        catch (Exception ex) { System.err.println("Could not import legacy workbook " + f.getName() + ": " + ex.getMessage()); return null; }
    }

    java.util.List<TransactionBook> getBooks() {
        ArrayList<TransactionBook> result = new ArrayList<>();
        if (app.currentUser() == null) return result;
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("SELECT workbook_id FROM workbooks WHERE user_email=? ORDER BY updated_at DESC")) {
            p.setString(1, app.currentUser().email);
            try (ResultSet rs = p.executeQuery()) { while (rs.next()) { TransactionBook b = readBook(rs.getString(1)); if (b != null) result.add(b); } }
            return result;
        } catch (SQLException e) { throw new IllegalStateException("Unable to list workbooks: " + e.getMessage(), e); }
    }

    void deleteBook(String id) {
        if (app.currentUser() == null) return;
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("DELETE FROM workbooks WHERE workbook_id=? AND user_email=?")) {
            p.setString(1, id); p.setString(2, app.currentUser().email); p.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Unable to delete workbook: " + e.getMessage(), e); }
    }

void logAudit(String email, String action, String ref, String details) {
    String who = (email == null || email.trim().isEmpty())
        ? "(unknown)"
        : email.trim().toLowerCase(Locale.ROOT);

    String sql = "INSERT INTO audit_log(user_email,logged_at,action,ref,details) VALUES(?,?,?,?,?)";

    try (Connection c = connect();
         PreparedStatement p = c.prepareStatement(sql)) {

        p.setString(1, who);
        p.setString(2, java.time.LocalDateTime.now().format(AUDIT_STAMP));
        p.setString(3, action);
        p.setString(4, ref == null ? "" : ref);
        p.setString(5, details == null ? "" : details);

        p.executeUpdate();

    } catch (SQLException e) {
        System.err.println("Audit log write failed: " + e.getMessage());
    }
    }
    void audit(String action, String ref, String details) {
    if (app.currentUser() != null) {
        logAudit(app.currentUser().email, action, ref, details);
    }
    }
    java.util.List<AuditRecord> getAuditLog(String email) {
    ArrayList<AuditRecord> result = new ArrayList<>();
    if (email == null) return result;
    String sql = "SELECT logged_at,user_email,action,ref,details FROM audit_log WHERE user_email=? ORDER BY audit_id DESC";

    try (Connection c = connect();
         PreparedStatement p = c.prepareStatement(sql)) {
        p.setString(1, email.trim().toLowerCase(Locale.ROOT));

        try (ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                result.add(new AuditRecord(
                    rs.getString(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getString(5)
                ));
            }
        }
    } catch (SQLException e) {
        throw new IllegalStateException(
            "Unable to load audit log: " + e.getMessage(), e
        );
    }
    return result;
    }

    void saveSession(String email) {
        try { java.nio.file.Files.write(sessionFile.toPath(), email.getBytes(StandardCharsets.UTF_8)); }
        catch (Exception ignored) {}
    }
    void clearSession() { if (sessionFile.exists()) sessionFile.delete(); }
    String readSession() {
        try { if (!sessionFile.exists()) return null; return new String(java.nio.file.Files.readAllBytes(sessionFile.toPath()), StandardCharsets.UTF_8).trim(); }
        catch (Exception ex) { return null; }
    }
}
