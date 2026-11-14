import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;

/** Dashboard tab and CSV export (moved out of LedgerlyAccounting). */
class DashboardScreen {
    private final LedgerlyAccounting app;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;

    DashboardScreen(LedgerlyAccounting app) { this.app = app; }

    void exportActiveBookToCSV() {
        if (app.activeBook == null) {
            app.error("Please open or select a workbook to export.");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Export Workbook to CSV");
        fileChooser.setSelectedFile(new File(app.activeBook.name.replaceAll("\\s+", "_") + "_export.csv"));

        if (fileChooser.showSaveDialog(app) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                pw.println("Date,Account Title,Type,Side,Amount,Description,Entry Type,Status");   // CHANGED: + Entry Type, Status
                for (BookEntry e : app.activeBook.entries) {
                    pw.printf("\"%s\",\"%s\",\"%s\",\"%s\",%.2f,\"%s\",\"%s\",\"%s\"\n",
                            e.date,
                            e.account,
                            e.type,
                            e.entrySide,
                            e.amount,
                            e.description != null ? e.description : "",
                            e.adjusting ? "Adjusted" : "Regular",   // CHANGED
                            e.voided ? "VOID" : "Posted"            // CHANGED
                    );
                }
                JOptionPane.showMessageDialog(app, "Workbook successfully exported to:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                app.error("Failed to export records: " + ex.getMessage());
            }
        }
    }

    JPanel build() {
        JPanel wrap = new JPanel(new BorderLayout(0, 16));
        wrap.setBackground(CREAM);

        java.util.List<TransactionBook> books = app.store.getBooks();

        JPanel actionHeader = new JPanel(new BorderLayout());
        actionHeader.setBackground(Color.WHITE);
        actionHeader.setBorder(new CompoundBorder(new LineBorder(new Color(229, 235, 228)), new EmptyBorder(16, 20, 16, 20)));
        
        JLabel dashTitle = app.label("Dashboard Workbooks", 16, true, INK);
        actionHeader.add(dashTitle, BorderLayout.WEST);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);
        
        JButton exportReportsBtn = app.button("Export Reports ›", this::exportActiveBookToCSV, false);
        JButton addNewBtn = app.button("+ Create Workbook", app.workbooks::newTransaction, true);

        rightActions.add(exportReportsBtn);
        rightActions.add(addNewBtn);
        actionHeader.add(rightActions, BorderLayout.EAST);
        wrap.add(actionHeader, BorderLayout.NORTH);

        JPanel tableCard = app.card();
        JPanel tableHead = new JPanel(new BorderLayout());
        tableHead.setBackground(Color.WHITE);
        tableHead.add(app.label("All Workbooks & Financial Logs", 14, true, INK), BorderLayout.WEST);
        tableHead.add(app.button("Refresh", app::showMain, false), BorderLayout.EAST);
        tableCard.add(tableHead, BorderLayout.NORTH);

        DefaultTableModel m = app.model("WORKBOOK NAME", "CREATED AT", "LAST UPDATED", "ENTRIES", "STATUS");
        for (TransactionBook b : books) {
            m.addRow(new Object[]{b.name, b.createdAt, b.updatedAt, b.entries.size(), "Active"});
        }
        if (books.isEmpty()) m.addRow(new Object[]{"No workbooks created yet", "—", "—", "0", "Get Started"});

        JTable t = app.table(m);
        
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        t.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = t.rowAtPoint(e.getPoint());
                if (row >= 0 && row < books.size() && e.getClickCount() == 2) app.workbooks.openBook(books.get(row));
            }
        });
        tableCard.add(new JScrollPane(t), BorderLayout.CENTER);

        // NEW: pressing the Delete key on a selected row also deletes it
        t.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent e) {
                int row = t.getSelectedRow();
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DELETE && row >= 0 && row < books.size())
                    app.workbooks.deleteBook(books.get(row));
            }
        });

        // ===== NEW: bottom bar with hint text (left) and Delete button (right) =====
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(Color.WHITE);
        bottomBar.setBorder(new EmptyBorder(8, 0, 0, 0));
        bottomBar.add(app.label("Double-click any workbook row to open and edit journal entries.", 11, false, MUTED), BorderLayout.WEST);

        JButton deleteBtn = app.dangerButton("Delete Selected Workbook", () -> {
            int row = t.getSelectedRow();
            if (books.isEmpty() || row < 0 || row >= books.size()) {
                app.error("Please click a workbook row first, then press Delete.");
                return;
            }
            app.workbooks.deleteBook(books.get(row));
        });
        bottomBar.add(deleteBtn, BorderLayout.EAST);
        tableCard.add(bottomBar, BorderLayout.SOUTH);
        // ===== END NEW =====

        wrap.add(tableCard, BorderLayout.CENTER);
        return wrap;
    }
}
