import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Shared colours and small UI helpers (labels, buttons, fields, tables). LedgerlyAccounting extends this. */
abstract class LedgerlyUi extends JFrame {
    static final Color NAVY = new Color(23, 63, 60);
    static final Color GREEN = new Color(23, 102, 91);
    static final Color CREAM = new Color(247, 244, 233);
    static final Color INK = new Color(32, 59, 58);
    static final Color MUTED = new Color(107, 127, 126);
    static final Color LINE = new Color(215, 224, 216);
    static final Color GOLD = new Color(201, 163, 78);

    LedgerlyUi(String title) { super(title); }

    JPanel whitePanel(int pad) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(pad, pad, pad, pad));
        return p;
    }
    JLabel label(String text, int size, boolean bold, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(size >= 18 ? "Georgia" : "Arial", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(fg);
        return l;
    }
    JButton button(String text, Runnable action, boolean primary) {
        JButton b = new JButton(text) {
            private boolean hover;
            {
                addMouseListener(new java.awt.event.MouseAdapter() {
                    public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = primary ? (hover ? new Color(17, 83, 74) : GREEN)
                                     : (hover ? new Color(239, 246, 241) : Color.WHITE);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 13, 13);
                if (!primary) {
                    g2.setColor(LINE);
                    g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 13, 13);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setForeground(primary ? Color.WHITE : GREEN);
        b.setBorder(new EmptyBorder(10, 16, 10, 16));
        b.addActionListener(e -> action.run());
        return b;
    }
    JTextField field() {
        JTextField f = new JTextField();
        f.setFont(new Font("Arial", Font.PLAIN, 13));
        f.setPreferredSize(new Dimension(250, 38));
        f.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 9, 8, 9)));
        return f;
    }
    JPasswordField passwordField() {
        JPasswordField f = new JPasswordField();
        f.setFont(new Font("Arial", Font.PLAIN, 13));
        f.setPreferredSize(new Dimension(250, 38));
        f.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 9, 8, 9)));
        return f;
    }
    JPanel formField(String title, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Color.WHITE);
        p.add(label(title, 12, true, INK), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        p.setBorder(new EmptyBorder(6, 0, 5, 0));
        return p;
    }
    void screen(Component c) {
        JPanel transition = new JPanel(new BorderLayout()) {
            float alpha = 0f;
            {
                setOpaque(false);
                javax.swing.Timer timer = new javax.swing.Timer(16, null);
                timer.addActionListener(e -> {
                    alpha = Math.min(1f, alpha + 0.12f);
                    repaint();
                    if (alpha >= 1f) timer.stop();
                });
                timer.start();
            }
            @Override protected void paintChildren(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
                super.paintChildren(g2);
                g2.dispose();
            }
        };
        transition.add(c, BorderLayout.CENTER);
        setContentPane(transition);
        revalidate();
        repaint();
    }

    void error(String s) {
        JOptionPane.showMessageDialog(this, s, "Please check", JOptionPane.ERROR_MESSAGE);
    }

    JPanel card() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new LineBorder(new Color(229, 235, 228), 1), new EmptyBorder(18, 18, 18, 18)));
        return p;
    }
    JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(34);
        t.setFont(new Font("Arial", Font.PLAIN, 12));
        t.setForeground(INK);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(new Color(225, 240, 232));
        t.setSelectionForeground(INK);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(237, 241, 235));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        t.getTableHeader().setFont(new Font("Arial", Font.BOLD, 11));
        t.getTableHeader().setForeground(MUTED);
        t.getTableHeader().setBackground(new Color(245, 248, 243));
        t.getTableHeader().setPreferredSize(new Dimension(0, 38));
        t.getTableHeader().setBorder(new MatteBorder(0, 0, 1, 0, LINE));
        return t;
    }
    DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    // ===== NEW: red filled button (easy to see) =====
    JButton dangerButton(String text, Runnable action) {
        final Color RED = new Color(190, 40, 40), RED_DARK = new Color(150, 28, 28);
        JButton b = new JButton(text) {
            private boolean hover;
            {
                addMouseListener(new java.awt.event.MouseAdapter() {
                    public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hover ? RED_DARK : RED);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 13, 13);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setForeground(Color.WHITE);
        b.setBorder(new EmptyBorder(10, 16, 10, 16));
        b.addActionListener(e -> action.run());
        return b;
    }

    String niceDate(String d) {
        try { return LocalDate.parse(d).format(DateTimeFormatter.ofPattern("MMM d, yyyy")); }
        catch (Exception ex) { return d; }
    }
}
