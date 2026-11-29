@echo off
setlocal
cd /d "%~dp0"
where mvn >nul 2>nul
if errorlevel 1 (
  echo Maven is required to download and load the SQLite JDBC driver.
  echo Install Apache Maven, then run this file again.
  pause
  exit /b 1
)
call mvn -U -q install -DskipTests
if errorlevel 1 (
  echo.
  echo Build failed. Check the Maven error above.
  pause
  exit /b 1
)
call mvn -q -pl frontend exec:java
if errorlevel 1 (
  echo.
  echo Launch failed. Check the Maven error above.
  pause
  exit /b 1
)
pause
