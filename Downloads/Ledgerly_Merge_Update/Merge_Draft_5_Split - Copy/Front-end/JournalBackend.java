import java.util.*;

// ===== START MERGED CODE (NEW ADDITION): Journal back-end (Tasks 1 to 4) =====
/** Connects the app to the Journal back-end: the journal rules/ID numbers and the local web routes. */
class JournalBackend {
    private final LedgerlyAccounting app;
    final JournalService service = new JournalService();   // Journal back-end (Tasks 2, 3, 4)
    JournalApiServer api;                                  // Journal back-end routes (Task 1)
    int apiPort = -1;
    String syncedFor = "";                                 // which user's saved entries are already loaded

    JournalBackend(LedgerlyAccounting app) { this.app = app; }

    /** Starts the journal routes (/api/journal, /api/accounts) on this computer only. */
    void start() {
        api = new JournalApiServer(service, em -> app.users.containsKey(em));
        try {
            apiPort = api.start(8765);
        } catch (Exception busy) {
            try { apiPort = api.start(0); }            // port 8765 is used, pick any free port
            catch (Exception failed) {
                apiPort = -1;
                System.err.println("Journal API could not start: " + failed.getMessage());
                return;
            }
        }
        System.out.println("Journal API running at http://localhost:" + apiPort + "/api/journal");
    }

    /** Loads the logged-in user's saved journal entries into the back-end (once per user), so JE numbers continue. */
    void sync() {
        if (app.current == null) return;
        String email = app.current.email.trim().toLowerCase(Locale.ROOT);
        if (email.equals(syncedFor)) return;
        java.util.List<TransactionBook> books = app.store.getBooks();
        for (int b = books.size() - 1; b >= 0; b--) {                 // oldest workbook first
            java.util.List<BookEntry> list = books.get(b).entries;
            int i = 0;
            while (i < list.size()) {
                BookEntry first = list.get(i);
                int j = i + 1;
                if (first.entryId != null) {
                    while (j < list.size() && first.entryId.equals(list.get(j).entryId)) j++;
                    JournalEntry saved = new JournalEntry(first.entryId, first.date, first.description);
                    saved.entryType = first.adjusting ? JournalEntry.ADJUSTED : JournalEntry.REGULAR;   // MERGED CODE (NEW ADDITION)
                    saved.voided = first.voided;                                                          // MERGED CODE (NEW ADDITION)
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
// ===== END MERGED CODE (NEW ADDITION) =====
