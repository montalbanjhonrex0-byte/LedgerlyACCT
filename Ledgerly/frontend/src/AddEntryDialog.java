import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.math.BigDecimal;
import java.util.*;

public class AddEntryDialog extends JDialog {

    static final Color FOREST = new Color(0x12403B);
    static final Color FOREST_LIGHT = new Color(0x1B5E52);
    static final Color JADE = new Color(0x1B6B58);
    static final Color CREAM = new Color(0xF7F4E8);
    static final Color FIELD_OFF = new Color(0xEEF1EC);
    static final Color LINE = new Color(0xCFD8CF);
    static final Color INK = new Color(0x1E2B28);
    static final Color MUTED = new Color(0x7C8A85);
    static final Color RED = new Color(0xC62828);

    static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font BOLD = BASE.deriveFont(Font.BOLD);
    static final Font LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final String PLACEHOLDER = "Choose account title...";

    public record Result(LocalDate date, String description, String entryType,
                         String debitTitle, String creditTitle, double amount) {}

    private final Map<String, String> accounts;
    private final String currencySymbol;
    private final String currencyCode;
    private Result result;

    private final CalendarDateField datePicker = new CalendarDateField();
    private final JTextField description = new JTextField();
    private final Segmented entryType = new Segmented("Regular", "Adjusted");
    private final JComboBox<String> debitTitle = new JComboBox<>();
    private final JComboBox<String> creditTitle = new JComboBox<>();
    private final Chip debitChip = new Chip();
    private final Chip creditChip = new Chip();
    private final JTextField amount = new JTextField("0.00");

    public static Map<String, String> defaultAccounts() {
        return AccountCatalog.standardAccounts();
    }

    public static Result show(Frame owner) {
        return show(owner, defaultAccounts(), "\u20B1", "PHP");
    }

    public static Result show(Frame owner, Map<String, String> accounts) {
        return show(owner, accounts, "\u20B1", "PHP");
    }

    public static Result show(Frame owner, Map<String, String> accounts, String currencySymbol, String currencyCode) {
        AddEntryDialog d = new AddEntryDialog(owner, accounts, currencySymbol, currencyCode);
        d.setVisible(true);
        return d.result;
    }

