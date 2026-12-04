import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;

class JournalScreen {
    private final LedgerlyAccounting app;
    private static final Color GREEN = LedgerlyAccounting.GREEN;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;

    JournalScreen(LedgerlyAccounting app) { this.app = app; }

    java.util.List<java.util.List<BookEntry>> journalGroups(TransactionBook book) {
        java.util.List<java.util.List<BookEntry>> groups = new ArrayList<>();
        if (book == null) return groups;
        java.util.List<BookEntry> list = book.entries;
        int i = 0;
        while (i < list.size()) {
            BookEntry first = list.get(i);
            int j = i + 1;
            if (first.entryId != null) {
                while (j < list.size() && first.entryId.equals(list.get(j).entryId)) j++;
            } else if (j < list.size()) {
                BookEntry next = list.get(j);
                if (next.entryId == null
                        && Objects.equals(first.date, next.date)
                        && Objects.equals(first.description, next.description)
                        && !first.entrySide.equalsIgnoreCase(next.entrySide)) j++;
            }
            groups.add(new ArrayList<>(list.subList(i, j)));
            i = j;
        }
        return groups;
    }

    JPanel build() {
        JPanel p = app.card();
        p.setOpaque(true);
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 228, 226), 1),
            new EmptyBorder(10, 14, 10, 14)
        ));

        final java.util.List<java.util.List<BookEntry>> groups = journalGroups(app.activeBook);
        final ArrayList<Integer> rowGroup = new ArrayList<>();

        int activeCount = 0;
        int voidCount = 0;
        double totalDebit = 0.0;
        double totalCredit = 0.0;

        for (java.util.List<BookEntry> g : groups) {
            if (!g.isEmpty() && g.get(0).voided) {
                voidCount++;
            } else {
                activeCount++;
                for (BookEntry e : g) {
                    if (e.voided) continue;
                    if ("Debit".equalsIgnoreCase(e.entrySide)) totalDebit += e.amount;
                    else if ("Credit".equalsIgnoreCase(e.entrySide)) totalCredit += e.amount;
                }
            }
        }

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(0, 0, 10, 0));

        JPanel titleCluster = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        titleCluster.setOpaque(false);
        String bookName = app.activeBook == null ? "No transaction selected" : app.activeBook.name;
        titleCluster.add(app.label("Workbook: " + bookName, 13, true, INK));

        JLabel countBadge = new JLabel("  " + activeCount + " Active" + (voidCount > 0 ? "  •  " + voidCount + " Void" : "") + "  ");
        countBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        countBadge.setForeground(GREEN);
        countBadge.setBackground(CREAM);
        countBadge.setOpaque(true);
        countBadge.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 215, 210), 1),
            new EmptyBorder(2, 5, 2, 5)
        ));
        titleCluster.add(countBadge);
        top.add(titleCluster, BorderLayout.WEST);

        JPanel journalButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        journalButtons.setOpaque(false);
        top.add(journalButtons, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);

        DefaultTableModel m = app.model("DATE", "TYPE", "PARTICULARS", "DEBIT", "CREDIT", "STATUS");

        for (int g = 0; g < groups.size(); g++) {
            java.util.List<BookEntry> group = groups.get(g);
            ArrayList<BookEntry> debits = new ArrayList<>(), credits = new ArrayList<>();
            for (BookEntry e : group) {
                if (e.entrySide.equalsIgnoreCase("Debit")) debits.add(e); else credits.add(e);
            }
            boolean dateShown = false;
            for (BookEntry e : debits) {
                String fullDate = e.date != null ? e.date : "";
                m.addRow(new Object[]{dateShown ? "" : fullDate, dateShown ? "" : (e.adjusting ? "Adjusted" : "Regular"), e.account, app.current.symbol + app.fmt.format(e.amount), "", dateShown ? "" : (e.voided ? "VOID" : "POSTED")});
                rowGroup.add(g); dateShown = true;
            }
            for (BookEntry e : credits) {
                String fullDate = e.date != null ? e.date : "";
                m.addRow(new Object[]{dateShown ? "" : fullDate, dateShown ? "" : (e.adjusting ? "Adjusted" : "Regular"), "      " + e.account, "", app.current.symbol + app.fmt.format(e.amount), dateShown ? "" : (e.voided ? "VOID" : "POSTED")});
                rowGroup.add(g); dateShown = true;
            }
            String desc = group.get(0).description;
            if (desc != null && !desc.isEmpty()) {
                m.addRow(new Object[]{"", "", "# " + desc, "", "", ""});
                rowGroup.add(g);
            }
        }
        if (m.getRowCount() == 0) { m.addRow(new Object[]{"", "", "No entries yet", "", "", ""}); rowGroup.add(-1); }

        JTable t = app.table(m);
        t.setRowSorter(null);
        t.setRowHeight(26);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(235, 238, 236));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(214, 236, 228));
        t.setSelectionForeground(INK);

        t.getTableHeader().setPreferredSize(new Dimension(t.getTableHeader().getWidth(), 34));
        t.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setOpaque(true);
                lbl.setBackground(GREEN);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
                if (column == 2 || column == 0 || column == 1 || column == 5) {
                    lbl.setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                }
                lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, column < 5 ? 1 : 0, new Color(255, 255, 255, 45)),
                    new EmptyBorder(0, 8, 0, 8)
                ));
                return lbl;
            }
        };
        for (int c = 0; c < t.getColumnCount(); c++) {
            t.getColumnModel().getColumn(c).setHeaderRenderer(headerRenderer);
        }

        t.getColumnModel().getColumn(0).setMaxWidth(130);
        t.getColumnModel().getColumn(1).setMaxWidth(95);
        t.getColumnModel().getColumn(3).setMaxWidth(150);
        t.getColumnModel().getColumn(4).setMaxWidth(150);
        t.getColumnModel().getColumn(5).setMaxWidth(95);

        DefaultTableCellRenderer journalRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, sel, focus, row, col);
                l.setOpaque(true);
                l.setBorder(new EmptyBorder(0, 8, 0, 8));

                boolean isEmptyState = row < rowGroup.size() && rowGroup.get(row) == -1;
                boolean note = col == 2 && value != null && value.toString().trim().startsWith("#");
                boolean isVoid = row < rowGroup.size() && rowGroup.get(row) >= 0 && groups.get(rowGroup.get(row)).get(0).voided;

                if (col == 0 || col == 1) {
                    l.setHorizontalAlignment(SwingConstants.CENTER);
                } else if (col == 2) {
                    l.setHorizontalAlignment(SwingConstants.LEFT);
                } else if (col == 3 || col == 4) {
                    l.setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    l.setHorizontalAlignment(SwingConstants.CENTER);
                }

                Font f = new Font("SansSerif", note ? Font.ITALIC : Font.PLAIN, 12);
                Color fg = note ? MUTED : INK;

                if (isEmptyState) {
                    f = new Font("SansSerif", Font.ITALIC, 12);
                    fg = MUTED;
                } else {
                    if (col == 1 && "Adjusted".equals(value)) {
                        f = new Font("SansSerif", Font.BOLD, 11);
                        fg = new Color(180, 100, 0);
                    }
                    if (col == 3 || col == 4) {
                        f = new Font("SansSerif", Font.BOLD, 12);
                    }
                    if (isVoid && col != 5) {
                        Map<java.awt.font.TextAttribute, Object> attr = new HashMap<>();
                        attr.put(java.awt.font.TextAttribute.STRIKETHROUGH, java.awt.font.TextAttribute.STRIKETHROUGH_ON);
                        f = f.deriveFont(attr);
                        fg = new Color(175, 75, 75);
                    }
                }

                l.setFont(f);
                if (sel && !isEmptyState) {
                    if (isVoid) {
                        l.setBackground(new Color(250, 218, 218));
                        l.setForeground(new Color(150, 40, 40));
                    } else {
                        l.setBackground(new Color(214, 236, 228));
                        l.setForeground(GREEN);
                    }
                } else {
                    int gIndex = (row < rowGroup.size()) ? rowGroup.get(row) : -1;
                    if (isVoid) {
                        l.setBackground(new Color(254, 242, 242));
                    } else if (gIndex >= 0 && gIndex % 2 == 1) {
                        l.setBackground(new Color(248, 250, 248));
                    } else {
                        l.setBackground(Color.WHITE);
                    }
                    l.setForeground(fg);
                }
                return l;
            }
        };

        for (int c = 0; c < t.getColumnCount(); c++) {
            if (c == 5) {
                t.getColumnModel().getColumn(c).setCellRenderer(new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                        JPanel cellWrapper = new JPanel(new GridBagLayout());
                        cellWrapper.setOpaque(true);
                        boolean isVoid = row < rowGroup.size() && rowGroup.get(row) >= 0 && groups.get(rowGroup.get(row)).get(0).voided;
                        boolean isEmptyState = row < rowGroup.size() && rowGroup.get(row) == -1;

                        int gIndex = (row < rowGroup.size()) ? rowGroup.get(row) : -1;
                        if (sel && !isEmptyState) {
                            cellWrapper.setBackground(isVoid ? new Color(250, 218, 218) : new Color(214, 236, 228));
                        } else {
                            if (isVoid) cellWrapper.setBackground(new Color(254, 242, 242));
                            else if (gIndex >= 0 && gIndex % 2 == 1) cellWrapper.setBackground(new Color(248, 250, 248));
                            else cellWrapper.setBackground(Color.WHITE);
                        }

                        String statusText = value != null ? value.toString() : "";
                        if (!statusText.isEmpty() && !isEmptyState) {
                            JLabel badge = new JLabel(statusText, SwingConstants.CENTER);
                            badge.setFont(new Font("SansSerif", Font.BOLD, 10));
                            badge.setOpaque(true);
                            if ("VOID".equals(statusText)) {
                                badge.setForeground(new Color(175, 45, 45));
                                badge.setBackground(new Color(252, 226, 226));
                                badge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                            } else if ("Posted".equals(statusText)) {
                                badge.setForeground(new Color(20, 100, 70));
                                badge.setBackground(new Color(218, 242, 230));
                                badge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                            } else {
                                badge.setForeground(MUTED);
                            }
                            cellWrapper.add(badge);
                        } else {
                            JLabel blank = new JLabel(statusText);
                            blank.setFont(new Font("SansSerif", Font.PLAIN, 12));
                            cellWrapper.add(blank);
                        }
                        return cellWrapper;
                    }
                });
            } else {
                t.getColumnModel().getColumn(c).setCellRenderer(journalRenderer);
            }
        }

        final boolean[] busy = {false};
        t.getSelectionModel().addListSelectionListener(ev -> {
            if (busy[0] || ev.getValueIsAdjusting()) return;
            int row = t.getSelectedRow();
            if (row < 0 || row >= rowGroup.size() || rowGroup.get(row) < 0) return;
            int g = rowGroup.get(row), from = row, to = row;
            while (from > 0 && rowGroup.get(from - 1) == g) from--;
            while (to < rowGroup.size() - 1 && rowGroup.get(to + 1) == g) to++;
            busy[0] = true;
            t.setRowSelectionInterval(from, to);
            busy[0] = false;
        });

        Runnable voidSelected = () -> {
            int row = t.getSelectedRow();
            if (app.activeBook == null || row < 0 || row >= rowGroup.size() || rowGroup.get(row) < 0) {
                app.error("Click an entry in the journal first, then press Void Entry.");
                return;
            }
            voidJournalEntry(groups.get(rowGroup.get(row)));
        };

        journalButtons.add(app.button("Export CSV", this::exportJournalToCSV, false));
        journalButtons.add(app.dangerButton("Void Entry", voidSelected));
        journalButtons.add(app.button("+ Add Entry", this::addEntry, true));

        t.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DELETE) voidSelected.run();
            }
        });

        JScrollPane scrollPane = new JScrollPane(t);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(210, 215, 212), 1));
        p.add(scrollPane, BorderLayout.CENTER);

        JPanel bottomWrap = new JPanel(new BorderLayout(0, 8));
        bottomWrap.setOpaque(false);
        bottomWrap.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel totalsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 8));
        totalsBar.setBackground(new Color(245, 248, 244));
        totalsBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(205, 218, 210), 1),
            new EmptyBorder(4, 14, 4, 14)
        ));

        String sym = app.current != null ? app.current.symbol : "₱";
        JLabel drLabel = new JLabel("Total Debit: " + sym + app.fmt.format(totalDebit));
        drLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        drLabel.setForeground(INK);

        JLabel crLabel = new JLabel("Total Credit: " + sym + app.fmt.format(totalCredit));
        crLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        crLabel.setForeground(INK);

        double diff = Math.abs(totalDebit - totalCredit);
        boolean isBalanced = diff < 0.005;
        JLabel balLabel = new JLabel(isBalanced
                ? "Balanced (Debit = Credit)"
                : "Unbalanced (Difference: " + sym + app.fmt.format(diff) + ")");
        balLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        Color balColor = isBalanced ? new Color(20, 120, 75) : new Color(185, 35, 35);
        balLabel.setForeground(balColor);
        balLabel.setIcon(isBalanced ? Symbols.check(14, balColor) : Symbols.warning(15, balColor));
        balLabel.setIconTextGap(6);

        totalsBar.add(drLabel);
        totalsBar.add(new JLabel("  |  "));
        totalsBar.add(crLabel);
        totalsBar.add(new JLabel("  |  "));
        totalsBar.add(balLabel);

        bottomWrap.add(totalsBar, BorderLayout.NORTH);
        bottomWrap.add(app.label("Tip: Click any row of an entry to select the full block, then press Void Entry (or Delete key).", 11, false, MUTED), BorderLayout.SOUTH);
        p.add(bottomWrap, BorderLayout.SOUTH);
        return p;
    }

    void exportJournalToCSV() {
        if (app.activeBook == null || app.activeBook.entries.isEmpty()) {
            app.error("No journal entries available in the current workbook to export.");
            return;
        }
        java.util.List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Date", "Entry Type", "Account Title", "Category", "Description", "Debit", "Credit", "Status"});

        double totalDr = 0.0, totalCr = 0.0;
        for (BookEntry e : app.activeBook.entries) {
            boolean isDr = "Debit".equalsIgnoreCase(e.entrySide);
            if (!e.voided) {
                if (isDr) totalDr += e.amount;
                else totalCr += e.amount;
            }
            rows.add(new String[]{
                e.date != null ? e.date : "",
                e.adjusting ? "Adjusted" : "Regular",
                e.account != null ? e.account : "",
                e.type != null ? e.type : "",
                e.description != null ? e.description : "",
                isDr ? String.format(Locale.ROOT, "%.2f", e.amount) : "",
                !isDr ? String.format(Locale.ROOT, "%.2f", e.amount) : "",
                e.voided ? "VOID" : "Posted"
            });
        }
        rows.add(new String[]{"", "", "", "", "TOTAL (Active Entries)",
            String.format(Locale.ROOT, "%.2f", totalDr),
            String.format(Locale.ROOT, "%.2f", totalCr),
            Math.abs(totalDr - totalCr) < 0.005 ? "Balanced" : "Unbalanced"
        });

        String safeName = app.activeBook.name.replaceAll("[^a-zA-Z0-9_-]+", "_");
        CsvExporter.export(app, "Export Journal to CSV", safeName + "_Journal.csv", rows);
    }

    void voidJournalEntry(java.util.List<BookEntry> group) {
        if (app.activeBook == null || group == null || group.isEmpty()) return;
        if (group.get(0).voided) {
            app.error("This entry is already void.");
            return;
    }
    StringBuilder names = new StringBuilder();
        for (BookEntry e : group) {
          if (names.length() > 0) names.append(" / ");
            names.append(e.account); }

    JTextField reason = app.field();
    Object[] prompt = {
        "Void this journal entry?\n" +
        app.niceDate(group.get(0).date) + "  -  " + names + "\nThis cannot be undone.",
        Box.createVerticalStrut(8), "Reason for voiding (recorded in the Audit Log):", reason };
    int ok = JOptionPane.showConfirmDialog(
        app, prompt, "Void Entry",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE
    );
    if (ok != JOptionPane.YES_OPTION) return;
    String why = reason.getText().trim();
    if (why.isEmpty()) {
        app.error("Enter a reason so the audit log can record why it was voided.");
        return;
    }
    String id = group.get(0).entryId;
    double voidAmount = 0.0;
    for (BookEntry e : group) {
        if ("Debit".equalsIgnoreCase(e.entrySide)) {
            voidAmount += e.amount;
        }
        e.voided = true;
    }
    if (id != null) {
        app.backend.sync();
        app.backend.service.voidEntry(app.current.email, id);
}
    app.activeBook.touch();
    app.store.saveBook(app.activeBook);
    app.store.audit("VOID_ENTRY", id == null ? "" : id, "Voided " + names + " of " + app.current.symbol +
    app.fmt.format(voidAmount) + " in " + app.activeBook.name + " - reason: " + why );
    app.showMain();
}
    void addEntry() {
        if (app.activeBook == null) { app.workbooks.newTransaction(); if (app.activeBook == null) return; }

        AddEntryDialog.Result r = AddEntryDialog.show(app, AccountCatalog.standardAccounts(),
                app.current.symbol, app.current.code);
        if (r == null) return;

        String dt = r.date().toString();
        String dAcc = r.debitTitle(), cAcc = r.creditTitle();
        String dType = AccountCatalog.categoryOfAccount(dAcc), cType = AccountCatalog.categoryOfAccount(cAcc);
        if (dType == null || cType == null) { app.error("Choose both account titles from the list."); return; }
        double debitVal = r.amount(), creditVal = r.amount();

        if (Math.abs(debitVal - creditVal) >= 0.005) {
            app.error("Journal entry is unbalanced: Debit must equal Credit.");
            return;
        }

        String note = r.description();
        String id = UUID.randomUUID().toString();

        BookEntry d = new BookEntry(dt, dAcc, note, dType, "Debit", debitVal);
        BookEntry c = new BookEntry(dt, cAcc, note, cType, "Credit", creditVal);
        d.entryId = id; c.entryId = id;

        boolean adjusted = "Adjusted".equals(r.entryType());
        d.adjusting = adjusted; c.adjusting = adjusted;

        app.backend.sync();
        JournalEntry draftEntry = new JournalEntry(dt, note)
                .addLine(dAcc, dType, "Debit", debitVal)
                .addLine(cAcc, cType, "Credit", creditVal);
        draftEntry.entryType = adjusted ? JournalEntry.ADJUSTED : JournalEntry.REGULAR;
        JournalService.Result posted = app.backend.service.create(app.current.email, draftEntry);
        if (!posted.ok()) { app.error(String.join("\n", posted.errors)); return; }
        d.entryId = posted.entry.id; c.entryId = posted.entry.id;

        app.activeBook.entries.add(d);
        app.activeBook.entries.add(c);
        app.activeBook.touch(); app.store.saveBook(app.activeBook);
        app.store.audit("POST_ENTRY", d.entryId, "Posted " + (adjusted ? "Adjusted" : "Regular") + " entry: Dr " + dAcc + " / Cr " + cAcc + " " +
        app.current.symbol + app.fmt.format(debitVal) + " in " + app.activeBook.name + (note == null || note.isEmpty() ? "" : " - " + note) );
        app.showMain();
    }
}
