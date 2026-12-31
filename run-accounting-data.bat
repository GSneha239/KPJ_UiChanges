@echo off
rem Runs ONLY the Billing - Accounting Data test on the new UI. Nothing is saved.
rem   Console log -> test-output\billing-accountingdata-run.log
rem   Report      -> test-output\reports\Billing_Accounting data.html
rem Needs DEVHIS_USER and DEVHIS_PASS set first:   set DEVHIS_USER=yourLogin   /   set DEVHIS_PASS=yourPassword
cd /d "%~dp0"
if not exist test-output mkdir test-output
if "%DEVHIS_URL%"=="" set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% > test-output\billing-accountingdata-run.log
call mvn test "-Dtest=com.kpj.tests.Billing_page.AccountingDataTest" -Ddevhis.postrun=off %* >> test-output\billing-accountingdata-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo EXIT=%RC% END %DATE% %TIME% >> test-output\billing-accountingdata-run.log
echo Report: %CD%\test-output\reports\Billing_Accounting data.html
echo Log   : %CD%\test-output\billing-accountingdata-run.log
exit /b %RC%
:nocreds
echo DEVHIS_USER and DEVHIS_PASS must be set before running this test. Nothing was run.
exit /b 1
