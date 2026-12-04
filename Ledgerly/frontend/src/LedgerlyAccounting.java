import javax.swing.*;
import java.text.DecimalFormat;

public class LedgerlyAccounting extends LedgerlyUi {
    User current;
    TransactionBook activeBook;
    String activeTab = "Dashboard";

    DataStore store;
    java.util.Map<String, User> users = new java.util.LinkedHashMap<>();
    final java.util.Map<String, CurrencyInfo> countries = Countries.all();
    final DecimalFormat fmt = new DecimalFormat("#,##0.00");
    final WorkbookActions workbooks = new WorkbookActions(this);
    final JournalBackend backend = new JournalBackend(
            em -> users.containsKey(em),
            () -> current,
            () -> store.getBooks());

    final AuthScreens auth = new AuthScreens(this);
    final MainLayout mainLayout = new MainLayout(this);
    final DashboardScreen dashboardScreen = new DashboardScreen(this);
    final JournalScreen journalScreen = new JournalScreen(this);
    final LedgerScreen ledgerScreen = new LedgerScreen(this);
    final WorksheetScreen worksheetScreen = new WorksheetScreen(this);
    final AuditLogScreen auditLogScreen = new AuditLogScreen(this);

    LedgerlyAccounting() {
        super("Ledgerly | Accounting Workspace");
        store = new DataStore(new StoreContext() {
            public User currentUser() { return current; }
            public java.util.Map<String, User> users() { return users; }
            public void replaceUsers(java.util.Map<String, User> replacement) { users = replacement; }
        });
        store.loadUsers();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new java.awt.Dimension(950, 650));
        if (AuthStyle.LOGO != null) setIconImage(AuthStyle.LOGO);
        setLocationRelativeTo(null);
        backend.start();
    }

    void showLogin() { auth.showLogin(); }
    boolean restoreSession() {
        String em = store.readSession();
        if (em == null) return false;
        User u = users.get(em);
        if (u == null) { store.clearSession(); return false; }
        current = u; activeBook = null; activeTab = "Dashboard";
        showMain();
        return true;
    }
    void showMain() { mainLayout.show(); }
    JPanel dashboard() { return dashboardScreen.build(); }
    JPanel journal() { return journalScreen.build(); }
    JPanel ledger() { return ledgerScreen.build(); }
    JPanel auditLog() { return auditLogScreen.build();}
    JPanel columnar12() { return worksheetScreen.build(); }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LedgerlyAccounting app = new LedgerlyAccounting();
            app.setVisible(true);
            if (!app.restoreSession()) app.showLogin();
        });
    }
}
