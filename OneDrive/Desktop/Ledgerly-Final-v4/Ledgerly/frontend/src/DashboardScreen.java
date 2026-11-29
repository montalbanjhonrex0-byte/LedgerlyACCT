import javax.swing.*;
import javax.swing.border.*;
import java.util.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

class DashboardScreen {
    private final LedgerlyAccounting app;
    private static final Color NAVY = LedgerlyAccounting.NAVY;
    private static final Color GREEN = LedgerlyAccounting.GREEN;
    private static final Color LINE = LedgerlyAccounting.LINE;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;

    DashboardScreen(LedgerlyAccounting app) { this.app = app; }

    JPanel build() {
        JPanel wrap = new JPanel(new BorderLayout(0, 18));
        wrap.setBackground(CREAM);
        wrap.setBorder(new EmptyBorder(2, 2, 2, 2));

        java.util.List<TransactionBook> books = app.store.getBooks();
        int totalEntries = 0;
        for (TransactionBook b : books) totalEntries += b.entries.size();
        String latestUpdate = books.isEmpty() ? "No activity yet" : books.get(0).updatedAt;

        JPanel upper = new JPanel(new BorderLayout(0, 15));
        upper.setBackground(CREAM);

        JPanel hero = new JPanel(new BorderLayout(18, 10));
        hero.setBackground(NAVY);
        hero.setBorder(new CompoundBorder(new LineBorder(NAVY), new EmptyBorder(24, 28, 24, 28)));
        JPanel heroText = new JPanel();
        heroText.setOpaque(false);
        heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        JLabel eyebrow = AuthStyle.label("YOUR WORKSPACE", 10, true, new Color(205, 220, 210));
        JLabel greeting = AuthStyle.label("Good day, " + app.current.name + ".", 25, true, Color.WHITE);
        JLabel description = AuthStyle.label("Keep your accounting records clear, organized, and up to date.", 12, false, new Color(225, 235, 228));
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        greeting.setAlignmentX(Component.LEFT_ALIGNMENT);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroText.add(eyebrow);
        heroText.add(Box.createVerticalStrut(9));
        heroText.add(greeting);
        heroText.add(Box.createVerticalStrut(7));
        heroText.add(description);
        hero.add(heroText, BorderLayout.CENTER);
        upper.add(hero, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 3, 14, 0));
        stats.setOpaque(false);
        stats.add(dashboardStat("SAVED WORKBOOKS", String.valueOf(books.size()), "Your transaction files"));
        stats.add(dashboardStat("JOURNAL ENTRIES", String.valueOf(totalEntries), "Across all workbooks"));
        stats.add(dashboardStat("LATEST UPDATE", latestUpdate, "Most recent activity"));
        upper.add(stats, BorderLayout.SOUTH);
        wrap.add(upper, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(15, 0));
        content.setOpaque(false);

