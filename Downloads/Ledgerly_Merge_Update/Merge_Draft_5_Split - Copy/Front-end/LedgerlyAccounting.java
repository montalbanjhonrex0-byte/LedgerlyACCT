import javax.swing.*;
import java.text.DecimalFormat;

/** Main application entry point and shared application state. */
public class LedgerlyAccounting extends LedgerlyUi {
    User current;
    TransactionBook activeBook;
    String activeTab = "Dashboard";

    DataStore store;
    java.util.Map<String, User> users = new java.util.LinkedHashMap<>();
    final java.util.Map<String, CurrencyInfo> countries = Countries.all();
    final DecimalFormat fmt = new DecimalFormat("#,##0.00");
    final WorkbookActions workbooks = new WorkbookActions(this);
    final JournalBackend backend = new JournalBackend(this);

    final AuthScreens auth = new AuthScreens(this);
    final MainLayout mainLayout = new MainLayout(this);
    final DashboardScreen dashboardScreen = new DashboardScreen(this);
    final JournalScreen journalScreen = new JournalScreen(this);
    final LedgerScreen ledgerScreen = new LedgerScreen(this);
    final WorksheetScreen worksheetScreen = new WorksheetScreen(this);

    LedgerlyAccounting() {
        super("Ledgerly | Accounting Workspace");
        store = new DataStore(this);
        store.loadUsers();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new java.awt.Dimension(950, 650));
        setLocationRelativeTo(null);
        backend.start();
    }

    void showLogin() { auth.showLogin(); }
    void showMain() { mainLayout.show(); }
    JPanel dashboard() { return dashboardScreen.build(); }
    JPanel journal() { return journalScreen.build(); }
    JPanel ledger() { return ledgerScreen.build(); }
    JPanel columnar12() { return worksheetScreen.build(); }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LedgerlyAccounting app = new LedgerlyAccounting();
            app.setVisible(true);
            app.showLogin();
        });
    }
}
