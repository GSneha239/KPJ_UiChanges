@echo off
rem Runs the Ancillary Services - ten rewritten screens (Feedback, NABH, Dialysis, DMS, CRM, Micro Learning) against L2.
rem   run-ancillary10-l2.bat            selects, adds and SAVES: CREATES real records
rem   run-ancillary10-l2.bat readonly   nothing is saved
rem   Console log -> test-output\ancillary10-l2-run.log     Reports -> test-output\reports
rem Needs DEVHIS_USER and DEVHIS_PASS.
cd /d "%~dp0"
if not exist test-output mkdir test-output
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
set "MAINTENANCE_ALLOW_WRITES=true"
if /i "%~1"=="readonly" set "MAINTENANCE_ALLOW_WRITES=false"
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% WRITE=%MAINTENANCE_ALLOW_WRITES% > test-output\ancillary10-l2-run.log
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.PatientFeedback_page.PatientFeedback" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.UserFeedback_page.UserFeedbackList" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.HQM_page.IncidentReporting" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.HQM_page.IncidentSeverity" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Dialysis_page.DialysisRecord" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.DMSViewer_page.DMSViewer" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.CRM_page.Package" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.CRM_page.PatientHistory" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.CRM_page.PatientDataExtraction" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.MicroLearning_page.MicroLearning" -Ddevhis.postrun=off >> test-output\ancillary10-l2-run.log 2>&1
echo END %DATE% %TIME% >> test-output\ancillary10-l2-run.log
echo Done. Log: %CD%\test-output\ancillary10-l2-run.log
pause
exit /b 0
:nocreds
echo Set real values for DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
