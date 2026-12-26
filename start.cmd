@echo off
setlocal DisableDelayedExpansion
pushd "%~dp0" || exit /b 1
if not defined DEEPSEEK_API_KEY if exist "..\DSAPI.txt" (
    set /p "DEEPSEEK_API_KEY="<"..\DSAPI.txt"
)
if not defined DEEPSEEK_API_KEY echo Warning: Set DEEPSEEK_API_KEY to enable chat.
call ".\mvnw.cmd" spring-boot:run
set "rc=%errorlevel%"
popd
exit /b %rc%
