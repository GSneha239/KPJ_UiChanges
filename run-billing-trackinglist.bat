@echo off
rem Runs ONLY the Billing - Tracking List For Credit Admin test on the new UI. It SAVES a follow-up, a remark and two letters on one bill (option -Dtcc.bill=billNo).
rem   Console log -> test-output\billing-trackinglist-run.log
rem   Report      -> test-output\reports\Billing_Tracking list for credit admin (self pay).html
rem Needs DEVHIS_USER and DEVHIS_PASS set first:   set DEVHIS_USER=yourLogin   /   set DEVHIS_PASS=yourPassword
cd /d "%~dp0"
if not exist test-output mkdir test-output
if "%DEVHIS_URL%"=="" set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% > test-output\billing-trackinglist-run.log
call mvn test "-Dtest=com.kpj.tests.Billing_page.TrackingListCreditAdmin" -Ddevhis.postrun=off %* >> test-output\billing-trackinglist-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo EXIT=%RC% END %DATE% %TIME% >> test-output\billing-trackinglist-run.log
echo Report: %CD%\test-output\reports\Billing_Tracking list for credit admin (self pay).html
echo Log   : %CD%\test-output\billing-trackinglist-run.log
exit /b %RC%
:nocreds
echo DEVHIS_USER and DEVHIS_PASS must be set before running this test. Nothing was run.
exit /b 1
