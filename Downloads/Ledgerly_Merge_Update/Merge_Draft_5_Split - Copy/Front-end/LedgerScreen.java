import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;

/** Ledger tab with CSV export. */
class LedgerScreen {
    private final LedgerlyAccounting app;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;
    private static final Color LINE = LedgerlyAccounting.LINE;

    LedgerScreen(LedgerlyAccounting app) { this.app = app; }

    private Map<String, java.util.List<BookEntry>> groupedActiveRegularEntries() {
        Map<String, java.util.List<BookEntry>> accountMap = new LinkedHashMap<>();
        if (app.activeBook != null) {
            for (BookEntry e : app.activeBook.entries) {
                if (e.voided || e.adjusting) continue;
                accountMap.computeIfAbsent(e.account, k -> new ArrayList<>()).add(e);
            }
        }
        return accountMap;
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
        JPanel containerPanel = new JPanel();
        containerPanel.setLayout(new BoxLayout(containerPanel, BoxLayout.Y_AXIS));
        containerPanel.setBackground(Color.WHITE);
        Map<String, java.util.List<BookEntry>> accountMap = groupedActiveRegularEntries();

        if (accountMap.isEmpty()) {
            JPanel empty = app.card();
            empty.add(app.label("No ledger accounts or entries found yet.", 13, false, MUTED), BorderLayout.CENTER);
            containerPanel.add(empty);
        } else {
            for (Map.Entry<String, java.util.List<BookEntry>> group : accountMap.entrySet()) {
                String accountName = group.getKey();
                java.util.List<BookEntry> accEntries = group.getValue();
                String category = accEntries.isEmpty() ? "" : accEntries.get(0).type;
                JPanel accCard = new JPanel(new BorderLayout(0, 8));
                accCard.setBackground(Color.WHITE);
                accCard.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(12, 12, 12, 12)));
                accCard.add(app.label("Account: " + accountName + " (" + category + ")", 13, true, INK), BorderLayout.NORTH);
                DefaultTableModel m = app.model("Date", "Description", "Debit", "Credit");
                double totalDebit = 0, totalCredit = 0;
                for (BookEntry e : accEntries) {
                    if (e.entrySide.equalsIgnoreCase("Debit")) totalDebit += e.amount; else totalCredit += e.amount;
                    m.addRow(new Object[]{e.date, e.description,
                        e.entrySide.equalsIgnoreCase("Debit") ? app.current.symbol + app.fmt.format(e.amount) : "—",
                        e.entrySide.equalsIgnoreCase("Credit") ? app.current.symbol + app.fmt.format(e.amount) : "—"});
                }
                m.addRow(new Object[]{"", "TOTAL", app.current.symbol + app.fmt.format(totalDebit), app.current.symbol + app.fmt.format(totalCredit)});
                double net = totalDebit - totalCredit;
                m.addRow(new Object[]{"", "BALANCE (" + (net >= 0 ? "Debit" : "Credit") + ")",
                    net >= 0 ? app.current.symbol + app.fmt.format(Math.abs(net)) : "—",
                    net < 0 ? app.current.symbol + app.fmt.format(Math.abs(net)) : "—"});
                JScrollPane scroll = new JScrollPane(app.table(m));
                scroll.setPreferredSize(new Dimension(850, 150));
                accCard.add(scroll, BorderLayout.CENTER);
                containerPanel.add(accCard);
                containerPanel.add(Box.createVerticalStrut(12));
            }
        }
        JScrollPane mainScroll = new JScrollPane(containerPanel);
        mainScroll.setBorder(null);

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
