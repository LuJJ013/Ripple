@echo off
setlocal DisableDelayedExpansion
pushd "%~dp0" || exit /b 1
where node.exe >nul 2>&1 || (
    echo Install Node.js 22.12 or later.
    goto failed
)
node frontend\prepare.mjs
if errorlevel 1 goto failed
if not defined DEEPSEEK_API_KEY if exist "..\DSAPI.txt" (
    set /p "DEEPSEEK_API_KEY="<"..\DSAPI.txt"
)
if not defined DEEPSEEK_API_KEY echo Warning: Set DEEPSEEK_API_KEY for optional AI extraction.
if not defined WHATIF_OPEN_BROWSER set "WHATIF_OPEN_BROWSER=true"
if not defined SERVER_ADDRESS set "SERVER_ADDRESS=127.0.0.1"
call ".\mvnw.cmd" compile spring-boot:run
set "rc=%errorlevel%"
popd
exit /b %rc%

:failed
echo Startup failed. Check the messages above.
pause
popd
exit /b 1
