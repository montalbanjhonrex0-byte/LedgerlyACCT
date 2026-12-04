import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Arrays;
import java.util.HashSet;

final class AuthStyle {
    private AuthStyle() {}

    static final Color NAVY = LedgerlyUi.NAVY;
    static final Color GREEN = LedgerlyUi.GREEN;
    static final Color CREAM = LedgerlyUi.CREAM;
    static final Color INK = LedgerlyUi.INK;
    static final Color MUTED = LedgerlyUi.MUTED;
    static final Color LINE = LedgerlyUi.LINE;
    static final Color GOLD = LedgerlyUi.GOLD;

    static String pickFont(String fallback, String... names) {
        java.util.Set<String> have = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : names) if (have.contains(n)) return n;
        return fallback;
    }
    static final String HEAD_FONT = pickFont("Serif", "Cambria", "Palatino Linotype", "Palatino", "Caladea", "Georgia");
    static final String BODY_FONT = pickFont("SansSerif", "Segoe UI", "Helvetica Neue", "Calibri", "Carlito", "Inter", "Arial");

    static JLabel label(String text, int size, boolean bold, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(size >= 18 ? HEAD_FONT : BODY_FONT, bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(fg);
        return l;
    }
    static JButton button(String text, Runnable action, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(new Font(BODY_FONT, Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(primary ? GREEN : Color.WHITE);
        b.setForeground(primary ? Color.WHITE : GREEN);
        b.setBorder(new CompoundBorder(new LineBorder(primary ? GREEN : LINE), new EmptyBorder(9, 14, 9, 14)));
        b.addActionListener(e -> action.run());
        return b;
    }
    static JTextField field() {
        JTextField f = new JTextField();
        styleInput(f);
        return f;
    }
    static JPasswordField passwordField() {
        JPasswordField f = new JPasswordField();
        styleInput(f);
        return f;
    }
    private static void styleInput(JTextField f) {
        f.setFont(new Font(BODY_FONT, Font.PLAIN, 13));
        f.setPreferredSize(new Dimension(250, 38));
        f.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 9, 8, 9)));
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { f.setBorder(new CompoundBorder(new LineBorder(GREEN, 2), new EmptyBorder(7, 8, 7, 8))); }
            public void focusLost(java.awt.event.FocusEvent e) { f.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 9, 8, 9))); }
        });
    }
    static JPanel formField(String title, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Color.WHITE);
        p.add(label(title, 12, true, INK), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        p.setBorder(new EmptyBorder(6, 0, 5, 0));
        return p;
    }
    static JPanel passwordWithToggle(JPasswordField f) {
        for (java.awt.event.FocusListener l : f.getFocusListeners()) f.removeFocusListener(l);
        final Border idle = new CompoundBorder(new LineBorder(LINE), new EmptyBorder(1, 1, 1, 1));
        final Border focus = new LineBorder(GREEN, 2);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Color.WHITE);
        wrap.setBorder(idle);
        f.setBorder(new EmptyBorder(8, 9, 8, 9));
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { wrap.setBorder(focus); }
            public void focusLost(java.awt.event.FocusEvent e) { wrap.setBorder(idle); }
        });

        final char hiddenChar = f.getEchoChar();
        final EyeIcon eyeOff = new EyeIcon(false, MUTED), eyeOffHover = new EyeIcon(false, GREEN);
        final EyeIcon eyeOn = new EyeIcon(true, MUTED), eyeOnHover = new EyeIcon(true, GREEN);
        JButton eye = new JButton(eyeOff);
        eye.setToolTipText("Show password");
        eye.setContentAreaFilled(false);
        eye.setOpaque(false);
        eye.setBorder(new EmptyBorder(0, 10, 0, 12));
        eye.setFocusPainted(false);
        eye.setFocusable(false);
        eye.setCursor(new Cursor(Cursor.HAND_CURSOR));
        eye.setPreferredSize(new Dimension(48, 30));
        final boolean[] hover = {false};
        Runnable refreshIcon = () -> {
            boolean showing = f.getEchoChar() == (char) 0;
            eye.setIcon(showing ? (hover[0] ? eyeOnHover : eyeOn) : (hover[0] ? eyeOffHover : eyeOff));
            eye.setToolTipText(showing ? "Hide password" : "Show password");
        };
        eye.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { hover[0] = true; refreshIcon.run(); }
            public void mouseExited(java.awt.event.MouseEvent e) { hover[0] = false; refreshIcon.run(); }
        });
        eye.addActionListener(e -> {
            boolean showing = f.getEchoChar() == (char) 0;
            f.setEchoChar(showing ? hiddenChar : (char) 0);
            refreshIcon.run();
        });
        wrap.add(f, BorderLayout.CENTER);
        wrap.add(eye, BorderLayout.EAST);
        return wrap;
    }
    static final class EyeIcon implements Icon {
        private final boolean slashed;
        private final Color color;
        EyeIcon(boolean slashed, Color color) { this.slashed = slashed; this.color = color; }
        public int getIconWidth() { return 24; }
        public int getIconHeight() { return 16; }
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double w = getIconWidth() - 2, h = getIconHeight(), cx = x + 1 + w / 2, cy = y + h / 2;
            java.awt.geom.Path2D eye = new java.awt.geom.Path2D.Double();
            eye.moveTo(x + 1, cy);
            eye.quadTo(cx, cy - h * 0.95, x + 1 + w, cy);
            eye.quadTo(cx, cy + h * 0.95, x + 1, cy);
            g.draw(eye);
            g.fill(new java.awt.geom.Ellipse2D.Double(cx - 3.2, cy - 3.2, 6.4, 6.4));
            if (slashed) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 14, x + 20, y + 2);
                g.setColor(color);
                g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 14, x + 20, y + 2);
            }
            g.dispose();
        }
    }
    static void enterKey(JComponent root, Runnable action) {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0), "ledgerlyEnter");
        root.getActionMap().put("ledgerlyEnter", new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }
    static JPanel accentCard() {
        JPanel c = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0.create();
                g.setPaint(new GradientPaint(0, 0, GREEN, getWidth(), 0, GOLD));
                g.fillRect(0, 0, getWidth(), 5);
                g.dispose();
            }
        };
        c.setBackground(Color.WHITE);
        return c;
    }
    static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(29);
        t.setFont(new Font(BODY_FONT, Font.PLAIN, 12));
        t.getTableHeader().setFont(new Font(BODY_FONT, Font.BOLD, 12));
        t.getTableHeader().setBackground(new Color(238, 242, 233));
        t.setGridColor(LINE);
        t.setFillsViewportHeight(true);
        return t;
    }
    static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    static final Image LOGO = loadLogo();

    private static Image loadLogo() {
        java.net.URL url = AuthStyle.class.getResource("/logo.png");
        return url == null ? null : new ImageIcon(url).getImage();
    }

    static void paintLogoImage(Graphics2D g, int x, int y, int size) {
        if (LOGO == null) return;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(LOGO, x, y, size, size, null);
    }

    static Icon logoIcon(int size) {
        if (LOGO == null) return null;
        return new ImageIcon(LOGO.getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }

    static void paintLogo(Graphics2D g, int x, int y, int size, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(Math.max(1.6f, size / 11f)));
        g.drawRoundRect(x, y, size, size, size / 4, size / 4);
        int pad = size / 4, gap = (size - 2 * pad) / 2;
        for (int i = 0; i < 3; i++) g.drawLine(x + pad + i * gap, y + pad, x + pad + i * gap, y + size - pad);
        g.setStroke(new BasicStroke(1f));
    }
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static void glassCard(Graphics2D g, int x, int y, int w, int h, boolean dark) {
        for (int i = 6; i >= 1; i--) {
            g.setColor(new Color(0, 0, 0, dark ? 10 : 6));
            g.fillRoundRect(x - i + 2, y - i + 7, w + 2 * i, h + 2 * i, 18 + i, 18 + i);
        }
        g.setColor(dark ? new Color(255, 255, 255, 26) : Color.WHITE);
        g.fillRoundRect(x, y, w, h, 16, 16);
        g.setColor(dark ? new Color(255, 255, 255, 55) : LINE);
        g.drawRoundRect(x, y, w, h, 16, 16);
    }
    static void drawLedgerCard(Graphics2D g, int x, int y, int w, boolean dark) {
        int h = 140;
        glassCard(g, x, y, w, h, dark);
        Color fg = dark ? Color.WHITE : INK, mu = dark ? new Color(160, 190, 178) : MUTED;
        Color ln = dark ? new Color(255, 255, 255, 40) : LINE;
        g.setFont(new Font(BODY_FONT, Font.BOLD, 10)); g.setColor(mu);
        g.drawString("ACCOUNT", x + 16, y + 26);
        g.drawString("DEBIT", x + w - 150, y + 26);
        g.drawString("CREDIT", x + w - 72, y + 26);
        g.setColor(ln); g.drawLine(x + 14, y + 34, x + w - 14, y + 34);
        g.setFont(new Font(BODY_FONT, Font.PLAIN, 12)); g.setColor(fg);
        g.drawString("Cash", x + 16, y + 58);            g.drawString("5,000.00", x + w - 150, y + 58);
        g.drawString("Service Revenue", x + 16, y + 84); g.drawString("5,000.00", x + w - 72, y + 84);
        g.setColor(ln); g.drawLine(x + 14, y + 98, x + w - 14, y + 98);
        g.setFont(new Font(BODY_FONT, Font.BOLD, 12)); g.setColor(dark ? GOLD : GREEN);
        g.drawString("BALANCED", x + 16, y + 122);
        g.drawString("5,000.00", x + w - 150, y + 122);
        g.drawString("5,000.00", x + w - 72, y + 122);
    }
    static void drawChartCard(Graphics2D g, int x, int y, int w, int h, boolean dark) {
        glassCard(g, x, y, w, h, dark);
        Color fg = dark ? Color.WHITE : INK, mu = dark ? new Color(160, 190, 178) : MUTED;
        g.setFont(new Font(BODY_FONT, Font.BOLD, 10)); g.setColor(mu);
        g.drawString("NET INCOME", x + 16, y + 24);
        g.setFont(new Font(HEAD_FONT, Font.BOLD, 20)); g.setColor(fg);
        g.drawString("+18,450.00", x + 16, y + 50);
        int[] bars = {38, 56, 44, 72, 60, 84};
        int bw = (w - 32 - 5 * 6) / 6, base = y + h - 16;
        for (int i = 0; i < bars.length; i++) {
            int bh = Math.min(bars[i], h - 84);
            g.setColor(i == bars.length - 1 ? GOLD : (dark ? new Color(255, 255, 255, 70) : new Color(23, 102, 91, 90)));
            g.fillRoundRect(x + 16 + i * (bw + 6), base - bh, bw, bh, 5, 5);
        }
    }
    static void drawFeature(Graphics2D g, int x, int y, String title, String sub, boolean dark) {
        g.setColor(dark ? new Color(201, 163, 78, 60) : new Color(23, 102, 91, 40));
        g.fillOval(x, y, 30, 30);
        g.setColor(dark ? GOLD : GREEN);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + 9, y + 16, x + 14, y + 21);
        g.drawLine(x + 14, y + 21, x + 22, y + 10);
        g.setStroke(new BasicStroke(1f));
        g.setFont(new Font(BODY_FONT, Font.BOLD, 13)); g.setColor(dark ? Color.WHITE : INK);
        g.drawString(title, x + 44, y + 13);
        g.setFont(new Font(BODY_FONT, Font.PLAIN, 11)); g.setColor(dark ? new Color(175, 200, 188) : MUTED);
        g.drawString(sub, x + 44, y + 29);
    }

    static JPanel brandPanel() {
        return new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, new Color(26, 72, 68), w, h, new Color(10, 38, 36)));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(255, 255, 255, 13)); g.fillOval(w - 250, -130, 420, 420);
                g.setColor(new Color(201, 163, 78, 30));  g.fillOval(-150, h - 250, 380, 380);
                g.setColor(new Color(255, 255, 255, 9));  g.fillOval(w - 120, h - 200, 240, 240);
                g.setColor(new Color(255, 255, 255, 10));
                for (int ly = 130; ly < h - 40; ly += 36) g.drawLine(0, ly, w, ly);

                int x = Math.max(40, w / 11);
                g.setColor(Color.WHITE);
                g.setFont(new Font(HEAD_FONT, Font.BOLD, 22));
                paintLogoImage(g, x, 30, 36);
                g.drawString("Ledgerly", x + 46, 56);
                g.setFont(new Font(BODY_FONT, Font.BOLD, 10));
                g.setColor(new Color(160, 190, 178));
                g.drawString("ACCOUNTING WORKSPACE", x, 90);

                int y = 124;
                g.setColor(GOLD); g.fillRect(x, y, 46, 4);
                g.setColor(Color.WHITE);
                g.setFont(new Font(HEAD_FONT, Font.BOLD, 33));
                g.drawString("Keep your books", x, y + 42);
                g.drawString("clear, balanced,", x, y + 82);
                g.drawString("and in order.", x, y + 122);
                g.setFont(new Font(BODY_FONT, Font.PLAIN, 13));
                g.setColor(new Color(205, 220, 210));
                g.drawString("Record journal entries, post to the ledger, and", x, y + 154);
                g.drawString("build your 12-column worksheet in one place.", x, y + 173);

                int fy = y + 205;
                if (fy + 150 < h) {
                    drawFeature(g, x, fy, "Double-entry journal", "Debit and credit entries, side by side", true);
                    drawFeature(g, x, fy + 46, "Automatic ledger accounts", "Totals and balances computed for you", true);
                    drawFeature(g, x, fy + 92, "12-column worksheet", "Trial balance to balance sheet", true);
                }
                int cy = fy + 150, cw = Math.min(w - 2 * x, 400);
                if (cy + 140 < h - 50) {
                    int lw = cw * 62 / 100;
                    drawLedgerCard(g, x, cy, lw, true);
                    drawChartCard(g, x + lw + 14, cy + 12, cw - lw - 14, 128, true);
                }
                g.setFont(new Font(BODY_FONT, Font.PLAIN, 11));
                g.setColor(new Color(160, 190, 178));
                g.drawString("Journal  •  Ledger  •  12-Column Worksheet", x, h - 30);
                g.dispose();
            }
        };
    }
}
