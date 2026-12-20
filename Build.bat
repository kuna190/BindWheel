@echo off
setlocal
cd /d "%~dp0"
set "MCROOT=%APPDATA%\PrismLauncher"
set "JAVA_EXE=%MCROOT%\java\java-runtime-delta\bin\java.exe"
if not exist "%MCROOT%\java\java-runtime-delta\bin\javac.exe" set "JAVA_EXE=java.exe"
if "%JAVA_EXE%"=="java.exe" if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
echo BindWheel 1.2.0 - Fabric 1.21.10
"%JAVA_EXE%" -Dfile.encoding=UTF-8 dev\Build.java "%MCROOT%" "%~1"
if errorlevel 1 goto failed
echo.
echo Done. Find the JAR in the build folder.
if not defined BINDWHEEL_CI pause
exit /b 0
:failed
echo.
echo Build failed. See README.md for the required JDK and libraries.
if not defined BINDWHEEL_CI pause
exit /b 1
