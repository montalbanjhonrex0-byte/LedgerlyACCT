LEDGERLY - ACCOUNTING WORKSPACE

FOLDERS
  backend\    Rules and data. Account titles, journal checks, journal API, 12-column worksheet maths, SQLite database code.
              src\   the backend Java files
              test\  JournalTests.java (run with run-tests.bat)
              Security (nino part): SecurityTokenService, AuthorizationService, PasswordUtil
              test\SecurityEndpointSecurityTest.java covers the token and access checks
              schema.sql is a reference copy of the tables
  frontend\   Screens you see (Swing). Login, Dashboard, Journal, Ledger, 12-Column Worksheet.
              src\   the frontend Java files
  Main program: frontend\src\LedgerlyAccounting.java

RUN IN VS CODE (WINDOWS)
  1. Install JDK 17 or newer and Apache Maven. Install the "Extension Pack for Java" in VS Code.
  2. File > Open Folder... and choose this folder (the one with pom.xml).
  3. Wait for VS Code to finish loading the Maven project (internet is needed the first time).
  4. Press F5 and choose "Ledgerly". Or double-click run.bat.

RUN THE TESTS
  Double-click run-tests.bat. It runs JournalTests and SecurityEndpointSecurityTest. All tests should pass.

DATABASE
  The database file is created at %USERPROFILE%\LedgerlyData\ledgerly.db.
  Old users.dat and workbook .dat files are imported automatically and kept as a backup.

VS CODE / MAVEN
---------------
Open this folder (the one containing pom.xml) in VS Code. Each module keeps its
Java files in src\ and builds into its own target\ folder, which is safe to
delete any time.

To start the app press the green Run button on LedgerlyAccounting.java, or pick
"Ledgerly" in Run and Debug. (Only LedgerlyAccounting.java can start the app.)

If VS Code says "Project configuration is not up-to-date with pom.xml", press
Ctrl+Shift+P, run "Java: Update Project", tick the projects and press OK. If it
still shows, run "Java: Clean Java Language Server Workspace" and restart.
