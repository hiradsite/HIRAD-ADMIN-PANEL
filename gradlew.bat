@echo off
setlocal EnableExtensions
set "GRADLE_VERSION=9.3.0"
set "GRADLE_HOME=%USERPROFILE%\.gradle\hirad-bootstrap\gradle-%GRADLE_VERSION%"
set "GRADLE_ZIP=%USERPROFILE%\.gradle\hirad-bootstrap\gradle-%GRADLE_VERSION%-bin.zip"

if not exist "%GRADLE_HOME%\bin\gradle.bat" (
  echo [HIRAD] Gradle %GRADLE_VERSION% is not installed. Downloading it now...
  if not exist "%USERPROFILE%\.gradle\hirad-bootstrap" mkdir "%USERPROFILE%\.gradle\hirad-bootstrap"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'; Expand-Archive -LiteralPath '%GRADLE_ZIP%' -DestinationPath '%USERPROFILE%\.gradle\hirad-bootstrap' -Force"
  if errorlevel 1 (
    echo [ERROR] Gradle download failed. Check your internet connection and try again.
    exit /b 1
  )
)

call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
