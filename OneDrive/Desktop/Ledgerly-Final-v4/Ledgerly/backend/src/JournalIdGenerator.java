import java.util.Collection;

public class JournalIdGenerator {
    private int last = 0;

    public synchronized String next() {
        last++;
        return format(last);
    }

    public static String format(int number) {
        return String.format("JE-%03d", number);
    }

    public static int parse(String id) {
        if (id == null || !id.matches("(?i)JE-\\d+")) return -1;
        try { return Integer.parseInt(id.substring(3)); } catch (NumberFormatException e) { return -1; }
    }

    public synchronized void resumeFrom(Collection<String> existingIds) {
        for (String id : existingIds) last = Math.max(last, parse(id));
    }
}
