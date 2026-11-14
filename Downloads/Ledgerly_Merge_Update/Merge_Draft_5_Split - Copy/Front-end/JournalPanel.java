import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;

/**
 * Redesigned Journal screen for Ledgerly.
 * Drop-in content panel: return it from JournalScreen.build().
 * It only knows about the small Entry / Line records below, so it does not depend on your other classes.
 */
public class JournalPanel extends JPanel {

    // ---- Ledgerly palette (same as the rest of the app) ----
    static final Color FOREST = new Color(0x12403B);
    static final Color JADE = new Color(0x1B6B58);
    static final Color JADE_DARK = new Color(0x0F4A3F);
    static final Color CREAM = new Color(0xF7F4E8);
    static final Color FIELD_OFF = new Color(0xEEF1EC);
    static final Color LINE = new Color(0xCFD8CF);
    static final Color INK = new Color(0x1E2B28);
    static final Color MUTED = new Color(0x7C8A85);
    static final Color RED = new Color(0xC62828);
    static final Color RED_DARK = new Color(0xA81F1F);
    static final Color AMBER = new Color(0xB07A1A);
    static final Color SELECT = new Color(0xDCEBE4);
    static final Color HOVER = new Color(0xF0F5EE);
    static final Color ZEBRA = new Color(0xFBFAF3);

    static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font BOLD = BASE.deriveFont(Font.BOLD);
    static final Font LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font MONO = new Font("Consolas", Font.PLAIN, 13);
    static final Font PILL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font SERIF = new Font("Georgia", Font.BOLD, 22);

    static final int DR = 0, CR = 1, DESC = 2;
    static final String[] COLS = {"Date", "Type", "Particulars", "Debit", "Credit", "Status"};
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");
    static final String HINT = "Click an entry, then press Void Entry. A void entry stays in the list but is not counted.";

    // ---- public data types ----
    public record Line(String account, double debit, double credit) {}
    public record Entry(String jeNo, LocalDate date, String type, String description,
                        List<Line> lines, boolean voided) {
        public Entry asVoid() { return new Entry(jeNo, date, type, description, lines, true); }
    }
    public interface Listener {
        void onAdd();
        void onVoid(Entry entry);
    }

    private record RowItem(Entry e, int kind, Line line, boolean first, int group) {}

    // ---- state ----
    private final List<Entry> all = new ArrayList<>();
    private final List<RowItem> rows = new ArrayList<>();
    private final DecimalFormat fmt = new DecimalFormat("#,##0.00");
    private String currency;
    private Listener listener;
    private Entry selected;
    private int hover = -1;
    private int statusFilter = 0;          // 0 all, 1 posted, 2 void
    private boolean syncing = false;
    private Timer flashTimer;

    // ---- widgets ----
    private final JLabel workbookName = new JLabel("No workbook open");
    private final JLabel countLabel = new JLabel(" ");
    private final JLabel hint = new JLabel(HINT);
    private final PlaceholderField filter = new PlaceholderField("Filter entries\u2026");
    private final StatCard debitCard = new StatCard("TOTAL DEBITS", JADE);
    private final StatCard creditCard = new StatCard("TOTAL CREDITS", FOREST);
    private final StatCard countCard = new StatCard("ENTRIES", AMBER);
    private final StatCard balanceCard = new StatCard("BALANCE CHECK", JADE);
    private final CardLayout stackLayout = new CardLayout();
    private final JPanel stack = new JPanel(stackLayout);
    private final EmptyState emptyState = new EmptyState();

