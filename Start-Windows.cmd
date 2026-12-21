@echo off
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0" || goto :folderError
if not exist "preptoplaced.jar" goto :jarError
where java >nul 2>&1
if errorlevel 1 goto :javaError
java --version 2>nul | findstr /r /c:"^[^ ]* 2[1-9][. -]" /c:"^[^ ]* [3-9][0-9][. -]" >nul
if errorlevel 1 goto :javaError

setlocal EnableDelayedExpansion
set "port=8090"
if defined SERVER_PORT set "port=!SERVER_PORT!"
set "first=%~1"
rem cmd.exe splits an unquoted --server.port=8091 at the equals sign.
if /i "!first!"=="--server.port" set "port=%~2"
if /i "!first:~0,14!"=="--server.port=" set "port=!first:~14!"
echo PrepToPlaced ^| Keep this window open. Press Ctrl+C to stop.
echo After Started PrepToPlacedApplication appears, visit http://127.0.0.1:!port!/
echo For help, open START-HERE.html in the extracted folder.
endlocal
java -jar preptoplaced.jar %*
if not errorlevel 1 exit /b 0
echo If startup failed, check the message above and open START-HERE.html.
goto :failed

:folderError
echo Extract the complete ZIP to a writable local folder before starting.
goto :failed

:jarError
echo Cannot find preptoplaced.jar. Extract the complete ZIP first.
echo For the source-only ZIP, follow Build from source in README.md.
goto :failed

:javaError
echo PrepToPlaced needs Java 21. Open START-HERE.html for installation steps.
echo Open a new terminal and check java -version before trying again.

:failed
pause
exit /b 1
