import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

final class LedgerSection {
    private LedgerSection() {}

    static final Color NAVY = new Color(23, 63, 60);
    static final Color INK = new Color(32, 59, 58);
    static final Color LINE = new Color(215, 224, 216);
    static final Color GOLD = new Color(201, 163, 78);
    static final Color TABLE_HEADER_COLOR = new Color(28, 114, 105);

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    static JPanel createPage() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Color.WHITE);
        page.setBorder(new EmptyBorder(18, 20, 22, 20));
        return page;
    }

    static Component gap() { return Box.createVerticalStrut(28); }

    static JPanel create(String title, List<Object[]> rows, String symbol) {

        JPanel section = new JPanel(new BorderLayout(0, 10));
        section.setBackground(Color.WHITE);
        section.setBorder(new CompoundBorder(
                new LineBorder(LINE, 1),
                new EmptyBorder(14, 14, 14, 14)
        ));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(NAVY);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBackground(Color.WHITE);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel goldRule = new JPanel();
        goldRule.setBackground(GOLD);
        goldRule.setPreferredSize(new Dimension(58, 3));
        goldRule.setMaximumSize(new Dimension(58, 3));
        goldRule.setAlignmentX(Component.LEFT_ALIGNMENT);

        titlePanel.add(heading);
        titlePanel.add(Box.createVerticalStrut(7));
        titlePanel.add(goldRule);

        LedgerTableModel model = new LedgerTableModel(rows, symbol);
        JTable table = new JTable(model);
        styleTable(table);

        int wanted = 32 + model.getRowCount() * 38 + 2;
        int tableHeight = Math.max(230, Math.min(430, wanted));

        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setPreferredSize(new Dimension(10, tableHeight));
        tablePane.setBorder(new LineBorder(LINE, 1));
        tablePane.getViewport().setBackground(Color.WHITE);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(Color.WHITE);
        content.add(tablePane, BorderLayout.CENTER);

        section.add(titlePanel, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);

        int sectionHeight = tableHeight + 100;
        section.setPreferredSize(new Dimension(1200, sectionHeight));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, sectionHeight));

        return section;
    }

    private static void styleTable(JTable table) {

        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.setForeground(INK);
        table.setRowHeight(38);
        table.setShowGrid(true);
        table.setGridColor(LINE);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(229, 239, 233));
        table.setSelectionForeground(NAVY);
        table.setCellSelectionEnabled(true);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(10, 32));
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setForeground(Color.WHITE);
        header.setBackground(TABLE_HEADER_COLOR);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int column) {

                super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column);

                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                setBackground(TABLE_HEADER_COLOR);
                setForeground(Color.WHITE);
                setFont(new Font("SansSerif", Font.BOLD, 12));
                setBorder(new MatteBorder(1, 1, 1, 1, LINE));

                return this;
            }
        };

        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);
        }

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int column) {

                super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column);

                LedgerTableModel model = (LedgerTableModel) t.getModel();
                boolean summaryRow = row >= model.getTransactionCount();

                setForeground(summaryRow ? Color.BLACK : INK);
                setBackground(selected ? t.getSelectionBackground() : Color.WHITE);
                setFont(new Font("SansSerif", summaryRow ? Font.BOLD : Font.PLAIN, 14));
                setBorder(new EmptyBorder(0, 4, 0, 12));
                setHorizontalAlignment(SwingConstants.LEFT);

                return this;
            }
        };

        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setPreferredWidth(110);   // Date
        columns.getColumn(1).setPreferredWidth(450);   // Explanation
        columns.getColumn(2).setPreferredWidth(140);   // Debit
        columns.getColumn(3).setPreferredWidth(140);   // Credit
    }

    private static class LedgerTableModel extends AbstractTableModel {

        private final String[] columns = {"DATE", "EXPLANATION", "DEBIT", "CREDIT"};
        private final List<Object[]> transactions = new ArrayList<>();
        private final String symbol;

        LedgerTableModel(List<Object[]> rows, String symbol) {
            this.symbol = symbol;
            for (Object[] row : rows) transactions.add(row.clone());
        }

        int getTransactionCount() { return transactions.size(); }
        @Override public int getRowCount() { return transactions.size() + 2; }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public boolean isCellEditable(int row, int column) { return false; }

        @Override
        public Object getValueAt(int row, int column) {

            if (row < transactions.size()) {
                Object value = transactions.get(row)[column];
                if (column == 2 || column == 3) return MONEY.format((BigDecimal) value);
                return value;
            }

            BigDecimal totalDebit = getTotal(2);
            BigDecimal totalCredit = getTotal(3);

            if (row == transactions.size()) {
                switch (column) {
                    case 1: return "TOTAL";
                    case 2: return money(totalDebit);
                    case 3: return money(totalCredit);
                    default: return "";
                }
            }

            BigDecimal difference = totalDebit.subtract(totalCredit);
            switch (column) {
                case 1: return "BALANCE";
                case 2: return difference.signum() > 0 ? money(difference) : "—";
                case 3: return difference.signum() < 0 ? money(difference.abs()) : "—";
                default: return "";
            }
        }

        private BigDecimal getTotal(int column) {
            BigDecimal total = BigDecimal.ZERO;
            for (Object[] transaction : transactions) total = total.add((BigDecimal) transaction[column]);
            return total;
        }

        private String money(BigDecimal amount) { return symbol + MONEY.format(amount); }
    }
}
