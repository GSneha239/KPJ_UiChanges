@echo off
rem Histopathology - Specimen Collection on nhistestl2. Report: test-output\reports\Histo_Specimen_Collection.html   Log: test-output\Histo_Specimen_Collection.log
rem Needs DEVHIS_USER and DEVHIS_PASS. Read-only by default. For the save step, with a QA order only:
rem   set HISTO_ORDER=orderNumber
rem   set HISTO_MRN=patientNumber
rem   run-histopath-specimencollection.bat save
cd /d "%~dp0"
if not exist test-output mkdir test-output
setlocal
set "DEVHIS_URL=https://nhistestl2.sancyberhad.com"
if "%DEVHIS_USER%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_USER 2^>nul') do set "DEVHIS_USER=%%b"
if "%DEVHIS_PASS%"=="" for /f "skip=2 tokens=2,*" %%a in ('reg query HKCU\Environment /v DEVHIS_PASS 2^>nul') do set "DEVHIS_PASS=%%b"
if "%DEVHIS_USER%"=="" goto :nocreds
if "%DEVHIS_PASS%"=="" goto :nocreds
set "SAVE=false"
if /i "%~1"=="save" set "SAVE=true"
call mvn test "-Dtest=com.kpj.tests.Investigation_page.Histopathology_page.SpecimenCollection" -Ddevhis.postrun=off -Ddevhis.timezone=Asia/Kuala_Lumpur "-Dhisto.orderNo=%HISTO_ORDER%" "-Dhisto.mrn=%HISTO_MRN%" -Dhisto.allowSave=%SAVE% > test-output\Histo_Specimen_Collection.log 2>&1
set "RC=%ERRORLEVEL%"
echo Done (exit %RC%). Report: %CD%\test-output\reports\Histo_Specimen_Collection.html
if not "%~2"=="nopause" pause
exit /b %RC%
:nocreds
echo Set DEVHIS_USER and DEVHIS_PASS first. Nothing was run.
pause
exit /b 1
