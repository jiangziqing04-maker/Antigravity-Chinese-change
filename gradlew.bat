@echo off
setlocal
set "SCRIPT_DIR=%~dp0"
set "WRAPPER_JAR=%SCRIPT_DIR%gradle\wrapper\gradle-wrapper.jar"
if exist "%WRAPPER_JAR%" (
    java -jar "%WRAPPER_JAR%" %*
    exit /b %ERRORLEVEL%
)
where gradle >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    gradle %*
    exit /b %ERRORLEVEL%
)
echo Neither gradle-wrapper.jar nor a system gradle installation was found. 1>&2
echo Install Gradle 8.8 or open the project in Android Studio. 1>&2
exit /b 1
