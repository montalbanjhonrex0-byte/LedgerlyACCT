@echo off
setlocal EnableDelayedExpansion
set "ROOT=%~dp0"
set "BUILD=%ROOT%build-tests"
set "SOURCES=%ROOT%sources-tests.txt"
if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%BUILD%"

rem List every .java file. Each path is put in quotes (the folder names have spaces)
rem and uses / instead of \ (javac reads \ in a quoted list as an escape character).
> "%SOURCES%" (
  for %%D in ("Front-end" "Back-end For Journal" "Back-end For Columnar") do (
    for /r "%ROOT%%%~D" %%F in (*.java) do (
      set "P=%%F"
      echo "!P:\=/!"
    )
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
pause
