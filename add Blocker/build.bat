@echo off
echo Building Cyber Ad Blocker...
echo.

REM Compile
echo [1/3] Compiling Java files...
javac --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -d bin src\*.java

if %errorLevel% neq 0 (
    echo [ERROR] Compilation failed!
    pause
    exit /b 1
)
echo [OK] Compilation successful
echo.

REM Create JAR
echo [2/3] Creating JAR file...
cd bin
jar cfe AdBlocker.jar App *.class
cd ..

if %errorLevel% neq 0 (
    echo [ERROR] JAR creation failed!
    pause
    exit /b 1
)
echo [OK] JAR created: bin\AdBlocker.jar
echo.

REM Create installer (requires jpackage)
echo [3/3] Creating Windows installer...
jpackage --type exe ^
  --name "CyberAdBlocker" ^
  --app-version "1.0" ^
  --vendor "Harshit" ^
  --description "Network-wide Ad Blocker with Maximum Security" ^
  --input bin ^
  --main-jar AdBlocker.jar ^
  --main-class App ^
  --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" ^
  --add-modules javafx.controls ^
  --win-console ^
  --win-menu ^
  --win-shortcut

if %errorLevel% neq 0 (
    echo [WARNING] Installer creation failed or jpackage not available
    echo [INFO] You can still use the JAR file: bin\AdBlocker.jar
) else (
    echo [OK] Installer created: CyberAdBlocker-1.0.exe
)

echo.
echo ════════════════════════════════════════════════════
echo BUILD COMPLETE!
echo ════════════════════════════════════════════════════
echo.
echo Files created:
echo   - bin\AdBlocker.jar (portable)
echo   - CyberAdBlocker-1.0.exe (installer, if jpackage succeeded)
echo.
echo To run: Right-click run.bat and select "Run as Administrator"
echo.
pause
