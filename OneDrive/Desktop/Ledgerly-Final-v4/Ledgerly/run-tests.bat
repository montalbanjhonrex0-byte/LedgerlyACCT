@echo off
setlocal EnableDelayedExpansion
set "ROOT=%~dp0"
set "BUILD=%ROOT%build-tests"
set "SOURCES=%ROOT%sources-tests.txt"
if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%BUILD%"

> "%SOURCES%" (
  for /r "%ROOT%backend" %%F in (*.java) do (
    set "P=%%F"
    echo "!P:\=/!"
  )
)

javac -encoding UTF-8 -d "%BUILD%" @"%SOURCES%"
set "RC=!errorlevel!"
del "%SOURCES%" >nul 2>nul
if not "!RC!"=="0" (
  echo.
  echo Compilation failed.
  pause
  exit /b 1
)
java -cp "%BUILD%" JournalTests
java -cp "%BUILD%" SecurityEndpointSecurityTest
pause
