import javax.swing.*;
import java.awt.*;
import java.util.*;

class LedgerScreen {
    private final LedgerlyAccounting app;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;

    LedgerScreen(LedgerlyAccounting app) { this.app = app; }

    private Map<String, java.util.List<BookEntry>> groupedActiveRegularEntries() {
        Map<String, java.util.List<BookEntry>> accountMap = new LinkedHashMap<>();
        if (app.activeBook != null) {
            for (BookEntry e : app.activeBook.entries) {
                if (e.voided || e.adjusting) continue;
                accountMap.computeIfAbsent(e.account, k -> new ArrayList<>()).add(e);
            }
        }
        return inAccountOrder(accountMap);
    }

    /** Orders the accounts Assets, Liability, Equity (Capital, then Drawings), Revenue, Expenses; others last. Ties keep their order. */
    static Map<String, java.util.List<BookEntry>> inAccountOrder(Map<String, java.util.List<BookEntry>> accounts) {
        java.util.List<Map.Entry<String, java.util.List<BookEntry>>> list = new ArrayList<>(accounts.entrySet());
        list.sort(Comparator.comparingInt(en -> {
            java.util.List<BookEntry> es = en.getValue();
            WorksheetBackend.AccountType t = WorksheetBackend.AccountType.fromCategory(
                    es.isEmpty() ? null : es.get(0).type, en.getKey());
            return t == WorksheetBackend.AccountType.NONE ? 99 : t.ordinal();
        }));
        Map<String, java.util.List<BookEntry>> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, java.util.List<BookEntry>> en : list) sorted.put(en.getKey(), en.getValue());
        return sorted;
    }

    void exportLedgerToCSV() {
        Map<String, java.util.List<BookEntry>> accountMap = groupedActiveRegularEntries();
        if (app.activeBook == null || accountMap.isEmpty()) {
            app.error("No active ledger entries available to export.");
            return;
        }
        java.util.List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Account Title", "Category", "Date", "Description", "Debit", "Credit", "Balance Side", "Balance Amount"});

        for (Map.Entry<String, java.util.List<BookEntry>> group : accountMap.entrySet()) {
            String accountName = group.getKey();
            java.util.List<BookEntry> accEntries = group.getValue();
            String category = accEntries.isEmpty() ? "" : accEntries.get(0).type;
            double totalDebit = 0.0, totalCredit = 0.0;

            for (BookEntry e : accEntries) {
                boolean isDr = e.entrySide.equalsIgnoreCase("Debit");
                if (isDr) totalDebit += e.amount;
                else totalCredit += e.amount;
                rows.add(new String[]{
                    accountName,
                    category,
                    e.date != null ? e.date : "",
                    e.description != null ? e.description : "",
                    isDr ? String.format(Locale.ROOT, "%.2f", e.amount) : "",
                    !isDr ? String.format(Locale.ROOT, "%.2f", e.amount) : "",
                    "",
                    ""
                });
            }
            double net = totalDebit - totalCredit;
            rows.add(new String[]{
                accountName,
                category,
                "",
                "ACCOUNT TOTAL / BALANCE",
                String.format(Locale.ROOT, "%.2f", totalDebit),
                String.format(Locale.ROOT, "%.2f", totalCredit),
                net >= 0 ? "Debit" : "Credit",
                String.format(Locale.ROOT, "%.2f", Math.abs(net))
            });
        }

        String safeName = app.activeBook.name.replaceAll("[^a-zA-Z0-9_-]+", "_");
        CsvExporter.export(app, "Export Ledger to CSV", safeName + "_Ledger.csv", rows);
    }

    JPanel build() {
        JPanel containerPanel = LedgerSection.createPage();
        Map<String, java.util.List<BookEntry>> accountMap = groupedActiveRegularEntries();

        if (accountMap.isEmpty()) {
            JPanel empty = app.card();
            empty.add(app.label("No ledger accounts or entries found yet.", 13, false, MUTED), BorderLayout.CENTER);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            containerPanel.add(empty);
        } else {
            boolean first = true;
            for (Map.Entry<String, java.util.List<BookEntry>> group : accountMap.entrySet()) {
                String accountName = group.getKey();
                java.util.List<BookEntry> accEntries = group.getValue();
                java.util.List<Object[]> rows = new ArrayList<>();
                for (BookEntry e : accEntries) {
                    boolean isDr = e.entrySide.equalsIgnoreCase("Debit");
                    java.math.BigDecimal amt = java.math.BigDecimal.valueOf(e.amount);
                    rows.add(new Object[]{e.date, e.description,
                        isDr ? amt : java.math.BigDecimal.ZERO,
                        isDr ? java.math.BigDecimal.ZERO : amt});
                }
                if (!first) containerPanel.add(LedgerSection.gap());
                containerPanel.add(LedgerSection.create("Account: " + accountName, rows, app.current.symbol));
                first = false;
            }
        }
        JScrollPane mainScroll = new JScrollPane(containerPanel);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        mainScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        mainScroll.getViewport().setBackground(Color.WHITE);

        JPanel p = app.card();
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(Color.WHITE);
        head.add(app.label("Ledger Accounts (Totals and Balance Layout)", 14, true, INK), BorderLayout.WEST);
        head.add(app.button("Export Ledger CSV", this::exportLedgerToCSV, false), BorderLayout.EAST);

        p.add(head, BorderLayout.NORTH);
        p.add(mainScroll, BorderLayout.CENTER);
        return p;
    }
}
