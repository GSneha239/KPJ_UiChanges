@echo off
rem All four Histopathology suites, one after another. Read only: nothing is saved.
cd /d "%~dp0"
call run-histopath-dashboard.bat nopause
call run-histopath-specimencollection.bat nopause
call run-histopath-grossing.bat nopause
call run-histopath-sliding.bat nopause
echo.
echo Done. Reports are in %~dp0test-output\reports
pause
