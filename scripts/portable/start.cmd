@echo off
setlocal DisableDelayedExpansion
pushd "%~dp0" || exit /b 1
where java.exe >nul 2>&1 || (
    echo WhatIf needs Java 17 or later. Install Java and run this file again.
    pause
    exit /b 1
)
if not defined WHATIF_OPEN_BROWSER set "WHATIF_OPEN_BROWSER=true"
if not defined SERVER_PORT set "SERVER_PORT=8080"
set "SERVER_ADDRESS=127.0.0.1"
echo WhatIf - http://127.0.0.1:%SERVER_PORT%/
echo Keep this window open while playing. Press Ctrl+C to stop.
java.exe -jar whatif.jar
set "rc=%errorlevel%"
if not "%rc%"=="0" (
    echo Could not launch. If WhatIf is already running, open the local URL above.
    pause
)
popd
exit /b %rc%
