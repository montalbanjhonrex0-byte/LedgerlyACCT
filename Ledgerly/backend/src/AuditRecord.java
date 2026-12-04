
class AuditRecord {
    final String timestamp, user, action, ref, details;

    AuditRecord(String timestamp, String user, String action, String ref, String details) {
        this.timestamp = timestamp;
        this.user = user;
        this.action = action;
        this.ref = ref == null ? "" : ref;
        this.details = details == null ? "" : details;
    }
}
