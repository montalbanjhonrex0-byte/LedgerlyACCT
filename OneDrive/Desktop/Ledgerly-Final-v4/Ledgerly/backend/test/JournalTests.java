import java.io.*;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class JournalTests {

    static int passed = 0, failed = 0;

    static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }

    static void same(String name, Object expected, Object actual) {
        boolean ok = Objects.equals(expected, actual);

        if (ok) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name
                    + "   expected=" + expected
                    + "  actual=" + actual);
        }
    }

    static boolean anyContains(List<String> list, String part) {
        for (String s : list) {
            if (s.contains(part)) {
                return true;
            }
        }
        return false;
    }

    static JournalEntry cashInvestment(double amount) {
        return new JournalEntry("2026-11-04", "Owner invested cash")
                .addLine("Cash", "Assets", "Debit", amount)
                .addLine("Owner's Capital", "Equity", "Credit", amount);
    }

    public static void main(String[] args) throws Exception {

        System.out.println("== Unit tests: AccountCatalog (Task 3) ==");
        catalogTests();

        System.out.println("== Unit tests: JournalIdGenerator (Task 4) ==");
        idTests();

        System.out.println("== Unit tests: JournalValidator (Task 2) ==");
        validatorTests();

        System.out.println("== Unit tests: JournalService ==");
        serviceTests();

        System.out.println("== Integration tests: journal routes (Task 1) ==");
        apiTests();

        System.out.println("== Tests: no future dates, Adjusted entries, account titles, VOID ==");
        updateTests();

        System.out.println("== Unit tests: 12-column worksheet ==");
        worksheetTests();

        System.out.println();
        System.out.println("================================");
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        System.out.println("================================");

        if (failed > 0) {
            System.exit(1);
        }
    }

    static void worksheetTests() {
        check("infer Cash -> ASSET", WorksheetBackend.AccountType.infer("Cash") == WorksheetBackend.AccountType.ASSET);
        check("infer Notes Payable -> LIABILITY", WorksheetBackend.AccountType.infer("Notes Payable") == WorksheetBackend.AccountType.LIABILITY);
        check("infer Owner's Drawings -> DRAWINGS", WorksheetBackend.AccountType.infer("Owner Drawings") == WorksheetBackend.AccountType.DRAWINGS);
        check("infer Rent Expense -> EXPENSE", WorksheetBackend.AccountType.infer("Rent Expense") == WorksheetBackend.AccountType.EXPENSE);
        check("infer Service Revenue -> REVENUE", WorksheetBackend.AccountType.infer("Service Revenue") == WorksheetBackend.AccountType.REVENUE);
        check("infer unknown name -> NONE", WorksheetBackend.AccountType.infer("Zzz") == WorksheetBackend.AccountType.NONE);
        check("infer blank -> NONE", WorksheetBackend.AccountType.infer("  ") == WorksheetBackend.AccountType.NONE);

        WorksheetBackend.WorksheetModel m = new WorksheetBackend.WorksheetModel();
        check("empty worksheet cannot be finalized", m.verify() != null && !m.finalizeReport());

        // typed names only (no Type picked): the type is inferred from the name
        m.setValueAt("Service Revenue", 0, 1); m.setValueAt("500", 0, WorksheetBackend.FIRST + 1);
        m.setValueAt("Rent Expense", 1, 1);    m.setValueAt("200", 1, WorksheetBackend.FIRST);
        m.setValueAt("Cash", 2, 1);            m.setValueAt("300", 2, WorksheetBackend.FIRST);
        m.setValueAt("Owner Capital", 3, 1);   m.setValueAt("0", 3, WorksheetBackend.FIRST);
        m.setValueAt("Notes Payable", 4, 1);   m.setValueAt("0", 4, WorksheetBackend.FIRST + 1);
        check("name-only row gets inferred type", m.typeOf(0) == WorksheetBackend.AccountType.REVENUE);
        check("Type column shows the inferred type", m.getValueAt(1, 2) == WorksheetBackend.AccountType.EXPENSE);
        check("net profit = 500 - 200", Math.abs(m.netProfit() - 300) < 0.001);
        check("balanced worksheet", m.balanced() && m.verify() == null);

        // an unknown name with amounts is rejected with a helpful message until a type is picked
        WorksheetBackend.WorksheetModel u = new WorksheetBackend.WorksheetModel();
        u.setValueAt("Zzz", 0, 1); u.setValueAt("100", 0, WorksheetBackend.FIRST);
        u.setValueAt("Cash", 1, 1); u.setValueAt("100", 1, WorksheetBackend.FIRST + 1);
        String why = u.verify();
        check("unknown type blocks finalize", why != null && why.contains("Row 1") && why.contains("Zzz"));
        u.setValueAt(WorksheetBackend.AccountType.EXPENSE, 0, 2);
        check("picking a type unblocks finalize", u.verify() == null);

        // an explicitly picked type beats the name guess
        WorksheetBackend.WorksheetModel o = new WorksheetBackend.WorksheetModel();
        o.setValueAt("Cash", 0, 1);
        o.setValueAt(WorksheetBackend.AccountType.EXPENSE, 0, 2);
        check("picked type overrides inference", o.typeOf(0) == WorksheetBackend.AccountType.EXPENSE);

        // finalize sorts rows Asset, Liability, Capital, Drawings, Revenue, Expense and keeps picked types
        WorksheetBackend.WorksheetModel f = new WorksheetBackend.WorksheetModel();
        f.setValueAt("Rent Expense", 0, 1);    f.setValueAt("200", 0, WorksheetBackend.FIRST);
        f.setValueAt("Service Revenue", 1, 1); f.setValueAt("500", 1, WorksheetBackend.FIRST + 1);
        f.setValueAt("Cash", 2, 1);            f.setValueAt("300", 2, WorksheetBackend.FIRST);
        check("finalize succeeds", f.finalizeReport() && f.finalized);
        check("sorted: asset first", "Cash".equals(f.acct.get(0)));
        check("sorted: revenue before expense", "Service Revenue".equals(f.acct.get(1)) && "Rent Expense".equals(f.acct.get(2)));
        check("sorted: amounts moved with their rows", f.a.get(0)[0] == 300 && f.a.get(1)[1] == 500 && f.a.get(2)[0] == 200);
        check("sorted: picked types stay aligned", f.types.size() == f.rows);
        check("locked after finalize", !f.isCellEditable(0, 1));

        // account order: Asset, Liability, Equity (Capital then Drawings), Revenue, Expense; ties keep entry order
        WorksheetBackend.WorksheetModel q = new WorksheetBackend.WorksheetModel();
        String[] names = {"Rent Expense", "Owner Drawings", "Service Revenue", "Owner Capital", "Notes Payable", "Supplies", "Cash", "Utilities Expense"};
        for (int i = 0; i < names.length; i++) q.setValueAt(names[i], i, 1);
        q.sortByType();
        String[] want = {"Supplies", "Cash", "Notes Payable", "Owner Capital", "Owner Drawings", "Service Revenue", "Rent Expense", "Utilities Expense"};
        boolean sameOrder = true;
        for (int i = 0; i < want.length; i++) if (!want[i].equals(q.acct.get(i))) sameOrder = false;
        check("order: Assets, Liability, Equity, Revenue, Expenses", sameOrder);
        check("order: blank rows stay last", q.acct.get(want.length).isEmpty());

        check("category Assets -> ASSET", WorksheetBackend.AccountType.fromCategory("Assets", "Cash") == WorksheetBackend.AccountType.ASSET);
        check("category Liabilities -> LIABILITY", WorksheetBackend.AccountType.fromCategory("Liabilities", "Notes Payable") == WorksheetBackend.AccountType.LIABILITY);
        check("category Equity -> CAPITAL", WorksheetBackend.AccountType.fromCategory("Equity", "Owner Capital") == WorksheetBackend.AccountType.CAPITAL);
        check("category Equity + draw -> DRAWINGS", WorksheetBackend.AccountType.fromCategory("Equity", "Owner Drawings") == WorksheetBackend.AccountType.DRAWINGS);
        check("category Revenue -> REVENUE", WorksheetBackend.AccountType.fromCategory("Revenue", "Fees") == WorksheetBackend.AccountType.REVENUE);
        check("category Expenses -> EXPENSE", WorksheetBackend.AccountType.fromCategory("Expenses", "Rent Expense") == WorksheetBackend.AccountType.EXPENSE);
        check("unknown category -> NONE", WorksheetBackend.AccountType.fromCategory("Other", "X") == WorksheetBackend.AccountType.NONE
                && WorksheetBackend.AccountType.fromCategory(null, "X") == WorksheetBackend.AccountType.NONE);
    }

    static String today() { return java.time.LocalDate.now().toString(); }

    static JournalEntry adjusting(String date, double amount) {
        JournalEntry e = new JournalEntry(date, "Supplies used")
                .addLine("Supplies Expense", "Expenses", "Debit", amount)
                .addLine("Supplies", "Assets", "Credit", amount);
        e.entryType = "Adjusted";
        return e;
    }

    @SuppressWarnings("unchecked")
    static void updateTests() throws Exception {
        check("today's date is accepted",
                JournalValidator.validate(new JournalEntry(today(), "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Owner's Capital", "Equity", "Credit", 10)).isEmpty());

        check("a past date is accepted",
                JournalValidator.validate(new JournalEntry("2020-01-15", "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Owner's Capital", "Equity", "Credit", 10)).isEmpty());

        String tomorrow = java.time.LocalDate.now().plusDays(1).toString();
        check("tomorrow is rejected",
                anyContains(JournalValidator.validate(new JournalEntry(tomorrow, "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Owner's Capital", "Equity", "Credit", 10)), "future"));

        check("a far future date is rejected",
                anyContains(JournalValidator.validate(new JournalEntry("2099-12-31", "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Owner's Capital", "Equity", "Credit", 10)), "future"));

        check("Service Revenue as Assets is rejected",
                anyContains(JournalValidator.validate(new JournalEntry("2026-11-04", "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Service Revenue", "Assets", "Credit", 10)),
                        "is a Revenue account, not Assets"));

        check("made-up title is rejected even with a valid category",
                anyContains(JournalValidator.validate(new JournalEntry("2026-11-04", "x")
                        .addLine("Cash", "Assets", "Debit", 10)
                        .addLine("Banana Fund", "Revenue", "Credit", 10)),
                        "not an allowed account title"));

        check("titles for adjusting entries exist (Depreciation Expense, Accumulated Depreciation)",
                AccountCatalog.isAllowedTitle("Depreciation Expense")
                        && AccountCatalog.isAllowedTitle("Accumulated Depreciation - Equipment")
                        && AccountCatalog.isAllowedTitle("Unearned Revenue")
                        && AccountCatalog.isAllowedTitle("Owner's Drawings"));

        same("Assets list is exactly the required titles", java.util.Arrays.asList("Cash", "Accounts Receivable", "Supplies", "Prepaid Insurance", "Prepaid Rent", "Equipment", "Accumulated Depreciation - Equipment", "Furniture", "Vehicles"), AccountCatalog.titlesOf("Assets"));
        same("Liabilities list is exactly the required titles", java.util.Arrays.asList("Accounts Payable", "Unearned Revenue", "Notes Payable", "Salaries Payable"), AccountCatalog.titlesOf("Liabilities"));
        same("Equity list is exactly the required titles", java.util.Arrays.asList("Owner's Capital", "Owner's Drawings"), AccountCatalog.titlesOf("Equity"));
        same("Revenue list is exactly the required titles", java.util.Arrays.asList("Service Revenue"), AccountCatalog.titlesOf("Revenue"));
        same("Expenses list is exactly the required titles", java.util.Arrays.asList("Advertising Expense", "Utilities Expense", "Salaries Expense", "Maintenance Expense", "Professional Fees Expense", "Repairs Expense", "Rent Expense", "Interest Expense", "Insurance Expense", "Supplies Expense", "Depreciation Expense"), AccountCatalog.titlesOf("Expenses"));
        same("catalog holds 27 titles in total", 27, AccountCatalog.standardAccounts().size());
        same("old titles are no longer allowed", false, AccountCatalog.isAllowedTitle("Office Supplies") || AccountCatalog.isAllowedTitle("Office Equipment")
                || AccountCatalog.isAllowedTitle("Delivery Vehicle") || AccountCatalog.isAllowedTitle("Legal Fees Expense") || AccountCatalog.isAllowedTitle("Accumulated Depreciation"));
        same("Vehicles cannot be filed under Expenses", true, anyContains(JournalValidator.validate(new JournalEntry("2026-11-04", "x")
                .addLine("Vehicles", "Expenses", "Debit", 10).addLine("Cash", "Assets", "Credit", 10)), "is a Assets account, not Expenses"));

        same("titlesOf(Revenue) holds Service Revenue", true,
                AccountCatalog.titlesOf("Revenue").contains("Service Revenue"));

        same("titlesOf(Revenue) does not hold Cash", false,
                AccountCatalog.titlesOf("Revenue").contains("Cash"));

        JournalService svc = new JournalService();
        String user = "a@test.com";

        same("new entry is Regular by default",
                "Regular", svc.create(user, cashInvestment(100)).entry.entryType);

        JournalService.Result adj = svc.create(user, adjusting("2026-11-05", 40));
        check("Adjusted entry is saved", adj.ok());
        same("Adjusted entry keeps its type", "Adjusted", adj.entry.entryType);

        JournalEntry badType = cashInvestment(5);
        badType.entryType = "Sneaky";
        check("unknown entry type is rejected",
                anyContains(JournalValidator.validate(badType), "Regular or Adjusted"));

        same("counted list can show only Adjusted entries", 1, svc.listCounted(user, "Adjusted").size());
        same("counted list can show only Regular entries", 1, svc.listCounted(user, "Regular").size());

        JournalService.Result v = svc.voidEntry(user, "JE-001");
        check("void works", v.ok());
        check("void entry is marked", svc.find(user, "JE-001").voided);
        same("void entry stays in the journal list", 2, svc.list(user).size());
        same("void entry is not counted in lines()", 2, svc.lines(user).size());
        same("void entry is not in the counted list", 1, svc.listCounted(user, null).size());

        check("void twice is refused", !svc.voidEntry(user, "JE-001").ok());
        check("void of a missing entry is 'not found'", svc.voidEntry(user, "JE-999").notFound);
        check("a void entry cannot be updated", !svc.update(user, "JE-001", cashInvestment(1)).ok());
        check("a void entry stays void after a refused update", svc.find(user, "JE-001").voided);
        same("void does not free the JE number", "JE-003", svc.create(user, cashInvestment(1)).entry.id);
        same("other users are not touched by void", 0, svc.list("b@test.com").size());

        JournalService s2 = new JournalService();
        Set<String> users = new HashSet<>(Arrays.asList("jhon@test.com"));
        JournalApiServer api = new JournalApiServer(s2, users::contains);
        int port = api.start(0);
        String base = "http://localhost:" + port + "/api";
        String me = "jhon@test.com";
        try {
            call("POST", base + "/journal", me, GOOD);
            String adjBody = "{\"date\":\"2026-11-04\",\"description\":\"Supplies used\",\"entryType\":\"Adjusted\",\"lines\":["
                    + "{\"account\":\"Supplies Expense\",\"side\":\"Debit\",\"amount\":50},"
                    + "{\"account\":\"Supplies\",\"side\":\"Credit\",\"amount\":50}]}";
            Reply a = call("POST", base + "/journal", me, adjBody);
            same("POST Adjusted entry -> 201", 201, a.status);
            Map<String, Object> am = (Map<String, Object>) MiniJson.parse(a.body);
            same("answer shows entryType Adjusted", "Adjusted", am.get("entryType"));
            same("answer shows voided false", Boolean.FALSE, am.get("voided"));

            String futureBody = GOOD.replace("2026-11-04", "2099-01-01");
            Reply f = call("POST", base + "/journal", me, futureBody);
            same("POST future date -> 400", 400, f.status);
            check("400 answer mentions the future", f.body.contains("future"));

            String fakeTitle = GOOD.replace("\"Cash\"", "\"Banana Fund\"");
            same("POST made-up account title -> 400", 400, call("POST", base + "/journal", me, fakeTitle).status);

            Reply vr = call("POST", base + "/journal/JE-001/void", me, null);
            same("POST /void -> 200", 200, vr.status);
            Map<String, Object> vm = (Map<String, Object>) MiniJson.parse(vr.body);
            same("void answer shows voided true", Boolean.TRUE, vm.get("voided"));
            same("void again -> 400", 400, call("POST", base + "/journal/JE-001/void", me, null).status);
            same("void missing entry -> 404", 404, call("POST", base + "/journal/JE-999/void", me, null).status);
            same("GET on /void -> 405", 405, call("GET", base + "/journal/JE-001/void", me, null).status);
            same("void without user header -> 401", 401, call("POST", base + "/journal/JE-002/void", null, null).status);
            same("PUT on a void entry -> 400", 400, call("PUT", base + "/journal/JE-001", me, GOOD).status);
            same("DELETE is still not allowed -> 405", 405, call("DELETE", base + "/journal/JE-002", me, null).status);
            same("list still shows the void entry",
                    2, ((List<Object>) MiniJson.parse(call("GET", base + "/journal", me, null).body)).size());
            same("only the active entry is counted", 2, s2.lines(me).size());
        } finally {
            api.stop();
        }
    }

    static void catalogTests() {

        same("5 standard categories",
                5, AccountCatalog.CATEGORIES.size());

        same("'Revenues' becomes 'Revenue'",
                "Revenue", AccountCatalog.normalizeCategory("Revenues"));

        same("'assets' becomes 'Assets'",
                "Assets", AccountCatalog.normalizeCategory("assets"));

        same("'Expense' becomes 'Expenses'",
                "Expenses", AccountCatalog.normalizeCategory(" Expense "));

        check("unknown category gives null",
                AccountCatalog.normalizeCategory("Savings") == null);

        check("null category gives null",
                AccountCatalog.normalizeCategory(null) == null);

        same("Cash is an Assets account",
                "Assets", AccountCatalog.categoryOfAccount("cash"));

        same("Rent Expense is an Expenses account",
                "Expenses", AccountCatalog.categoryOfAccount("Rent Expense"));

        check("unknown account title gives null",
                AccountCatalog.categoryOfAccount("Bitcoin") == null);

        same("standard spelling of cash",
                "Cash", AccountCatalog.standardTitle("cash"));

        same("Assets normal balance is Debit",
                "Debit", AccountCatalog.normalBalance("Assets"));

        same("Expenses normal balance is Debit",
                "Debit", AccountCatalog.normalBalance("Expenses"));

        same("Liabilities normal balance is Credit",
                "Credit", AccountCatalog.normalBalance("Liabilities"));

        same("Equity normal balance is Credit",
                "Credit", AccountCatalog.normalBalance("Equity"));

        same("Revenue normal balance is Credit",
                "Credit", AccountCatalog.normalBalance("Revenue"));

        same("resolve uses given category first",
                "Equity", AccountCatalog.resolve("Anything", "equity"));

        same("resolve falls back to the catalog",
                "Assets", AccountCatalog.resolve("Cash", ""));
    }

    static void idTests() {

        JournalIdGenerator g = new JournalIdGenerator();

        same("first ID", "JE-001", g.next());
        same("second ID", "JE-002", g.next());
        same("third ID", "JE-003", g.next());

        same("format 10", "JE-010", JournalIdGenerator.format(10));
        same("format 999", "JE-999", JournalIdGenerator.format(999));
        same("format 1000", "JE-1000", JournalIdGenerator.format(1000));

        same("parse JE-007", 7, JournalIdGenerator.parse("JE-007"));
        same("parse bad text", -1, JournalIdGenerator.parse("ABC"));
        same("parse null", -1, JournalIdGenerator.parse(null));

        JournalIdGenerator resumed = new JournalIdGenerator();

        resumed.resumeFrom(
                Arrays.asList("JE-001", "JE-005", "JE-003")
        );

        same("resumeFrom continues after biggest ID",
                "JE-006", resumed.next());

        final JournalIdGenerator shared = new JournalIdGenerator();

        final Set<String> seen =
                Collections.synchronizedSet(new HashSet<String>());

        Thread[] threads = new Thread[8];

        for (int t = 0; t < threads.length; t++) {

            threads[t] = new Thread(() -> {
                for (int i = 0; i < 100; i++) {
                    seen.add(shared.next());
                }
            });

            threads[t].start();
        }

        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }

        same("800 IDs from 8 threads are all different",
                800, seen.size());
    }

    static void validatorTests() {

        check("balanced entry is valid",
                JournalValidator.validate(cashInvestment(5000)).isEmpty());

        List<String> bad = JournalValidator.validate(
                new JournalEntry("2026-11-04", "Unbalanced")
                        .addLine("Cash", "Assets", "Debit", 1000)
                        .addLine("Owner's Capital", "Equity", "Credit", 900)
        );

        check("debits 1000 vs credits 900 is rejected",
                !bad.isEmpty());

        check("error says Not balanced",
                anyContains(bad, "Not balanced"));

        check("error shows both totals",
                anyContains(bad, "1,000.00")
                        && anyContains(bad, "900.00"));

        check("compound balanced entry is valid",
                JournalValidator.validate(
                        new JournalEntry("2026-11-04", "Bought equipment, part cash")
                                .addLine("Equipment", "Assets", "Debit", 3000)
                                .addLine("Cash", "Assets", "Credit", 1000)
                                .addLine("Accounts Payable", "Liabilities", "Credit", 2000)
                ).isEmpty());

        check("0.1 + 0.2 equals 0.3",
                JournalValidator.validate(
                        new JournalEntry("2026-11-04", "Small amounts")
                                .addLine("Cash", "Assets", "Debit", 0.1)
                                .addLine("Supplies", "Assets", "Debit", 0.2)
                                .addLine("Owner's Capital", "Equity", "Credit", 0.3)
                ).isEmpty());

        check("one line only is rejected",
                !JournalValidator.validate(
                        new JournalEntry("2026-11-04", "One line")
                                .addLine("Cash", "Assets", "Debit", 100)
                ).isEmpty());

        check("all debits without credit are rejected",
                !JournalValidator.validate(
                        new JournalEntry("2026-11-04", "No credit")
                                .addLine("Cash", "Assets", "Debit", 100)
                                .addLine("Supplies", "Assets", "Debit", 100)
                ).isEmpty());

        check("zero amount is rejected",
                !JournalValidator.validate(cashInvestment(0)).isEmpty());

        check("negative amount is rejected",
                !JournalValidator.validate(cashInvestment(-50)).isEmpty());

        check("NaN amount is rejected",
                !JournalValidator.validate(cashInvestment(Double.NaN)).isEmpty());

        check("3 decimal places is rejected",
                anyContains(
                        JournalValidator.validate(cashInvestment(10.005)),
                        "2 decimal places"
                ));

        JournalEntry badDate = cashInvestment(100);
        badDate.date = "2026-13-45";

        check("fake date is rejected",
                anyContains(JournalValidator.validate(badDate), "Date"));

        JournalEntry noDate = cashInvestment(100);
        noDate.date = "  ";

        check("empty date is rejected",
                anyContains(JournalValidator.validate(noDate), "Date"));

        JournalEntry noDesc = cashInvestment(100);
        noDesc.description = "";

        check("empty description is rejected",
                anyContains(JournalValidator.validate(noDesc), "Description"));

        check("empty account title is rejected",
                anyContains(
                        JournalValidator.validate(
                                new JournalEntry("2026-11-04", "x")
                                        .addLine("", "Assets", "Debit", 10)
                                        .addLine("Owner's Capital", "Equity", "Credit", 10)
                        ),
                        "Account Title"
                ));

        check("unknown category is rejected",
                anyContains(
                        JournalValidator.validate(
                                new JournalEntry("2026-11-04", "x")
                                        .addLine("Cash", "Savings", "Debit", 10)
                                        .addLine("Owner's Capital", "Equity", "Credit", 10)
                        ),
                        "not valid"
                ));

        check("Cash in wrong category is rejected",
                anyContains(
                        JournalValidator.validate(
                                new JournalEntry("2026-11-04", "x")
                                        .addLine("Cash", "Equity", "Debit", 10)
                                        .addLine("Owner's Capital", "Equity", "Credit", 10)
                        ),
                        "is a Assets account"
                ));

        check("custom account title is rejected",
                anyContains(
                        JournalValidator.validate(
                                new JournalEntry("2026-11-04", "x")
                                        .addLine("Petty Cash Fund", "", "Debit", 10)
                                        .addLine("Owner's Capital", "Equity", "Credit", 10)
                        ),
                        "not an allowed account title"
                ));

        check("known account with empty category is accepted",
                JournalValidator.validate(
                        new JournalEntry("2026-11-04", "x")
                                .addLine("Cash", "", "Debit", 10)
                                .addLine("Owner's Capital", "", "Credit", 10)
                ).isEmpty());

        check("side must be Debit or Credit",
                anyContains(
                        JournalValidator.validate(
                                new JournalEntry("2026-11-04", "x")
                                        .addLine("Cash", "Assets", "Left", 10)
                                        .addLine("Owner's Capital", "Equity", "Credit", 10)
                        ),
                        "Debit or Credit"
                ));

        check("'Revenues' is accepted as a category",
                JournalValidator.validate(
                        new JournalEntry("2026-11-04", "Service income")
                                .addLine("Cash", "Assets", "Debit", 500)
                                .addLine("Service Revenue", "Revenues", "Credit", 500)
                ).isEmpty());

        check("null entry is rejected",
                !JournalValidator.validate(null).isEmpty());

        check("isBalanced() true for balanced entry",
                JournalValidator.isBalanced(cashInvestment(1)));
    }

    static void serviceTests() {

        JournalService svc = new JournalService();
        String user = "a@test.com";

        JournalService.Result r1 =
                svc.create(user, cashInvestment(5000));

        check("first create works", r1.ok());

        same("first entry gets JE-001",
                "JE-001", r1.entry.id);

        same("second entry gets JE-002",
                "JE-002", svc.create(user, cashInvestment(100)).entry.id);

        JournalService.Result rejected =
                svc.create(user,
                        new JournalEntry("2026-11-04", "Bad")
                                .addLine("Cash", "Assets", "Debit", 10)
                                .addLine("Owner's Capital", "Equity", "Credit", 9));

        check("unbalanced create is rejected", !rejected.ok());

        check("rejected entry is not saved",
                svc.list(user).size() == 2);

        same("rejected entry does not use up an ID",
                "JE-003",
                svc.create(user, cashInvestment(1)).entry.id);

        JournalEntry messy =
                new JournalEntry("  2026-11-05 ", "  Paid rent  ")
                        .addLine("  cash ", "assets", "credit", 800)
                        .addLine("rent expense", "Expense", "DEBIT", 800);

        JournalEntry saved = svc.create(user, messy).entry;

        same("description is trimmed",
                "Paid rent", saved.description);

        same("account spelling uses catalog",
                "Cash", saved.lines.get(0).account);

        same("category is standard name",
                "Assets", saved.lines.get(0).type);

        same("side is standard word",
                "Credit", saved.lines.get(0).entrySide);

        same("Expense becomes Expenses",
                "Expenses", saved.lines.get(1).type);

        JournalService.Result up =
                svc.update(user, "JE-001", cashInvestment(7000));

        check("update works", up.ok());

        same("update keeps the same ID",
                "JE-001", up.entry.id);

        same("update changes the amount",
                7000.0, svc.find(user, "JE-001").totalDebits());

        JournalService.Result badUp =
                svc.update(user, "JE-001",
                        new JournalEntry("2026-11-04", "Bad")
                                .addLine("Cash", "Assets", "Debit", 10)
                                .addLine("Owner's Capital", "Equity", "Credit", 5));

        check("unbalanced update is rejected",
                !badUp.ok() && !badUp.notFound);

        same("old version stays safe after bad update",
                7000.0, svc.find(user, "JE-001").totalDebits());

        check("update of missing ID says not found",
                svc.update(user, "JE-999", cashInvestment(1)).notFound);

        check("ID lookup ignores upper/lower case",
                svc.find(user, "je-001") != null);

        check("find of missing ID gives null",
                svc.find(user, "JE-999") == null);

        JournalService.Result other =
                svc.create("b@test.com", cashInvestment(1));

        same("another user starts again at JE-001",
                "JE-001", other.entry.id);

        same("user A still has 4 entries",
                4, svc.list(user).size());

        same("user B has 1 entry",
                1, svc.list("b@test.com").size());

        same("email is not case-sensitive",
                4, svc.list("A@Test.com").size());

        same("lines() gives every line",
                8, svc.lines(user).size());

        same("empty user has no lines",
                0, svc.lines("nobody@test.com").size());
    }

    static class Reply {
        int status;
        String body;
        String location;
    }

    static Reply call(
            String method,
            String url,
            String email,
            String body
    ) throws IOException {

        HttpURLConnection c =
                (HttpURLConnection) java.net.URI.create(url)
                        .toURL().openConnection();

        c.setRequestMethod(method);

        if (email != null) {
            c.setRequestProperty("X-User-Email", email);
        }

        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");

            try (OutputStream out = c.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }

        Reply r = new Reply();

        try {
            r.status = c.getResponseCode();
            r.location = c.getHeaderField("Location");

            InputStream in = r.status >= 400
                    ? c.getErrorStream()
                    : c.getInputStream();

            ByteArrayOutputStream buf = new ByteArrayOutputStream();

            if (in != null) {
                byte[] b = new byte[2048];
                int n;

                while ((n = in.read(b)) > 0) {
                    buf.write(b, 0, n);
                }

                in.close();
            }

            r.body = new String(
                    buf.toByteArray(),
                    StandardCharsets.UTF_8
            );

            return r;

        } finally {
            c.disconnect();
        }
    }

    static final String GOOD =
            "{\"date\":\"2026-11-04\",\"description\":\"Owner invested cash\",\"lines\":["
                    + "{\"account\":\"Cash\",\"category\":\"Assets\",\"side\":\"Debit\",\"amount\":5000},"
                    + "{\"account\":\"Owner's Capital\",\"category\":\"Equity\",\"side\":\"Credit\",\"amount\":5000}]}";

    static final String UNBALANCED =
            "{\"date\":\"2026-11-04\",\"description\":\"Oops\",\"lines\":["
                    + "{\"account\":\"Cash\",\"category\":\"Assets\",\"side\":\"Debit\",\"amount\":5000},"
                    + "{\"account\":\"Owner's Capital\",\"category\":\"Equity\",\"side\":\"Credit\",\"amount\":4000}]}";

    @SuppressWarnings("unchecked")
    static void apiTests() throws Exception {

        JournalService svc = new JournalService();

        Set<String> users = new HashSet<>(
                Arrays.asList("jhon@test.com", "other@test.com")
        );

        JournalApiServer api =
                new JournalApiServer(svc, users::contains);

        int port = api.start(0);

        String base = "http://localhost:" + port + "/api";
        String me = "jhon@test.com";

        try {

            Reply post = call("POST", base + "/journal", me, GOOD);

            same("POST valid entry -> 201", 201, post.status);

            Map<String, Object> posted =
                    (Map<String, Object>) MiniJson.parse(post.body);

            same("POST answer has ID JE-001",
                    "JE-001", posted.get("id"));

            same("POST answer shows total debit",
                    5000.0, posted.get("totalDebit"));

            same("POST sends Location header",
                    "/api/journal/JE-001", post.location);

            Reply unbalanced =
                    call("POST", base + "/journal", me, UNBALANCED);

            same("POST unbalanced entry -> 400",
                    400, unbalanced.status);

            check("400 answer explains it is not balanced",
                    unbalanced.body.contains("Not balanced"));

            same("rejected POST was not saved",
                    1, svc.list(me).size());

            same("POST broken JSON -> 400",
                    400,
                    call("POST", base + "/journal", me, "{not json").status);

            same("POST JSON list instead of object -> 400",
                    400,
                    call("POST", base + "/journal", me, "[1,2]").status);

            same("POST without lines -> 400",
                    400,
                    call("POST", base + "/journal", me,
                            "{\"date\":\"2026-11-04\",\"description\":\"x\"}").status);

            same("POST with text amount -> 400",
                    400,
                    call("POST", base + "/journal", me,
                            "{\"date\":\"2026-11-04\",\"description\":\"x\",\"lines\":[{\"account\":\"Cash\",\"side\":\"Debit\",\"amount\":\"abc\"},"
                                    + "{\"account\":\"Owner's Capital\",\"side\":\"Credit\",\"amount\":1}]}").status);

            Reply second =
                    call("POST", base + "/journal", me, GOOD);

            Map<String, Object> second2 =
                    (Map<String, Object>) MiniJson.parse(second.body);

            same("second POST gets JE-002",
                    "JE-002", second2.get("id"));

            Reply list = call("GET", base + "/journal", me, null);

            same("GET list -> 200", 200, list.status);

            same("GET list has 2 entries",
                    2,
                    ((List<Object>) MiniJson.parse(list.body)).size());

            Reply one =
                    call("GET", base + "/journal/JE-001", me, null);

            same("GET one -> 200", 200, one.status);

            Map<String, Object> oneMap =
                    (Map<String, Object>) MiniJson.parse(one.body);

            same("GET one has 2 lines",
                    2,
                    ((List<Object>) oneMap.get("lines")).size());

            same("GET missing ID -> 404",
                    404,
                    call("GET", base + "/journal/JE-999", me, null).status);

            String changed = GOOD
                    .replace("5000", "7500")
                    .replace("Owner invested cash", "Owner invested more cash");

            Reply put =
                    call("PUT", base + "/journal/JE-001", me, changed);

            same("PUT valid change -> 200", 200, put.status);

            Map<String, Object> putMap =
                    (Map<String, Object>) MiniJson.parse(put.body);

            same("PUT keeps the ID",
                    "JE-001", putMap.get("id"));

            same("PUT changes the amount",
                    7500.0, putMap.get("totalDebit"));

            same("GET shows updated entry",
                    7500.0,
                    ((Map<String, Object>) MiniJson.parse(
                            call("GET", base + "/journal/JE-001", me, null).body
                    )).get("totalDebit"));

            same("PUT unbalanced change -> 400",
                    400,
                    call("PUT", base + "/journal/JE-001", me, UNBALANCED).status);

            same("old data is safe after bad PUT",
                    7500.0, svc.find(me, "JE-001").totalDebits());

            same("PUT missing ID -> 404",
                    404,
                    call("PUT", base + "/journal/JE-999", me, GOOD).status);

            same("no X-User-Email header -> 401",
                    401,
                    call("GET", base + "/journal", null, null).status);

            same("unknown email -> 401",
                    401,
                    call("GET", base + "/journal", "stranger@test.com", null).status);

            same("other user cannot see my entry -> 404",
                    404,
                    call("GET", base + "/journal/JE-001", "other@test.com", null).status);

            same("other user list is empty",
                    0,
                    ((List<Object>) MiniJson.parse(
                            call("GET", base + "/journal", "other@test.com", null).body
                    )).size());

            same("DELETE is not allowed -> 405",
                    405,
                    call("DELETE", base + "/journal/JE-001", me, null).status);

            same("PUT on list route -> 405",
                    405,
                    call("PUT", base + "/journal", me, GOOD).status);

            same("unknown route -> 404",
                    404,
                    call("GET", base + "/nothing", me, null).status);

            Reply acc = call("GET", base + "/accounts", null, null);

            same("GET /accounts -> 200", 200, acc.status);

            Map<String, Object> accMap =
                    (Map<String, Object>) MiniJson.parse(acc.body);

            same("catalog has 5 categories",
                    5,
                    ((List<Object>) accMap.get("categories")).size());

            check("catalog lists standard accounts",
                    ((List<Object>) accMap.get("accounts")).size() > 0);

            check("entries posted by route are visible to screen",
                    svc.lines(me).size() == 4);

        } finally {
            api.stop();
        }
    }
}
