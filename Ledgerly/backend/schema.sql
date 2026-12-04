PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    email TEXT PRIMARY KEY COLLATE NOCASE,
    full_name TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    country TEXT,
    currency_code TEXT,
    currency_symbol TEXT,
    currency_name TEXT
);

CREATE TABLE IF NOT EXISTS workbooks (
    workbook_id TEXT PRIMARY KEY,
    user_email TEXT NOT NULL COLLATE NOCASE,
    workbook_name TEXT NOT NULL,
    created_at TEXT,
    updated_at TEXT,
    FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_workbooks_user_updated ON workbooks(user_email, updated_at);

CREATE TABLE IF NOT EXISTS journal_lines (
    line_id INTEGER PRIMARY KEY AUTOINCREMENT,
    workbook_id TEXT NOT NULL,
    entry_id TEXT,
    entry_date TEXT,
    account_name TEXT,
    description TEXT,
    account_type TEXT,
    entry_side TEXT,
    amount REAL NOT NULL,
    adjusting INTEGER NOT NULL DEFAULT 0,
    voided INTEGER NOT NULL DEFAULT 0,
    line_order INTEGER NOT NULL,
    FOREIGN KEY(workbook_id) REFERENCES workbooks(workbook_id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_journal_lines_workbook ON journal_lines(workbook_id, line_order);

CREATE TABLE IF NOT EXISTS app_metadata (
    meta_key TEXT PRIMARY KEY,
    meta_value TEXT
);
CREATE TABLE IF NOT EXISTS audit_log (
    audit_id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_email TEXT NOT NULL COLLATE NOCASE,
    logged_at TEXT NOT NULL,
    action TEXT NOT NULL,
    ref TEXT,
    details TEXT
);
CREATE INDEX IF NOT EXISTS idx_audit_log_user
ON audit_log(user_email, audit_id);

CREATE TRIGGER IF NOT EXISTS audit_log_no_update
BEFORE UPDATE ON audit_log
BEGIN
    SELECT RAISE(ABORT, 'Audit records cannot be edited');
END;

CREATE TRIGGER IF NOT EXISTS audit_log_no_delete
BEFORE DELETE ON audit_log
BEGIN
    SELECT RAISE(ABORT, 'Audit records cannot be deleted');
END;
