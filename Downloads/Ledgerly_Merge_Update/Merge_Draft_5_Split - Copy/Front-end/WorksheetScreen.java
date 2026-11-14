import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;

/** 12-Column Worksheet tab with CSV export, built read-only from the journal entries. */
class WorksheetScreen {
    private final LedgerlyAccounting app;
    private static final Color INK = LedgerlyAccounting.INK;

    private static final Map<String, LedgerlyColumnar> SHEETS = new HashMap<>();

    WorksheetScreen(LedgerlyAccounting app) { this.app = app; }

    private LedgerlyColumnar currentSheet() {
        String key = app.current.email + "|" + (app.activeBook == null ? "none" : app.activeBook.id);
        LedgerlyColumnar sheet = SHEETS.get(key);
        if (sheet == null) {
            sheet = new LedgerlyColumnar();
            sheet.setReadOnly(true);
            SHEETS.put(key, sheet);
        }
        sheet.model.clear();
        loadBookIntoColumnar(sheet);
        sheet.scroll.setColumnHeaderView(sheet.header);
        return sheet;
    }

    void exportWorksheetToCSV(LedgerlyColumnar sheet) {
        if (app.activeBook == null || sheet.model.empty()) {
            app.error("No worksheet data available to export.");
            return;
        }
        java.util.List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{
            "#", "Account Name", "Type",
            "Trial Balance Dr", "Trial Balance Cr",
            "Adjustments Dr", "Adjustments Cr",
            "Adjusted Trial Balance Dr", "Adjusted Trial Balance Cr",
            "Income Statement Dr", "Income Statement Cr",
            "Owner's Equity Dr", "Owner's Equity Cr",
            "Balance Sheet Dr", "Balance Sheet Cr"
        });

        WorksheetBackend.WorksheetModel model = sheet.model;
        for (int r = 0; r < model.getRowCount(); r++) {
            String accName = String.valueOf(model.getValueAt(r, 1));
            boolean isFooter = r >= model.rows;
            if (!isFooter && (accName == null || accName.trim().isEmpty())) continue;

            String[] csvRow = new String[model.getColumnCount()];
            for (int c = 0; c < model.getColumnCount(); c++) {
                Object val = model.getValueAt(r, c);
                if (val == null) {
                    csvRow[c] = "";
                } else if (val instanceof Double) {
                    double d = (Double) val;
                    csvRow[c] = Math.abs(d) < 0.005 ? "" : String.format(Locale.ROOT, "%.2f", d);
                } else {
                    csvRow[c] = val.toString();
                }
            }
            rows.add(csvRow);
        }

        String safeName = app.activeBook.name.replaceAll("[^a-zA-Z0-9_-]+", "_");
        CsvExporter.export(app, "Export 12-Column Worksheet to CSV", safeName + "_12Column_Worksheet.csv", rows);
    }

    JPanel build() {
        LedgerlyColumnar sheet = currentSheet();

        JPanel p = app.card();
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(Color.WHITE);
        head.add(app.label("12-Column Worksheet · Read-only (built from your Journal entries)", 13, true, INK), BorderLayout.WEST);
        head.add(app.button("Export Worksheet CSV", () -> exportWorksheetToCSV(sheet), false), BorderLayout.EAST);
        head.setBorder(new EmptyBorder(0, 0, 4, 0));

        p.add(head, BorderLayout.NORTH);
        p.add(sheet.getContentPane(), BorderLayout.CENTER);
        return p;
    }

    void loadBookIntoColumnar(LedgerlyColumnar sheet) {
        if (app.activeBook == null) return;
        Map<String, double[]> totals = new LinkedHashMap<>();
        Map<String, String> kinds = new HashMap<>();
        for (BookEntry e : app.activeBook.entries) {
            if (e.voided) continue;
            double[] v = totals.computeIfAbsent(e.account, k -> new double[4]);
            int at = e.adjusting ? 2 : 0;
            if (e.entrySide.equalsIgnoreCase("Debit")) v[at] += e.amount; else v[at + 1] += e.amount;
            kinds.put(e.account, e.type);
        }
        int r = 0;
        for (Map.Entry<String, double[]> t : totals.entrySet()) {
            String name = t.getKey();
            if (name == null || name.trim().isEmpty()) continue;
            double net = t.getValue()[0] - t.getValue()[1];
            double adj = t.getValue()[2] - t.getValue()[3];
            sheet.model.setValueAt(name, r, 1);
            sheet.model.setValueAt(worksheetTypeFor(kinds.get(name), name), r, 2);
            if (net > 0.004) sheet.model.setValueAt(String.format(Locale.ROOT, "%.2f", net), r, WorksheetBackend.FIRST);
            else if (net < -0.004) sheet.model.setValueAt(String.format(Locale.ROOT, "%.2f", -net), r, WorksheetBackend.FIRST + 1);
            if (adj > 0.004) sheet.model.setValueAt(String.format(Locale.ROOT, "%.2f", adj), r, WorksheetBackend.FIRST + 2);
            else if (adj < -0.004) sheet.model.setValueAt(String.format(Locale.ROOT, "%.2f", -adj), r, WorksheetBackend.FIRST + 3);
            r++;
        }
    }

    WorksheetBackend.AccountType worksheetTypeFor(String category, String accountName) {
        String c = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        switch (c) {
            case "assets": return WorksheetBackend.AccountType.ASSET;
            case "liabilities": return WorksheetBackend.AccountType.LIABILITY;
            case "revenue": return WorksheetBackend.AccountType.REVENUE;
            case "expenses": return WorksheetBackend.AccountType.EXPENSE;
            case "equity":
                return accountName != null && accountName.toLowerCase(Locale.ROOT).contains("draw")
                        ? WorksheetBackend.AccountType.DRAWINGS : WorksheetBackend.AccountType.CAPITAL;
            default: return WorksheetBackend.AccountType.NONE;
        }
    }
}
