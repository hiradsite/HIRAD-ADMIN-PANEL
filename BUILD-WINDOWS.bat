@echo off
cd /d "%~dp0"
echo ==========================================
echo      HIRAD ADMIN PANEL - BUILD TOOL
echo      Minecraft Forge 1.21.11
echo ==========================================
where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java was not found. Install a 64-bit JDK 21 and try again.
  pause
  exit /b 1
)
java -version
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo [BUILD FAILED] Check the error above. The first build needs internet access
  echo to download Gradle, ForgeGradle and Minecraft/Forge dependencies.
  pause
  exit /b 1
)
echo.
echo [SUCCESS] Your mod JAR is in build\libs\
explorer "%~dp0build\libs"
pause