    private final AbstractTableModel model = new AbstractTableModel() {
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int c) { return COLS[c]; }
        @Override public Object getValueAt(int r, int c) {
            RowItem it = rows.get(r);
            return switch (c) {
                case 0 -> it.first() ? it.e().date().format(DATE) : "";
                case 1 -> it.first() ? it.e().type() : "";
                case 2 -> it.kind() == DESC ? it.e().jeNo() + "  \u00B7  " + it.e().description() : it.line().account();
                case 3 -> it.kind() == DR ? money(it.line().debit()) : "";
                case 4 -> it.kind() == CR ? money(it.line().credit()) : "";
                default -> it.first() ? (it.e().voided() ? "Void" : "Posted") : "";
            };
        }
    };
    private final JTable table = new JTable(model);

    public JournalPanel() { this("\u20B1"); }

    public JournalPanel(String currencySymbol) {
        this.currency = currencySymbol;
        setLayout(new BorderLayout());
        setBackground(CREAM);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 18, 28));

        // stat cards
        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        stats.add(debitCard);
        stats.add(creditCard);
        stats.add(countCard);
        stats.add(balanceCard);
        add(stats, BorderLayout.NORTH);

        // main card
        RoundedPanel card = new RoundedPanel(Color.WHITE, LINE, 18);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        card.add(topBar(), BorderLayout.NORTH);
        card.add(buildTable(), BorderLayout.CENTER);

        hint.setFont(BASE.deriveFont(12f));
        hint.setForeground(MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
        card.add(hint, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        rebuild();
    }

    // ================= public API =================
    public void setListener(Listener l) { this.listener = l; }
    public void setCurrency(String symbol) { this.currency = symbol; rebuild(); }
    public void setWorkbookName(String name) { workbookName.setText(name == null || name.isBlank() ? "No workbook open" : name); }
    public Entry getSelectedEntry() { return selected; }
    public void setEntries(List<Entry> entries) {
        all.clear();
        all.addAll(entries);
        rebuild();
    }

    // ================= top bar =================
    private JComponent topBar() {
        JPanel bar = new JPanel(new BorderLayout(0, 12));
        bar.setOpaque(false);

        JLabel small = new JLabel("WORKBOOK");
        small.setFont(LABEL);
        small.setForeground(JADE);
        workbookName.setFont(new Font("Georgia", Font.BOLD, 19));
        workbookName.setForeground(FOREST);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(small);
        left.add(Box.createVerticalStrut(2));
        left.add(workbookName);

        JButton voidBtn = pillButton("Void Entry", RED, RED_DARK, 124);
        JButton addBtn = pillButton("+  Add Entry", JADE, JADE_DARK, 132);
        voidBtn.addActionListener(e -> voidSelected());
        addBtn.addActionListener(e -> { if (listener != null) listener.onAdd(); });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(voidBtn);
        right.add(addBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(left, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);

        // filter row
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        ButtonGroup g = new ButtonGroup();
        String[] names = {"All", "Posted", "Void"};
        for (int i = 0; i < names.length; i++) {
            JToggleButton t = chip(names[i], i);
            g.add(t);
            chips.add(t);
            if (i == 0) t.setSelected(true);
        }
        filter.setPreferredSize(new Dimension(220, 34));
        filter.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { rebuild(); }
            public void removeUpdate(DocumentEvent e) { rebuild(); }
            public void changedUpdate(DocumentEvent e) { rebuild(); }
        });
        chips.add(Box.createHorizontalStrut(8));
        chips.add(filter);

        countLabel.setFont(BASE.deriveFont(12f));
        countLabel.setForeground(MUTED);
        JPanel filters = new JPanel(new BorderLayout());
        filters.setOpaque(false);
        filters.add(chips, BorderLayout.WEST);
        filters.add(countLabel, BorderLayout.EAST);

        bar.add(top, BorderLayout.NORTH);
        bar.add(filters, BorderLayout.SOUTH);
        return bar;
    }

    // ================= table =================
    private JComponent buildTable() {
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(36);
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        table.setFocusable(false);
        table.setDefaultRenderer(Object.class, new Cells());
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        int[] w = {120, 100, 380, 140, 140, 110};
        for (int i = 0; i < w.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
            table.getColumnModel().getColumn(i).setMinWidth(i == 2 ? 160 : 80);
        }
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new Header());
        header.setPreferredSize(new Dimension(10, 40));

        // select the whole entry (debit line + credit line + description) with one click
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || syncing) return;
            int r = table.getSelectedRow();
            if (r < 0) { selected = null; return; }
            Entry en = rows.get(r).e();
            int a = r, b = r;
            while (a > 0 && rows.get(a - 1).e() == en) a--;
            while (b < rows.size() - 1 && rows.get(b + 1).e() == en) b++;
            selected = en;
            syncing = true;
            table.setRowSelectionInterval(a, b);
            syncing = false;
            hint.setText(HINT);
            hint.setForeground(MUTED);
        });
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint());
                if (r != hover) { hover = r; table.repaint(); }
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { hover = -1; table.repaint(); }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(null);
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUI(new SlimScroll());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        JPanel corner = new JPanel();
        corner.setBackground(FIELD_OFF);
        sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);

        stack.setOpaque(false);
        stack.add(sp, "table");
        stack.add(emptyState, "empty");
        ClipPanel clip = new ClipPanel(new BorderLayout());
        clip.add(stack, BorderLayout.CENTER);
        return clip;
    }

    // ================= logic =================
    private void rebuild() {
        rows.clear();
        selected = null;
        String q = filter.getText().trim().toLowerCase();
        int group = 0, shown = 0;
        for (Entry e : all) {
            if (statusFilter == 1 && e.voided()) continue;
            if (statusFilter == 2 && !e.voided()) continue;
            if (!q.isEmpty() && !matches(e, q)) continue;
            boolean first = true;
            for (Line l : e.lines()) {
                rows.add(new RowItem(e, l.debit() > 0 ? DR : CR, l, first, group));
                first = false;
            }
            rows.add(new RowItem(e, DESC, null, false, group));
            group++;
            shown++;
        }
        model.fireTableDataChanged();
        emptyState.setMessage(all.isEmpty() ? "No entries yet" : "Nothing matches your filter",
                all.isEmpty() ? "Press  + Add Entry  to record your first transaction."
                              : "Try a different search or switch the status filter.");
        stackLayout.show(stack, rows.isEmpty() ? "empty" : "table");
        countLabel.setText(shown + (shown == 1 ? " entry" : " entries"));
        updateStats();
    }

    private boolean matches(Entry e, String q) {
        if (e.description().toLowerCase().contains(q) || e.jeNo().toLowerCase().contains(q)) return true;
        for (Line l : e.lines()) if (l.account().toLowerCase().contains(q)) return true;
        return false;
    }

    private void updateStats() {
        double d = 0, c = 0;
        int n = 0;
        for (Entry e : all) {
            if (e.voided()) continue;
            n++;
            for (Line l : e.lines()) { d += l.debit(); c += l.credit(); }
        }
        debitCard.setNumber(d, this::money);
        creditCard.setNumber(c, this::money);
        countCard.setNumber(n, v -> String.valueOf((int) Math.round(v)));
        boolean balanced = Math.abs(d - c) < 0.005;
        if (n == 0) balanceCard.setText("\u2014", MUTED);
        else if (balanced) balanceCard.setText("\u2713  Balanced", JADE);
        else balanceCard.setText("Off by " + money(Math.abs(d - c)), RED);
    }

    private void voidSelected() {
        if (selected == null) { flash("Select an entry first, then press Void Entry."); return; }
        if (selected.voided()) { flash("That entry is already void."); return; }
        if (listener != null) listener.onVoid(selected);
    }

    private void flash(String msg) {
        hint.setText("\u26A0  " + msg);
        hint.setForeground(RED);
        if (flashTimer != null) flashTimer.stop();
        flashTimer = new Timer(3000, e -> { hint.setText(HINT); hint.setForeground(MUTED); });
        flashTimer.setRepeats(false);
        flashTimer.start();
    }

    private String money(double v) { return currency + fmt.format(v); }

    // ================= UI helpers =================
    private JToggleButton chip(String text, int idx) {
        JToggleButton b = new JToggleButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected()) g2.setColor(JADE);
                else g2.setColor(getModel().isRollover() ? SELECT : FIELD_OFF);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                setForeground(isSelected() ? Color.WHITE : FOREST);
                super.paintComponent(g);
            }
        };
        b.setFont(BOLD.deriveFont(12f));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(text.length() * 7 + 30, 30));
        b.addActionListener(e -> { statusFilter = idx; rebuild(); });
        return b;
    }

    private static JButton pillButton(String text, Color bg, Color hoverBg, int width) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? hoverBg : bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(BOLD);
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(width, 40));
        return b;
    }

    // ================= table renderers =================
    private class Cells extends JLabel implements javax.swing.table.TableCellRenderer {
        private Color bg = Color.WHITE;
        private boolean accentBar, lineBelow;
        private String pillText;
        private Color pillBg, pillFg;

        Cells() { setOpaque(false); }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                 boolean foc, int r, int c) {
            RowItem it = rows.get(r);
            bg = sel ? SELECT : (r == hover ? HOVER : (it.group() % 2 == 1 ? ZEBRA : Color.WHITE));
            accentBar = sel && c == 0;
            lineBelow = it.kind() == DESC;
            pillText = null;

            String text = v == null ? "" : v.toString();
            Font f = BASE;
            Color fg = INK;
            int left = 14, align = SwingConstants.LEFT;
            boolean voided = it.e().voided();

            switch (c) {
                case 1 -> {
                    f = BOLD.deriveFont(12f);
                    fg = it.e().type().equalsIgnoreCase("Adjusted") ? AMBER : MUTED;
                }
                case 2 -> {
                    if (it.kind() == DESC) { f = BASE.deriveFont(Font.ITALIC, 12f); fg = MUTED; left = 40; }
                    else if (it.kind() == CR) left = 40;
                    else f = BOLD;
                }
                case 3, 4 -> { f = MONO; align = SwingConstants.RIGHT; }
                case 5 -> {
                    if (!text.isEmpty()) {
                        pillText = text;
                        boolean isVoid = text.equals("Void");
                        pillBg = isVoid ? new Color(0xF8DCDC) : new Color(0xDDEDE6);
                        pillFg = isVoid ? RED : JADE;
                    }
                    text = "";
                }
                default -> { }
            }
            if (voided && c != 5) {
                fg = MUTED;
                f = f.deriveFont(Map.of(TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON));
            }
            setText(text);
            setFont(f);
            setForeground(fg);
            setHorizontalAlignment(align);
            setBorder(BorderFactory.createEmptyBorder(0, left, 0, 16));
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (lineBelow) {
                g2.setColor(new Color(0xE3E8E0));
                g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
            if (accentBar) {
                g2.setColor(JADE);
                g2.fillRect(0, 0, 4, getHeight());
            }
            if (pillText != null) {
                FontMetrics fm = g2.getFontMetrics(PILL);
                int pw = fm.stringWidth(pillText) + 22, ph = 22, x = 14, y = (getHeight() - ph) / 2;
                g2.setColor(pillBg);
                g2.fillRoundRect(x, y, pw, ph, ph, ph);
                g2.setColor(pillFg);
                g2.setFont(PILL);
                g2.drawString(pillText, x + 11, y + (ph + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class Header extends JLabel implements javax.swing.table.TableCellRenderer {
        private static final Font TRACKED = LABEL.deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
        Header() { setOpaque(true); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                 boolean foc, int r, int c) {
            setText(String.valueOf(v).toUpperCase());
            setFont(TRACKED);
            setForeground(JADE);
            setBackground(FIELD_OFF);
            setHorizontalAlignment(c == 3 || c == 4 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    BorderFactory.createEmptyBorder(0, 14, 0, 16)));
            return this;
        }
    }

    // ================= small custom components =================
    /** Stat card with an accent strip and a count-up animation. */
    private static class StatCard extends JPanel {
        private final String label;
        private final Color accent;
        private String text = "\u2014";
        private Color textColor = INK;
        private double shown = 0;
        private Timer anim;

        StatCard(String label, Color accent) {
            this.label = label;
            this.accent = accent;
            setOpaque(false);
            setPreferredSize(new Dimension(10, 86));
        }

        void setText(String t, Color c) {
            if (anim != null) anim.stop();
            text = t;
            textColor = c;
            repaint();
        }

        void setNumber(double target, DoubleFunction<String> fmt) {
            textColor = INK;
            if (anim != null) anim.stop();
            final double from = shown;
            final long t0 = System.currentTimeMillis();
            anim = new Timer(16, e -> {
                double p = Math.min(1, (System.currentTimeMillis() - t0) / 450.0);
                p = 1 - Math.pow(1 - p, 3);
                shown = from + (target - from) * p;
                text = fmt.apply(shown);
                repaint();
                if (p >= 1) ((Timer) e.getSource()).stop();
            });
            anim.start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);
            Shape old = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 18, 18));
            g2.setColor(accent);
            g2.fillRect(0, 0, 6, h);
            g2.setClip(old);
            g2.setColor(LINE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 18, 18);

            g2.setFont(LABEL.deriveFont(Map.of(TextAttribute.TRACKING, 0.1f)));
            g2.setColor(MUTED);
            g2.drawString(label, 22, 30);

            Font f = SERIF;
            FontMetrics fm = g2.getFontMetrics(f);
            while (fm.stringWidth(text) > w - 40 && f.getSize() > 12) {
                f = f.deriveFont(f.getSize2D() - 1f);
                fm = g2.getFontMetrics(f);
            }
            g2.setFont(f);
            g2.setColor(textColor);
            g2.drawString(text, 22, h - 20);
            g2.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color fill, line;
        private final int arc;
        RoundedPanel(Color fill, Color line, int arc) {
            this.fill = fill; this.line = line; this.arc = arc;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(line);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Clips its children to rounded corners and draws the outline. */
    private static class ClipPanel extends JPanel {
        ClipPanel(LayoutManager lm) { super(lm); setOpaque(false); }
        @Override protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setClip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
            super.paintChildren(g2);
            g2.dispose();
        }
        @Override public void paint(Graphics g) {
            super.paint(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
        }
    }

    private static class PlaceholderField extends JTextField {
        private final String placeholder;
        PlaceholderField(String placeholder) {
            this.placeholder = placeholder;
            setFont(BASE);
            setForeground(INK);
            setCaretColor(JADE);
            setBackground(FIELD_OFF);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(FIELD_OFF);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D h = (Graphics2D) g.create();
                h.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                h.setColor(MUTED);
                h.setFont(getFont());
                h.drawString(placeholder, 14, (getHeight() + h.getFontMetrics().getAscent()
                        - h.getFontMetrics().getDescent()) / 2);
                h.dispose();
            }
        }
    }

    private static class EmptyState extends JPanel {
        private final JLabel title = new JLabel("", SwingConstants.CENTER);
        private final JLabel sub = new JLabel("", SwingConstants.CENTER);

        EmptyState() {
            setBackground(Color.WHITE);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            JComponent icon = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.setColor(FIELD_OFF);
                    g2.fillOval(cx - 46, cy - 46, 92, 92);
                    g2.setColor(JADE);
                    g2.fillRoundRect(cx - 20, cy - 26, 40, 52, 8, 8);
                    g2.setColor(FOREST);
                    g2.fillRoundRect(cx - 20, cy - 26, 8, 52, 8, 8);
                    g2.setColor(Color.WHITE);
                    for (int i = 0; i < 3; i++) g2.fillRoundRect(cx - 4, cy - 14 + i * 12, 18, 4, 4, 4);
                    g2.setColor(AMBER);
                    g2.fillOval(cx + 14, cy + 12, 30, 30);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx + 29, cy + 20, cx + 29, cy + 34);
                    g2.drawLine(cx + 22, cy + 27, cx + 36, cy + 27);
                    g2.dispose();
                }
            };
            icon.setPreferredSize(new Dimension(120, 110));
            icon.setMaximumSize(new Dimension(120, 110));
            icon.setAlignmentX(CENTER_ALIGNMENT);
            title.setFont(new Font("Georgia", Font.BOLD, 20));
            title.setForeground(FOREST);
            title.setAlignmentX(CENTER_ALIGNMENT);
            sub.setFont(BASE);
            sub.setForeground(MUTED);
            sub.setAlignmentX(CENTER_ALIGNMENT);
            add(Box.createVerticalGlue());
            add(icon);
            add(Box.createVerticalStrut(8));
            add(title);
            add(Box.createVerticalStrut(6));
            add(sub);
            add(Box.createVerticalGlue());
        }

        void setMessage(String t, String s) { title.setText(t); sub.setText(s); }
    }

    private static class SlimScroll extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(0xB9CCC3);
            trackColor = Color.WHITE;
        }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(Color.WHITE);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    // ---- quick preview: run this file directly ----
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JournalPanel p = new JournalPanel("\u20B1");
            p.setWorkbookName("January Operations");
            List<Entry> data = new ArrayList<>(List.of(
                    new Entry("JE-0001", LocalDate.of(2026, 1, 1), "Regular", "Owner invested cash to start the business",
                            List.of(new Line("Cash", 50000, 0), new Line("Owner's Capital", 0, 50000)), false),
                    new Entry("JE-0002", LocalDate.of(2026, 1, 2), "Regular", "Paid a 1-year prepaid insurance policy",
                            List.of(new Line("Prepaid Insurance", 2400, 0), new Line("Cash", 0, 2400)), false),
                    new Entry("JE-0003", LocalDate.of(2026, 1, 4), "Regular", "Purchased office equipment on account",
                            List.of(new Line("Office Equipment", 15000, 0), new Line("Accounts Payable", 0, 15000)), false),
                    new Entry("JE-0004", LocalDate.of(2026, 1, 5), "Regular", "Purchased office supplies for cash",
                            List.of(new Line("Office Supplies", 1200, 0), new Line("Cash", 0, 1200)), true),
                    new Entry("JE-0005", LocalDate.of(2026, 1, 31), "Adjusted", "Recorded depreciation on equipment",
                            List.of(new Line("Depreciation Expense", 250, 0),
                                    new Line("Accumulated Depreciation", 0, 250)), false)));
            p.setEntries(data);
            p.setListener(new Listener() {
                @Override public void onAdd() {
                    data.add(new Entry("JE-" + String.format("%04d", data.size() + 1), LocalDate.now(), "Regular",
                            "Sample entry", List.of(new Line("Cash", 1000, 0), new Line("Service Revenue", 0, 1000)), false));
                    p.setEntries(data);
                }
                @Override public void onVoid(Entry e) {
                    data.set(data.indexOf(e), e.asVoid());
                    p.setEntries(data);
                }
            });
            JFrame f = new JFrame("Journal preview");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(p);
            f.setSize(1060, 700);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}