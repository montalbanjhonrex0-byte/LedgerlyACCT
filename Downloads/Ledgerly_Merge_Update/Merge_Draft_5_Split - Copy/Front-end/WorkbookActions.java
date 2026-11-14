import javax.swing.*;
import java.awt.*;
import java.io.File;

/** New, open and delete a workbook (transaction file). */
class WorkbookActions {
    private final LedgerlyAccounting app;
    private static final Color INK = LedgerlyAccounting.INK;

    WorkbookActions(LedgerlyAccounting app) { this.app = app; }

    // ===== NEW: delete one workbook (asks first, then removes the file) =====
    void deleteBook(TransactionBook book) {
        int ok = JOptionPane.showConfirmDialog(app,
                "Delete \"" + book.name + "\"?\nThis cannot be undone.",
                "Delete Workbook", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        File f = app.store.bookFile(book.id);
        if (f.exists() && !f.delete()) {
            app.error("Could not delete this workbook.");
            return;
        }
        if (app.activeBook != null && app.activeBook.id.equals(book.id)) app.activeBook = null;
        app.activeTab = "Dashboard";   // go back to the list after deleting
        app.showMain();
    }

    void newTransaction() {
        JTextField name=app.field();
        name.setText("Transaction " + (app.store.getBooks().size()+1));
        JPanel form=new JPanel(new BorderLayout(0,8));
        form.add(app.label("Transaction / workbook name",12,true,INK),BorderLayout.NORTH);
        form.add(name,BorderLayout.CENTER);
        if(JOptionPane.showConfirmDialog(app,form,"New Transaction",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        String n=name.getText().trim();
        if(n.isEmpty()){app.error("Enter a transaction name.");return;}
        app.activeBook=new TransactionBook(n);
        app.store.saveBook(app.activeBook);
        app.activeTab="Journal";
        app.showMain();
    }
    void openBook(TransactionBook book) {
        app.activeBook=app.store.readBook(app.store.bookFile(book.id));
        if(app.activeBook==null){app.error("Could not open this transaction.");return;}
        app.activeTab="Journal";
        app.showMain();
    }
}