        JPanel history = new JPanel(new BorderLayout(0, 12));
        history.setBackground(Color.WHITE);
        history.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(17, 18, 16, 18)));

        JPanel historyHeader = new JPanel(new BorderLayout(8, 6));
        historyHeader.setBackground(Color.WHITE);
        JPanel heading = new JPanel();
        heading.setBackground(Color.WHITE);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel historyTitle = AuthStyle.label("Recent transactions", 18, true, INK);
        JLabel historySubtitle = AuthStyle.label("Find and continue working on a saved workbook.", 11, false, MUTED);
        historyTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        historySubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(historyTitle);
        heading.add(Box.createVerticalStrut(5));
        heading.add(historySubtitle);
        historyHeader.add(heading, BorderLayout.WEST);
        historyHeader.add(AuthStyle.button("Refresh", app::showMain, false), BorderLayout.EAST);
        JPanel historyTop = new JPanel(new BorderLayout(0, 12));
        historyTop.setBackground(Color.WHITE);
        historyTop.add(historyHeader, BorderLayout.NORTH);
        history.add(historyTop, BorderLayout.NORTH);

        JPanel searchPanel = new JPanel(new BorderLayout(9, 0));
        searchPanel.setBackground(new Color(247, 249, 246));
        searchPanel.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(4, 10, 4, 10)));
        searchPanel.add(AuthStyle.label("Search", 11, true, MUTED), BorderLayout.WEST);
        JTextField searchField = new JTextField();
        searchField.setFont(new Font(AuthStyle.BODY_FONT, Font.PLAIN, 13));
        searchField.setBorder(new EmptyBorder(8, 4, 8, 4));
        searchField.setOpaque(false);
        searchField.setToolTipText("Search transaction name, date, or entry count");
        searchField.putClientProperty("JTextField.placeholderText", "Search transactions...");
        searchPanel.add(searchField, BorderLayout.CENTER);
        historyTop.add(searchPanel, BorderLayout.CENTER);

        DefaultTableModel m = AuthStyle.model("WORKBOOK", "CREATED", "LAST UPDATED", "ENTRIES");
        JTable t = AuthStyle.table(m);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(37);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.getTableHeader().setPreferredSize(new Dimension(0, 36));
        t.getTableHeader().setBorder(new MatteBorder(0, 0, 1, 0, LINE));
        t.getTableHeader().setBackground(new Color(242, 246, 240));
        t.getTableHeader().setForeground(INK);

        java.util.List<TransactionBook> visibleBooks = new ArrayList<>();
        Runnable applySearch = () -> {
            String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
            visibleBooks.clear();
            m.setRowCount(0);
            for (TransactionBook b : books) {
                String searchable = (b.name + " " + b.createdAt + " " + b.updatedAt + " " + b.entries.size()).toLowerCase(Locale.ROOT);
                if (query.isEmpty() || searchable.contains(query)) {
                    visibleBooks.add(b);
                    m.addRow(new Object[]{b.name, b.createdAt, b.updatedAt, b.entries.size()});
                }
            }
            if (visibleBooks.isEmpty()) {
                m.addRow(new Object[]{books.isEmpty() ? "No workbooks yet — create your first transaction." : "No matching workbooks found.", "—", "—", "—"});
            }
        };
        applySearch.run();
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { applySearch.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { applySearch.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applySearch.run(); }
        });
        t.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = t.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && row >= 0 && row < visibleBooks.size()) app.workbooks.openBook(visibleBooks.get(row));
            }
        });
        t.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent e) {
                int row = t.getSelectedRow();
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DELETE && row >= 0 && row < visibleBooks.size())
                    app.workbooks.deleteBook(visibleBooks.get(row));
            }
        });
        JScrollPane scroll = new JScrollPane(t);
        scroll.setBorder(new LineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel tableArea = new JPanel(new BorderLayout(0, 9));
        tableArea.setBackground(Color.WHITE);
        tableArea.add(scroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.add(AuthStyle.label("Double-click a workbook to open it.", 10, false, MUTED), BorderLayout.WEST);
        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        rowActions.setBackground(Color.WHITE);
        rowActions.add(AuthStyle.button("Open", () -> {
            int row = t.getSelectedRow();
            if (row >= 0 && row < visibleBooks.size()) app.workbooks.openBook(visibleBooks.get(row));
            else app.error("Select a workbook first.");
        }, true));
        rowActions.add(app.dangerButton("Delete", () -> {
            int row = t.getSelectedRow();
            if (row < 0 || row >= visibleBooks.size()) { app.error("Select a workbook first."); return; }
            app.workbooks.deleteBook(visibleBooks.get(row));
        }));
        bottom.add(rowActions, BorderLayout.EAST);
        tableArea.add(bottom, BorderLayout.SOUTH);
        history.add(tableArea, BorderLayout.CENTER);
        content.add(history, BorderLayout.CENTER);

        JPanel side = new JPanel();
        side.setBackground(Color.WHITE);
        side.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(18, 17, 18, 17)));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        JLabel quickTitle = AuthStyle.label("Quick actions", 17, true, INK);
        quickTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(quickTitle);
        side.add(Box.createVerticalStrut(7));
        JLabel quickSub = AuthStyle.label("Shortcuts for your workspace", 11, false, MUTED);
        quickSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(quickSub);
        side.add(Box.createVerticalStrut(18));
        JButton quickNew = AuthStyle.button("+  New Transaction", app.workbooks::newTransaction, true);
        quickNew.setAlignmentX(Component.LEFT_ALIGNMENT);
        quickNew.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        side.add(quickNew);
        side.add(Box.createVerticalStrut(9));
        JButton quickRefresh = AuthStyle.button("Refresh dashboard", app::showMain, false);
        quickRefresh.setAlignmentX(Component.LEFT_ALIGNMENT);
        quickRefresh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        side.add(quickRefresh);
        side.add(Box.createVerticalStrut(9));
        side.add(Box.createVerticalStrut(13));
        JSeparator tipLine = new JSeparator();
        tipLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        tipLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        side.add(tipLine);
        side.add(Box.createVerticalStrut(18));
        JLabel tipTitle = AuthStyle.label("Workspace tip", 13, true, GREEN);
        tipTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(tipTitle);
        side.add(Box.createVerticalStrut(8));
        JLabel tip = AuthStyle.label("<html><body style='width:165px'>Create a separate workbook for each accounting activity to keep your records organized.</body></html>", 11, false, MUTED);
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        tip.setMaximumSize(new Dimension(220, 110));
        side.add(tip);
        content.add(side, BorderLayout.EAST);
        side.setPreferredSize(new Dimension(235, 250));

        wrap.add(content, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel dashboardStat(String title, String value, String note) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(14, 17, 14, 17)));
        JLabel heading = AuthStyle.label(title, 10, true, MUTED);
        JLabel number = AuthStyle.label(value, value.length() > 18 ? 13 : 24, true, INK);
        JLabel detail = AuthStyle.label(note, 10, false, MUTED);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        number.setAlignmentX(Component.LEFT_ALIGNMENT);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(heading);
        p.add(Box.createVerticalStrut(8));
        p.add(number);
        p.add(Box.createVerticalStrut(5));
        p.add(detail);
        return p;
    }
}
