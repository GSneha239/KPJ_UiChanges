@echo off
rem Runs ONLY the Billing - Cancellation - Bill test on the new UI. No bill is cancelled, unless one is given:
rem   run-billing-billcancellation.bat -Dbc.cancel.bill=OPB000000000 -Dbc.cancel.mrn=PRN-01-0000000
rem   Console log -> test-output\billing-billcancellation-run.log
rem   Report      -> test-output\reports\Billing_Bill cancellation.html
rem Needs DEVHIS_USER and DEVHIS_PASS set first:   set DEVHIS_USER=yourLogin   /   set DEVHIS_PASS=yourPassword
cd /d "%~dp0"
if not exist test-output mkdir test-output
if "%DEVHIS_URL%"=="" set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% > test-output\billing-billcancellation-run.log
call mvn test "-Dtest=com.kpj.tests.Billing_page.Cancellation_page.BillCancellation" -Ddevhis.postrun=off %* >> test-output\billing-billcancellation-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo EXIT=%RC% END %DATE% %TIME% >> test-output\billing-billcancellation-run.log
echo Report: %CD%\test-output\reports\Billing_Bill cancellation.html
echo Log   : %CD%\test-output\billing-billcancellation-run.log
exit /b %RC%
:nocreds
echo DEVHIS_USER and DEVHIS_PASS must be set before running this test. Nothing was run.
exit /b 1
