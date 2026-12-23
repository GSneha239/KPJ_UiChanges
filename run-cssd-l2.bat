@echo off
rem Runs the 10 Ancillary Services - CSSD tests against L2, READ-ONLY: write steps are reported NOT RUN and write calls are aborted.
rem   Console log -> test-output\cssd-l2-run.log     Reports -> test-output\reports     Case logs -> test-output\logs
rem Needs DEVHIS_USER and DEVHIS_PASS (once:  setx DEVHIS_USER yourLogin   and   setx DEVHIS_PASS yourPassword).
cd /d "%~dp0"
if not exist test-output mkdir test-output
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
set "CSSD_ALLOW_WRITES="
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_USER%"=="your_login" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
echo START %DATE% %TIME% DEVHIS_URL=%DEVHIS_URL% > test-output\cssd-l2-run.log
call mvn test "-Dtest=com.kpj.tests.AncillaryServices_page.CSSD_page.*" -Ddevhis.postrun=off >> test-output\cssd-l2-run.log 2>&1
set "RC=%ERRORLEVEL%"
echo EXIT=%RC% END %DATE% %TIME% >> test-output\cssd-l2-run.log
echo Done. Log: %CD%\test-output\cssd-l2-run.log
pause
exit /b %RC%
:nocreds
echo Set real values for DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
