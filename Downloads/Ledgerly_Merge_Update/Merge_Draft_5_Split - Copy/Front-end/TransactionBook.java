import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.UUID;

/** A workbook (one transaction file) and its saved journal lines. */
public class TransactionBook implements Serializable {
    private static final long serialVersionUID = 1L;
    String id, name, createdAt, updatedAt;
    ArrayList<BookEntry> entries = new ArrayList<>();
    TransactionBook(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"));
        this.updatedAt = createdAt;
    }
    void touch() {
        updatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"));
    }
}