    private AddEntryDialog(Frame owner, Map<String, String> accounts, String currencySymbol, String currencyCode) {
        super(owner, true);
        this.accounts = accounts;
        this.currencySymbol = (currencySymbol == null || currencySymbol.isBlank()) ? "\u20B1" : currencySymbol;
        this.currencyCode = (currencyCode == null || currencyCode.isBlank()) ? "PHP" : currencyCode;
        setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CREAM);
        root.add(header(), BorderLayout.NORTH);
        root.add(body(), BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        root.setBorder(BorderFactory.createLineBorder(FOREST, 1));
        setContentPane(root);

        setSize(640, 700);
        setLocationRelativeTo(owner);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                try {
                    setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 22, 22));
                } catch (UnsupportedOperationException ignored) { }
            }
        });

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) { description.requestFocusInWindow(); }
        });
    }

    private JComponent header() {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, FOREST, getWidth(), getHeight(), FOREST_LIGHT));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        h.setOpaque(false);
        h.setBorder(BorderFactory.createEmptyBorder(18, 26, 18, 18));

        JLabel title = new JLabel("Add Journal Entry");
        title.setFont(new Font("Georgia", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Record a new double-entry transaction");
        sub.setFont(BASE);
        sub.setForeground(new Color(0xB7D3CB));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(title);
        text.add(Box.createVerticalStrut(3));
        text.add(sub);
        h.add(text, BorderLayout.CENTER);

        JButton close = new JButton(Symbols.close(16, Color.WHITE));
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        close.setFocusPainted(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.addActionListener(e -> dispose());
        JPanel closeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeWrap.setOpaque(false);
        closeWrap.add(close);
        h.add(closeWrap, BorderLayout.EAST);

        final Point[] start = {null};
        h.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                Point loc = getLocation();
                start[0] = new Point(e.getXOnScreen() - loc.x, e.getYOnScreen() - loc.y);
            }
        });
        h.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (start[0] == null) return;
                setLocation(e.getXOnScreen() - start[0].x, e.getYOnScreen() - start[0].y);
            }
        });
        return h;
    }

    private JComponent body() {
        JPanel b = new JPanel();
        b.setOpaque(false);
        b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
        b.setBorder(BorderFactory.createEmptyBorder(20, 26, 6, 26));

        b.add(section("DATE  ·  today or earlier", datePicker));

        styleField(description);
        b.add(Box.createVerticalStrut(14));
        b.add(section("DESCRIPTION", description));

        JLabel hint = new JLabel("<html>Adjusted = goes to the ADJUSTMENTS columns of the 12-Column Worksheet, not the Ledger.</html>");
        hint.setFont(BASE.deriveFont(Font.ITALIC, 11.5f));
        hint.setForeground(MUTED);
        JPanel typeBox = new JPanel(new BorderLayout(0, 6));
        typeBox.setOpaque(false);
        typeBox.add(entryType, BorderLayout.NORTH);
        typeBox.add(hint, BorderLayout.CENTER);
        b.add(Box.createVerticalStrut(14));
        b.add(section("ENTRY TYPE", typeBox));

        fillAccounts(debitTitle, debitChip);
        fillAccounts(creditTitle, creditChip);
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
        cards.setOpaque(false);
        cards.add(card("DEBIT", "DR", JADE, debitTitle, debitChip));
        cards.add(card("CREDIT", "CR", FOREST, creditTitle, creditChip));
        b.add(Box.createVerticalStrut(16));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.add(cards);

        JLabel peso = new JLabel(currencySymbol);
        peso.setFont(new Font("Segoe UI", Font.BOLD, 17));
        peso.setForeground(JADE);
        amount.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 10));
        amount.setFont(new Font("Segoe UI", Font.BOLD, 16));
        amount.setForeground(INK);
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        amount.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { amount.selectAll(); }
        });
        RoundedPanel amt = new RoundedPanel(Color.WHITE, LINE, 10);
        amt.setLayout(new BorderLayout());
        peso.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        amt.add(peso, BorderLayout.WEST);
        amt.add(amount, BorderLayout.CENTER);
        amount.setOpaque(false);
        b.add(Box.createVerticalStrut(16));
        b.add(section("AMOUNT (" + currencyCode.toUpperCase(Locale.ROOT) + ")", amt));

        return b;
    }

    private void fillAccounts(JComboBox<String> box, Chip chip) {
        box.addItem(PLACEHOLDER);
        accounts.keySet().forEach(box::addItem);
        styleCombo(box);
        box.addActionListener(e -> {
            String t = (String) box.getSelectedItem();
            chip.setType(accounts.get(t));
        });
    }

    private JComponent card(String name, String badge, Color accent, JComboBox<String> combo, Chip chip) {
        RoundedPanel p = new RoundedPanel(Color.WHITE, LINE, 14);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 16, 14));

        JLabel pill = new JLabel(badge, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pill.setFont(LABEL);
        pill.setForeground(Color.WHITE);
        pill.setPreferredSize(new Dimension(34, 22));
        JLabel title = new JLabel(name);
        title.setFont(new Font("Georgia", Font.BOLD, 16));
        title.setForeground(accent);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(pill);
        top.add(title);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(top);
        p.add(Box.createVerticalStrut(12));
        p.add(section("ACCOUNT TITLE", combo));
        p.add(Box.createVerticalStrut(12));
        p.add(section("ACCOUNT TYPE  ·  set by the title", chip));
        return p;
    }

    private JComponent footer() {
        JPanel f = new JPanel(new BorderLayout());
        f.setOpaque(false);
        f.setBorder(BorderFactory.createEmptyBorder(8, 26, 20, 26));

        JButton cancel = pill("Cancel", Color.WHITE, JADE, LINE);
        JButton ok = pill("Save Entry", JADE, Color.WHITE, JADE);
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> submit());
        getRootPane().setDefaultButton(ok);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.add(cancel);
        btns.add(ok);
        f.add(btns, BorderLayout.EAST);
        return f;
    }

    private void submit() {
        LocalDate date = datePicker.getSelectedDate();
        if (date == null) {
            showValidationPopup("Please choose a valid date from the calendar.", datePicker);
            return;
        }
        if (date.isAfter(LocalDate.now())) {
            showValidationPopup("Date cannot be in the future. Please select today or an earlier date.", datePicker);
            return;
        }
        if (description.getText().isBlank()) {
            showValidationPopup("Description cannot be empty. Please enter a transaction description.", description);
            return;
        }

        String d = (String) debitTitle.getSelectedItem();
        String c = (String) creditTitle.getSelectedItem();
        if (d == null || PLACEHOLDER.equals(d)) {
            showValidationPopup("Debit Account Title is empty. Please choose a Debit account.", debitTitle);
            return;
        }
        if (c == null || PLACEHOLDER.equals(c)) {
            showValidationPopup("Credit Account Title is empty. Please choose a Credit account.", creditTitle);
            return;
        }
        if (d.equals(c)) {
            showValidationPopup("Debit and Credit accounts must be different.", creditTitle);
            return;
        }

        String rawAmount = amount.getText().replace(",", "").trim();
        if (rawAmount.isEmpty()) {
            showValidationPopup("Amount is empty. Please enter a valid positive number.", amount);
            return;
        }

        BigDecimal money;
        try {
            money = new BigDecimal(rawAmount);
        } catch (NumberFormatException ex) {
            showValidationPopup("Amount is invalid. Please enter a valid number (for example: 1500.00).", amount);
            return;
        }
        if (money.signum() <= 0) {
            showValidationPopup("Amount must be greater than 0.", amount);
            return;
        }
        if (money.stripTrailingZeros().scale() > 2) {
            showValidationPopup("Amount can have at most 2 decimal places.", amount);
            return;
        }
        if (money.compareTo(new BigDecimal("999999999999.99")) > 0) {
            showValidationPopup("Amount is too large.", amount);
            return;
        }

        String dType = AccountCatalog.categoryOfAccount(d);
        String cType = AccountCatalog.categoryOfAccount(c);
        JournalEntry checkDraft = new JournalEntry(date.toString(), description.getText().trim())
                .addLine(d, dType, "Debit", money.doubleValue())
                .addLine(c, cType, "Credit", money.doubleValue());
        checkDraft.entryType = entryType.getSelected();
        java.util.List<String> errors = JournalValidator.validate(checkDraft);
        if (!errors.isEmpty()) {
            showValidationPopup(String.join("\n", errors), description);
            return;
        }

        result = new Result(date, description.getText().trim(), entryType.getSelected(), d, c, money.doubleValue());
        dispose();
    }

    private void showValidationPopup(String message, JComponent focusTarget) {
        JDialog popup = new JDialog(this, "Cannot Add Entry", true);
        popup.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        popup.setResizable(false);

        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JLabel iconLabel = new JLabel(Symbols.warning(30, RED));
        iconLabel.setVerticalAlignment(SwingConstants.TOP);

        JTextArea msgArea = new JTextArea("Entry cannot be added:\n" + message);
        msgArea.setFont(BASE);
        msgArea.setForeground(INK);
        msgArea.setBackground(Color.WHITE);
        msgArea.setEditable(false);
        msgArea.setLineWrap(true);
        msgArea.setWrapStyleWord(true);
        msgArea.setBorder(null);
        msgArea.setPreferredSize(new Dimension(310, 68));

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);
        center.add(iconLabel, BorderLayout.WEST);
        center.add(msgArea, BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        JButton okBtn = pill("OK", JADE, Color.WHITE, JADE);
        JButton cancelBtn = pill("Cancel", Color.WHITE, JADE, LINE);
        okBtn.setPreferredSize(new Dimension(92, 34));
        cancelBtn.setPreferredSize(new Dimension(92, 34));

        okBtn.addActionListener(e -> {
            popup.dispose();
            if (focusTarget != null) focusTarget.requestFocusInWindow();
        });
        cancelBtn.addActionListener(e -> {
            popup.dispose();
            this.result = null;
            this.dispose();
        });

        btnRow.add(okBtn);
        btnRow.add(cancelBtn);
        panel.add(btnRow, BorderLayout.SOUTH);

        popup.getRootPane().setDefaultButton(okBtn);
        popup.setContentPane(panel);
        popup.pack();
        popup.setLocationRelativeTo(this);
        popup.setVisible(true);
    }

    static class CalendarDateField extends JPanel {
        private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("MMMM d, yyyy (yyyy-MM-dd)", Locale.ENGLISH);
        private final LocalDate today = LocalDate.now();
        private final LocalDate minDate = today.minusYears(20);
        private LocalDate selectedDate = today;
        private final JTextField displayField = new JTextField();
        private final JButton calBtn = new JButton(Symbols.calendar(20, JADE));
        private JDialog calendarWindow;
        private long closedAt;

        CalendarDateField() {
            setLayout(new BorderLayout());
            setOpaque(false);

            RoundedPanel box = new RoundedPanel(Color.WHITE, LINE, 10);
            box.setLayout(new BorderLayout());

            displayField.setFont(BASE);
            displayField.setForeground(INK);
            displayField.setEditable(false);
            displayField.setOpaque(false);
            displayField.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 8));
            displayField.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            calBtn.setContentAreaFilled(false);
            calBtn.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 12));
            calBtn.setFocusPainted(false);
            calBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            box.add(displayField, BorderLayout.CENTER);
            box.add(calBtn, BorderLayout.EAST);
            add(box, BorderLayout.CENTER);

            setSelectedDate(today);

            MouseAdapter openPopup = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { toggleCalendar(); }
            };
            displayField.addMouseListener(openPopup);
            calBtn.addActionListener(e -> toggleCalendar());
        }

        LocalDate getSelectedDate() { return selectedDate; }

        void setSelectedDate(LocalDate d) {
            if (d == null) return;
            if (d.isAfter(today)) d = today;
            if (d.isBefore(minDate)) d = minDate;
            this.selectedDate = d;
            displayField.setText(d.format(DISPLAY_FMT));
        }

        private boolean calendarOpen() {
            return calendarWindow != null && calendarWindow.isVisible();
        }

        private void closeCalendar() {
            if (calendarWindow == null) return;
            JDialog w = calendarWindow;
            calendarWindow = null;
            closedAt = System.currentTimeMillis();
            w.dispose();
        }

        private void toggleCalendar() {
            if (calendarOpen()) { closeCalendar(); return; }
            if (System.currentTimeMillis() - closedAt < 300) return;
            showCalendarPopup();
        }

        private void showCalendarPopup() {
            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog popup = new JDialog(owner);
            popup.setUndecorated(true);
            popup.setFocusableWindowState(true);
            popup.getRootPane().setBorder(BorderFactory.createLineBorder(FOREST, 1));
            popup.getRootPane().registerKeyboardAction(e -> closeCalendar(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
            popup.addWindowFocusListener(new WindowAdapter() {
                @Override public void windowLostFocus(WindowEvent e) {
                    if (calendarWindow == popup) closeCalendar();
                }
            });

            JPanel calPanel = new JPanel(new BorderLayout(0, 8));
            calPanel.setBackground(Color.WHITE);
            calPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            calPanel.setPreferredSize(new Dimension(310, 275));

            final YearMonth[] viewing = {YearMonth.from(selectedDate)};

            JPanel nav = new JPanel(new BorderLayout(6, 0));
            nav.setOpaque(false);

            JButton prevBtn = new JButton(Symbols.arrowLeft(14, FOREST));
            JButton nextBtn = new JButton(Symbols.arrowRight(14, FOREST));
            prevBtn.setDisabledIcon(Symbols.arrowLeft(14, LINE));
            nextBtn.setDisabledIcon(Symbols.arrowRight(14, LINE));
            for (JButton b : new JButton[]{prevBtn, nextBtn}) {
                b.setFont(BOLD.deriveFont(11f));
                b.setForeground(FOREST);
                b.setBackground(FIELD_OFF);
                b.setFocusPainted(false);
                b.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            JComboBox<String> monthCombo = new JComboBox<>();
            for (int m = 1; m <= 12; m++) {
                monthCombo.addItem(java.time.Month.of(m).getDisplayName(TextStyle.FULL, Locale.ENGLISH));
            }
            JComboBox<Integer> yearCombo = new JComboBox<>();
            for (int y = today.getYear(); y >= minDate.getYear(); y--) {
                yearCombo.addItem(y);
            }

            JPanel centerSelect = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            centerSelect.setOpaque(false);
            centerSelect.add(monthCombo);
            centerSelect.add(yearCombo);

            nav.add(prevBtn, BorderLayout.WEST);
            nav.add(centerSelect, BorderLayout.CENTER);
            nav.add(nextBtn, BorderLayout.EAST);
            calPanel.add(nav, BorderLayout.NORTH);

            JPanel grid = new JPanel(new GridLayout(7, 7, 3, 3));
            grid.setOpaque(false);
            calPanel.add(grid, BorderLayout.CENTER);

            JButton todayBtn = new JButton("Select Today (" + today + ")");
            todayBtn.setFont(LABEL);
            todayBtn.setForeground(JADE);
            todayBtn.setBackground(FIELD_OFF);
            todayBtn.setFocusPainted(false);
            todayBtn.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            todayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            todayBtn.addActionListener(e -> {
                setSelectedDate(today);
                closeCalendar();
            });
            calPanel.add(todayBtn, BorderLayout.SOUTH);

            final boolean[] updating = {false};
            Runnable rebuildGrid = () -> {
                updating[0] = true;
                monthCombo.setSelectedIndex(viewing[0].getMonthValue() - 1);
                yearCombo.setSelectedItem(viewing[0].getYear());
                updating[0] = false;

                prevBtn.setEnabled(viewing[0].isAfter(YearMonth.from(minDate)));
                nextBtn.setEnabled(viewing[0].isBefore(YearMonth.from(today)));

                grid.removeAll();
                String[] dow = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
                for (String d : dow) {
                    JLabel lbl = new JLabel(d, SwingConstants.CENTER);
                    lbl.setFont(LABEL);
                    lbl.setForeground(MUTED);
                    grid.add(lbl);
                }

                LocalDate firstOfMonth = viewing[0].atDay(1);
                int startOffset = firstOfMonth.getDayOfWeek() == DayOfWeek.SUNDAY ? 0 : firstOfMonth.getDayOfWeek().getValue();
                for (int i = 0; i < startOffset; i++) {
                    grid.add(new JLabel(""));
                }

                int daysInMonth = viewing[0].lengthOfMonth();
                for (int dayNum = 1; dayNum <= daysInMonth; dayNum++) {
                    LocalDate cellDate = viewing[0].atDay(dayNum);
                    boolean disabled = cellDate.isAfter(today) || cellDate.isBefore(minDate);
                    boolean isSelected = cellDate.equals(selectedDate);

                    JButton dayBtn = new JButton(String.valueOf(dayNum));
                    dayBtn.setFont(isSelected ? BOLD : BASE.deriveFont(12f));
                    dayBtn.setMargin(new Insets(1, 1, 1, 1));
                    dayBtn.setFocusPainted(false);
                    dayBtn.setEnabled(!disabled);

                    if (isSelected) {
                        dayBtn.setBackground(JADE);
                        dayBtn.setForeground(Color.WHITE);
                    } else if (cellDate.equals(today)) {
                        dayBtn.setBackground(FIELD_OFF);
                        dayBtn.setForeground(JADE);
                    } else {
                        dayBtn.setBackground(Color.WHITE);
                        dayBtn.setForeground(disabled ? MUTED : INK);
                    }

                    dayBtn.addActionListener(ev -> {
                        setSelectedDate(cellDate);
                        closeCalendar();
                    });
                    grid.add(dayBtn);
                }

                while (grid.getComponentCount() < 49) {
                    grid.add(new JLabel(""));
                }
                grid.revalidate();
                grid.repaint();
            };

            prevBtn.addActionListener(e -> {
                viewing[0] = viewing[0].minusMonths(1);
                rebuildGrid.run();
            });
            nextBtn.addActionListener(e -> {
                if (viewing[0].isBefore(YearMonth.from(today))) {
                    viewing[0] = viewing[0].plusMonths(1);
                    rebuildGrid.run();
                }
            });
            monthCombo.addActionListener(e -> {
                if (updating[0]) return;
                int y = (Integer) yearCombo.getSelectedItem();
                int m = monthCombo.getSelectedIndex() + 1;
                YearMonth ym = YearMonth.of(y, m);
                if (ym.isAfter(YearMonth.from(today))) ym = YearMonth.from(today);
                viewing[0] = ym;
                rebuildGrid.run();
            });
            yearCombo.addActionListener(e -> {
                if (updating[0]) return;
                int y = (Integer) yearCombo.getSelectedItem();
                int m = monthCombo.getSelectedIndex() + 1;
                YearMonth ym = YearMonth.of(y, m);
                if (ym.isAfter(YearMonth.from(today))) ym = YearMonth.from(today);
                viewing[0] = ym;
                rebuildGrid.run();
            });

            rebuildGrid.run();
            popup.setContentPane(calPanel);
            popup.pack();
            Point at = getLocationOnScreen();
            Rectangle screen = getGraphicsConfiguration().getBounds();
            int x = Math.max(screen.x, Math.min(at.x, screen.x + screen.width - popup.getWidth()));
            int y = at.y + getHeight() + 2;
            if (y + popup.getHeight() > screen.y + screen.height) y = Math.max(screen.y, at.y - popup.getHeight() - 2);
            popup.setLocation(x, y);
            calendarWindow = popup;
            popup.setVisible(true);
        }
    }

    private static JComponent section(String label, JComponent comp) {
        JLabel l = new JLabel(label);
        l.setFont(LABEL);
        l.setForeground(JADE);
        JPanel p = new JPanel(new BorderLayout(0, 6)) {
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private static void styleField(JTextField f) {
        f.setFont(BASE);
        f.setForeground(INK);
        f.setCaretColor(JADE);
        f.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(LINE, 10),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
    }

    private static void styleCombo(JComboBox<?> c) {
        c.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(Symbols.arrowDown(14, JADE));
                b.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 12));
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean f) { }
        });
        c.setFont(BASE);
        c.setBackground(Color.WHITE);
        c.setBorder(new RoundBorder(LINE, 10));
        c.setPreferredSize(new Dimension(10, 40));
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i,
                                                                    boolean sel, boolean foc) {
                super.getListCellRendererComponent(l, v, i, sel, foc);
                setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
                boolean ph = PLACEHOLDER.equals(v);
                setBackground(sel ? JADE : Color.WHITE);
                setForeground(sel ? Color.WHITE : (ph ? MUTED : INK));
                return this;
            }
        });
    }

    private static JButton pill(String text, Color bg, Color fg, Color border) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getModel().isRollover() ? (bg == Color.WHITE ? FIELD_OFF : FOREST) : bg;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(BOLD);
        b.setForeground(fg);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(120, 40));
        return b;
    }

    static class RoundBorder implements Border {
        final Color color; final int arc;
        RoundBorder(Color color, int arc) { this.color = color; this.arc = arc; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(2, 2, 2, 2); }
        @Override public boolean isBorderOpaque() { return false; }
    }

    static class RoundedPanel extends JPanel {
        final Color fill, line; final int arc;
        RoundedPanel(Color fill, Color line, int arc) {
            this.fill = fill; this.line = line; this.arc = arc;
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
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

    static class Chip extends JLabel {
        Chip() {
            super("\u2014");
            setFont(BOLD);
            setForeground(MUTED);
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        }
        void setType(String type) {
            boolean has = type != null;
            setText(has ? type : "\u2014");
            setForeground(has ? JADE : MUTED);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(FIELD_OFF);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Segmented extends JPanel {
        private final ButtonGroup group = new ButtonGroup();
        Segmented(String... options) {
            setLayout(new GridLayout(1, options.length, 4, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            boolean first = true;
            for (String o : options) {
                JToggleButton t = new JToggleButton(o) {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (isSelected()) {
                            g2.setColor(JADE);
                            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        } else if (getModel().isRollover()) {
                            g2.setColor(FIELD_OFF);
                            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        }
                        g2.dispose();
                        setForeground(isSelected() ? Color.WHITE : FOREST);
                        super.paintComponent(g);
                    }
                };
                t.setFont(BOLD);
                t.setContentAreaFilled(false);
                t.setBorderPainted(false);
                t.setFocusPainted(false);
                t.setRolloverEnabled(true);
                t.setActionCommand(o);
                t.setPreferredSize(new Dimension(10, 34));
                t.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                group.add(t);
                add(t);
                if (first) { t.setSelected(true); first = false; }
            }
        }
        String getSelected() { return group.getSelection().getActionCommand(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
