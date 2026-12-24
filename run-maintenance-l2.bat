@echo off
rem Runs the Ancillary Services - Equipment Asset and General Maintenance tests against L2.
rem   run-maintenance-l2.bat            fills and selects fields and clicks New / Add / Save / Submit: CREATES or CHANGES real records
rem   run-maintenance-l2.bat readonly   nothing is saved: those steps are reported NOT RUN and write calls are aborted
rem   Console log -> test-output\maintenance-l2-run.log     Reports -> test-output\reports
rem Needs DEVHIS_USER and DEVHIS_PASS.
cd /d "%~dp0"
if not exist test-output mkdir test-output
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
set "MAINTENANCE_ALLOW_WRITES=true"
if /i "%~1"=="readonly" set "MAINTENANCE_ALLOW_WRITES=false"
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_USER%"=="your_login" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% WRITE=%MAINTENANCE_ALLOW_WRITES% > test-output\maintenance-l2-run.log
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Equipment_page.ComplaintDetails" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Equipment_page.ComplaintResolution" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Equipment_page.PMSchedule" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Equipment_page.PreventiveMaintenanceTest" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.GeneralMaintenance_page.ComplaintDetails" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.GeneralMaintenance_page.ComplaintResolution" -Ddevhis.postrun=off >> test-output\maintenance-l2-run.log 2>&1
echo END %DATE% %TIME% >> test-output\maintenance-l2-run.log
echo Done. Log: %CD%\test-output\maintenance-l2-run.log
pause
exit /b 0
:nocreds
echo Set real values for DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
