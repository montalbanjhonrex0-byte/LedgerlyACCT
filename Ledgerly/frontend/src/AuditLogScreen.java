
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

class AuditLogScreen {
    private final LedgerlyAccounting app;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;

    AuditLogScreen(LedgerlyAccounting app) {
        this.app = app;
    }

    JPanel build() {
        JPanel p = app.card();

        p.add(app.label(
            "System Audit Trail & Ledger History",
            14, true, INK
        ), BorderLayout.NORTH);

        DefaultTableModel m = app.model(
            "TIMESTAMP", "USER", "ACTION", "REF", "DETAILS"
        );

        for (AuditRecord r : app.store.getAuditLog(app.current.email)) {
            m.addRow(new Object[]{
                r.timestamp,
                r.user,
                r.action,
                r.ref,
                r.details
            });
        }

        if (m.getRowCount() == 0) {
            m.addRow(new Object[]{
                "—", "—",
                "No audit actions recorded yet",
                "—", "—"
            });
        }

        JTable t = app.table(m);
        t.getColumnModel().getColumn(0).setPreferredWidth(140);
        t.getColumnModel().getColumn(1).setPreferredWidth(170);
        t.getColumnModel().getColumn(2).setPreferredWidth(130);
        t.getColumnModel().getColumn(3).setPreferredWidth(90);
        t.getColumnModel().getColumn(4).setPreferredWidth(420);

        p.add(new JScrollPane(t), BorderLayout.CENTER);

        p.add(app.label(
            "Audit records cannot be edited or deleted. Void entries keep their original record and add a VOID_ENTRY record.",
            11, false, MUTED
        ), BorderLayout.SOUTH);

        return p;
    }
}
