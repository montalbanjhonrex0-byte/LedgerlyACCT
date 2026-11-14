import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/** Main window: sidebar, top bar and the tab switch (moved out of LedgerlyAccounting). */
class MainLayout {
    private final LedgerlyAccounting app;
    private static final Color NAVY = LedgerlyAccounting.NAVY;
    private static final Color GREEN = LedgerlyAccounting.GREEN;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;
    private static final Color LINE = LedgerlyAccounting.LINE;

    MainLayout(LedgerlyAccounting app) { this.app = app; }

    void show() {
        if (app.current == null) { app.showLogin(); return; }
        // ===== START MERGED CODE (NEW ADDITION) =====
        app.backend.sync();                                                        // load this user's saved entries once
        // ===== END MERGED CODE (NEW ADDITION) =====

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CREAM);

        JPanel sidebar = new JPanel();
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(226, 0));
        sidebar.setBorder(new EmptyBorder(24, 16, 18, 16));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JLabel brand = app.label("◆  Ledgerly", 24, true, Color.WHITE);
        brand.setBorder(new EmptyBorder(2, 8, 4, 4));
        sidebar.add(brand);
        JLabel brandSub = app.label("ACCOUNTING WORKSPACE", 9, true, new Color(178, 205, 192));
        brandSub.setBorder(new EmptyBorder(4, 9, 30, 0));
        sidebar.add(brandSub);

        sidebar.add(sidebarLabel("WORKSPACE"));
        sidebar.add(Box.createVerticalStrut(8));
        for (String tab : new String[]{"Dashboard", "Journal", "Ledger", "12-Column Worksheet"}) {
            sidebar.add(sidebarButton(tab, app.activeTab.equals(tab), () -> {
                app.activeTab = tab;
                app.showMain();
            }));
            sidebar.add(Box.createVerticalStrut(7));
        }

        sidebar.add(Box.createVerticalGlue());

        sidebar.add(sidebarDivider());
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(sidebarUtilityButton("Settings", () -> JOptionPane.showMessageDialog(app, "Settings panel is available under your account profile.")));
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(sidebarUtilityButton("What's New", () -> JOptionPane.showMessageDialog(app, "Ledgerly v2.1 — Enhanced accounting workspace and 12-column columnar sheets.")));
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(sidebarUtilityButton("Help & Support", () -> JOptionPane.showMessageDialog(app, "For assistance, contact support or review journal entry guidelines.")));
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(sidebarUtilityButton("Log out", () -> {
            app.current = null;
            app.activeBook = null;
            app.activeTab = "Dashboard";
            app.showLogin();
        }));

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(CREAM);

        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Color.WHITE);
        topbar.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(13, 25, 13, 25)));
        
        JPanel pageHeading = new JPanel();
        pageHeading.setOpaque(false);
        pageHeading.setLayout(new BoxLayout(pageHeading, BoxLayout.Y_AXIS));
        pageHeading.add(app.label("Good day, " + app.current.name.split(" ")[0], 12, true, MUTED));
        pageHeading.add(Box.createVerticalStrut(3));
        pageHeading.add(app.label(app.activeTab, 21, true, INK));
        topbar.add(pageHeading, BorderLayout.WEST);

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        topActions.setOpaque(false);
        
        JTextField searchField = new JTextField("Search workbooks...");
        searchField.setFont(new Font("Arial", Font.PLAIN, 12));
        searchField.setPreferredSize(new Dimension(200, 32));
        searchField.setForeground(MUTED);
        searchField.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(4, 8, 4, 8)));
        topActions.add(searchField);

        topActions.add(app.label(app.current.code + "  " + app.current.symbol, 11, true, MUTED));
        topActions.add(app.button("Account  ▾", this::accountMenu, false));
        topbar.add(topActions, BorderLayout.EAST);
        content.add(topbar, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(CREAM);
        body.setBorder(new EmptyBorder(22, 24, 24, 24));

        if (app.activeTab.equals("Dashboard")) body.add(app.dashboard(), BorderLayout.CENTER);
        else if (app.activeTab.equals("Journal")) body.add(app.journal(), BorderLayout.CENTER);
        else if (app.activeTab.equals("Ledger")) body.add(app.ledger(), BorderLayout.CENTER);
        else body.add(app.columnar12(), BorderLayout.CENTER);

        content.add(body, BorderLayout.CENTER);
        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        app.screen(root);
    }

    JLabel sidebarLabel(String text) {
        JLabel l = app.label(text, 9, true, new Color(154, 184, 169));
        l.setBorder(new EmptyBorder(0, 9, 0, 0));
        return l;
    }

    Component sidebarDivider() {
        JSeparator s = new JSeparator();
        s.setForeground(new Color(36, 88, 83));
        s.setBackground(new Color(36, 88, 83));
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return s;
    }

    JButton sidebarButton(String text, boolean selected, Runnable action) {
        JButton b = new JButton(text);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setForeground(selected ? Color.WHITE : new Color(202, 221, 211));
        b.setBackground(selected ? GREEN : NAVY);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(12, 13, 12, 10));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!selected) b.setBackground(new Color(31, 78, 70));
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!selected) b.setBackground(NAVY);
            }
        });
        b.addActionListener(e -> action.run());
        return b;
    }

    JButton sidebarUtilityButton(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(new Font("Arial", Font.PLAIN, 11));
        b.setForeground(new Color(185, 208, 196));
        b.setBackground(NAVY);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { b.setForeground(Color.WHITE); }
            public void mouseExited(java.awt.event.MouseEvent e) { b.setForeground(new Color(185, 208, 196)); }
        });
        b.addActionListener(e -> action.run());
        return b;
    }

    void accountMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem c = new JMenuItem("Country: " + app.current.country); c.setEnabled(false); menu.add(c);
        JMenuItem cur = new JMenuItem("Currency: " + app.current.code + " (" + app.current.symbol + ")"); cur.setEnabled(false); menu.add(cur);
        menu.show(app.getContentPane(), Math.max(10,app.getWidth()-220), 50);
    }
}
