@echo off
rem Billing - TerminalPayments on nhistestl2. Needs DEVHIS_USER and DEVHIS_PASS. Creates no data.
rem Report: test-output\reports   Log: test-output\billing-terminalpayments-run.log
cd /d "%~dp0"
if not exist test-output mkdir test-output
setlocal
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
call mvn test "-Dtest=com.kpj.tests.Billing_page.TerminalPayments" -Ddevhis.postrun=off -Ddevhis.timezone=Asia/Kuala_Lumpur > test-output\billing-terminalpayments-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo Done (exit %RC%). Report is in %CD%\test-output\reports
if not "%~1"=="nopause" pause
exit /b %RC%
:nocreds
echo Set DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
