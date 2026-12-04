import java.io.Serializable;

public class BookEntry implements Serializable {
    private static final long serialVersionUID = 1L;
    String date, account, description, type, entrySide;
    String entryId;
    double amount;
    boolean adjusting;
    boolean voided;
    BookEntry(String d, String a, String desc, String t, String side, double amt) {
        date=d; account=a; description=desc; type=t; entrySide=side; amount=amt;
    }
}
