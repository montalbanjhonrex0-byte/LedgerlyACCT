LEDGERLY - ACCOUNTING WORKSPACE
===============================

MAIN PROGRAM
  Front-end\LedgerlyAccounting.java

RUN IN VS CODE (WINDOWS)
  1. Extract this ZIP.
  2. Open the extracted project folder in VS Code.
  3. Install a Java JDK (17 or newer recommended) and the VS Code Extension Pack for Java.
  4. Open Front-end\LedgerlyAccounting.java.
  5. Click Run above main(), or double-click run.bat.

TESTS
  Double-click run-tests.bat. The Journal back-end test suite should report 154 passing tests.

JOURNAL DESIGN
  The Journal screen is integrated with the existing Ledgerly layout and uses the same forest/navy, jade green,
  cream, white and muted-gray palette from the supplied reference. It includes:
  - Workbook indicator
  - Date, Type, Particulars, Debit, Credit and Status columns
  - Posted / VOID status
  - Grouped journal-entry selection
  - Void Entry and + Add Entry actions
  - Regular / Adjusted entries
  - Account-title catalog validation
  - No-future-date validation
  - Journal entries connected to the existing back-end service

IMPORTANT PROJECT FIX
  The uploaded project had the redesigned JournalPanel source stored in Front-end\LedgerlyAccounting.java,
  which made the public class name and filename inconsistent and removed the actual application entry point.
  It has been restored correctly:
  - Front-end\LedgerlyAccounting.java is now the runnable main application.
  - Front-end\JournalPanel.java contains the existing redesigned JournalPanel component.

MERGE: NEW ADD ENTRY DIALOG
  Front-end\AddEntryDialog.java (the redesigned "Add Journal Entry" window) is now part of the project
  and is used by the "+ Add Entry" button in Front-end\JournalScreen.java.
  Fixes made while merging:
  - Account list now comes from AccountCatalog (the same list the back-end accepts). The old list in the dialog
    had titles like "Furniture", "Vehicles" and "Repairs Expense" that the back-end refused.
  - Account type now shows the catalog name (Assets, Liabilities, Equity, Revenue, Expenses).
  - Amount uses the user's own currency symbol and code (it was fixed to PHP).
  - Amount check: "NaN" and "Infinity" are refused, and more than 2 decimal places is refused (the back-end rule).
  - Enter key no longer runs Save twice; the red message clears on each try; window drag is smooth.
  - Same 20-year date range as the old date picker; future dates are still refused.

RUN FILES FIX
  run.bat and run-tests.bat now quote every file path. Before, folder names with spaces
  (Back-end For Journal, "Merge_Draft_5_Split - Copy") broke the compile list. They also now stop correctly
  if the compile fails.

NOTE
  Front-end\JournalPanel.java is a finished panel, but the running app does not use it yet
  (the Journal tab is built by Front-end\JournalScreen.java).


ACCOUNT TITLES (REPLACED FROM THE PAPER)
  Back-end For Journal\AccountCatalog.java now has the account titles from the Jan 01 - Feb 28 transactions.
  Old names changed: Supplies -> Office Supplies, Equipment -> Office Equipment.
  Removed (not on the paper): Notes Receivable, Furniture and Fixtures, Building, Land, Rent Revenue,
  Interest Revenue, Interest Payable, Utilities Payable, Miscellaneous Expense.
  Tests and the JournalPanel sample data were updated to the new names. 154 tests pass.
