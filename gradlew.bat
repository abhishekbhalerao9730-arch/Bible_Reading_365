@echo off
set GRADLE_VERSION=8.9
set GRADLE_DIR=%USERPROFILE%\.gradle\manual

if not exist "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" (
    echo Please run gradlew from a Unix environment.
    exit /b 1
)

call "%GRADLE_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat" %*
