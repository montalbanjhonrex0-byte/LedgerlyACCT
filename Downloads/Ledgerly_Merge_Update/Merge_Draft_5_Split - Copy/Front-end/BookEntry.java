import java.io.Serializable;

/** One saved journal line (one debit OR one credit) inside a workbook. */
public class BookEntry implements Serializable {
    private static final long serialVersionUID = 1L;
    String date, account, description, type, entrySide;
    String entryId;
    double amount;
    // ===== START MERGED CODE (NEW ADDITION): Adjusted flag and VOID flag (old saved workbooks load with false) =====
    boolean adjusting;   // true = Adjusted entry: goes to the ADJUSTMENTS columns of the 12-Column Worksheet, NOT the Ledger
    boolean voided;      // true = VOID: stays in the Journal but is never counted
    // ===== END MERGED CODE (NEW ADDITION) =====
    BookEntry(String d, String a, String desc, String t, String side, double amt) {
        date=d; account=a; description=desc; type=t; entrySide=side; amount=amt;
    }
}
