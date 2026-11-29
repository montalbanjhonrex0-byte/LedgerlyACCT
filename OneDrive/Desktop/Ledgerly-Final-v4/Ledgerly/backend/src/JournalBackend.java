import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

class JournalBackend {
    private final Predicate<String> userExists;
    private final Supplier<User> currentUser;
    private final Supplier<List<TransactionBook>> books;
    final JournalService service = new JournalService();
    JournalApiServer api;
    int apiPort = -1;
    String syncedFor = "";

    JournalBackend(Predicate<String> userExists, Supplier<User> currentUser, Supplier<List<TransactionBook>> books) {
        this.userExists = userExists;
        this.currentUser = currentUser;
        this.books = books;
    }

    void start() {
        api = new JournalApiServer(service, userExists);
        try {
            apiPort = api.start(8765);
        } catch (Exception busy) {
            try { apiPort = api.start(0); }
            catch (Exception failed) {
                apiPort = -1;
                System.err.println("Journal API could not start: " + failed.getMessage());
                return;
            }
        }
        System.out.println("Journal API running at http://localhost:" + apiPort + "/api/journal");
    }

    void sync() {
        User user = currentUser.get();
        if (user == null) return;
        String email = user.email.trim().toLowerCase(Locale.ROOT);
        if (email.equals(syncedFor)) return;
        List<TransactionBook> all = books.get();
        for (int b = all.size() - 1; b >= 0; b--) {
            List<BookEntry> list = all.get(b).entries;
            int i = 0;
            while (i < list.size()) {
                BookEntry first = list.get(i);
                int j = i + 1;
                if (first.entryId != null) {
                    while (j < list.size() && first.entryId.equals(list.get(j).entryId)) j++;
                    JournalEntry saved = new JournalEntry(first.entryId, first.date, first.description);
                    saved.entryType = first.adjusting ? JournalEntry.ADJUSTED : JournalEntry.REGULAR;
                    saved.voided = first.voided;
                    for (int k = i; k < j; k++) {
                        BookEntry e = list.get(k);
                        saved.addLine(e.account, e.type, e.entrySide, e.amount);
                    }
                    service.importSaved(email, saved);
                }
                i = j;
            }
        }
        syncedFor = email;
    }
}
