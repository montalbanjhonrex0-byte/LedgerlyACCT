import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Saving and loading: user accounts (users.dat), each user's workbook files, and the password hash. */
class DataStore {
    private final LedgerlyAccounting app;
    final File dataDir = new File(System.getProperty("user.home"), "LedgerlyData");
    final File usersFile = new File(dataDir, "users.dat");

    DataStore(LedgerlyAccounting app) {
        this.app = app;
        if (!dataDir.exists()) dataDir.mkdirs();
    }

    String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
    @SuppressWarnings("unchecked")
    void loadUsers() {
        if (!usersFile.exists()) return;
        try (ObjectInputStream in = new LegacyObjectInputStream(new FileInputStream(usersFile))) {
            Object obj = in.readObject();
            if (obj instanceof Map) app.users = (Map<String, User>) obj;
        } catch (Exception ex) {
            app.users = new LinkedHashMap<>();
        }
    }
    void saveUsers() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(usersFile))) {
            out.writeObject(app.users);
        } catch (Exception ex) { app.error("Unable to save account information: " + ex.getMessage()); }
    }
    File userFolder() {
        File f = new File(dataDir, hash(app.current.email).substring(0, 16));
        if (!f.exists()) f.mkdirs();
        return f;
    }
    File bookFile(String id) { return new File(userFolder(), id + ".dat"); }
    void saveBook(TransactionBook book) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(bookFile(book.id)))) {
            out.writeObject(book);
        } catch (Exception ex) { app.error("Unable to save transaction: " + ex.getMessage()); }
    }
    TransactionBook readBook(File f) {
        try (ObjectInputStream in = new LegacyObjectInputStream(new FileInputStream(f))) {
            return (TransactionBook) in.readObject();
        } catch (Exception ex) { return null; }
    }
    java.util.List<TransactionBook> getBooks() {
        ArrayList<TransactionBook> result = new ArrayList<>();
        File[] files = userFolder().listFiles((dir, name) -> name.endsWith(".dat"));
        if (files != null) {
            for (File f : files) {
                TransactionBook b = readBook(f);
                if (b != null) result.add(b);
            }
        }
        result.sort((a,b) -> b.updatedAt.compareTo(a.updatedAt));
        return result;
    }
}
