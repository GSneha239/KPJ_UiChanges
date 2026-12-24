@echo off
rem Runs the Ancillary Services - Linen tests against L2. They CLICK New, Save and Submit and CREATE real records on that environment.
rem   run-linen-l2.bat            saves
rem   run-linen-l2.bat readonly   nothing is saved; save steps are reported NOT RUN
rem   Console log -> test-output\linen-l2-run.log     Reports -> test-output\reports     Case logs -> test-output\logs
rem Needs DEVHIS_USER and DEVHIS_PASS (once:  setx DEVHIS_USER yourLogin   and   setx DEVHIS_PASS yourPassword).
cd /d "%~dp0"
if not exist test-output mkdir test-output
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
set "DEVHIS_ALLOWSAVE=true"
if /i "%~1"=="readonly" set "DEVHIS_ALLOWSAVE=false"
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_USER%"=="your_login" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% SAVE=%DEVHIS_ALLOWSAVE% > test-output\linen-l2-run.log
rem In this order: the category and machine created first are needed by the later screens.
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.LinenCategoryMaster" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.LinenMachine" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.ChargesDetails" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.IssueForWashing" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.LinenWashingProcessTest" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.Linen_page.LinenIssueReturn" -Ddevhis.postrun=off >> test-output\linen-l2-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo EXIT=%RC% END %DATE% %TIME% >> test-output\linen-l2-run.log
echo Done. Log: %CD%\test-output\linen-l2-run.log
pause
exit /b %RC%
:nocreds
echo Set real values for DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
