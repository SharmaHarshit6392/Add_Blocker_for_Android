# Deployment Guide - Cyber Ad Blocker

## Option 1: JAR File Distribution (Recommended)

### Create Executable JAR

1. **Create manifest file** (`manifest.txt`):
```text
Main-Class: App
```

2. **Compile all files**:
```bash
javac --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -d bin src\*.java
```

3. **Create JAR**:
```bash
cd bin
jar cfm AdBlocker.jar ..\manifest.txt *.class
```

4. **Run the JAR**:
```bash
java --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -jar AdBlocker.jar
```

---

## Option 2: jpackage (Native Installer) - BEST

Creates a Windows `.exe` installer with bundled JRE - users don't need Java installed!

### Requirements
- JDK 14+ (you have JDK 22 ✓)
- JavaFX SDK

### Create Windows Installer

```bash
jpackage --type exe ^
  --name "CyberAdBlocker" ^
  --app-version "1.0" ^
  --vendor "Harshit" ^
  --description "Network-wide Ad Blocker with Maximum Security" ^
  --icon icon.ico ^
  --input bin ^
  --main-jar AdBlocker.jar ^
  --main-class App ^
  --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" ^
  --add-modules javafx.controls ^
  --win-console ^
  --win-dir-chooser ^
  --win-menu ^
  --win-shortcut
```

This creates:
- `CyberAdBlocker-1.0.exe` - Windows installer
- Includes Java Runtime (no Java needed!)
- Creates Start Menu shortcut
- Professional installation experience

---

## Option 3: Portable Package

Create a folder with everything needed:

### Structure:
```
CyberAdBlocker-Portable/
├── AdBlocker.jar
├── lib/
│   └── javafx-sdk-21.0.9/
│       └── lib/
│           ├── javafx.base.jar
│           ├── javafx.controls.jar
│           └── ...
├── jre/  (optional - bundle Java)
├── run.bat
└── README.txt
```

### Create `run.bat`:
```batch
@echo off
echo ╔════════════════════════════════════════════════════╗
echo ║        CYBER AD BLOCKER - SECURE VERSION           ║
echo ║     Maximum Protection ^& Authentication Enabled     ║
echo ╚════════════════════════════════════════════════════╝
echo.
echo Starting application...
echo ⚠️  REQUIRES ADMINISTRATOR PRIVILEGES
echo.

java --module-path "lib\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -jar AdBlocker.jar

pause
```

### Create `README.txt`:
```text
CYBER AD BLOCKER - Portable Edition

REQUIREMENTS:
- Windows 10/11
- Administrator privileges
- Java 21+ installed (if not bundled)

INSTALLATION:
1. Extract this folder anywhere
2. Right-click "run.bat"
3. Select "Run as Administrator"
4. Login with your credentials

DEFAULT CREDENTIALS:
Username: Harshit
Password: admin123

FIRST TIME SETUP:
1. Start the application
2. Click "Start Shield"
3. Configure device DNS to your PC's IP
4. Enjoy ad-free browsing!

SUPPORT:
For issues, check audit.log for errors
```

---

## Option 4: MSI Installer with WiX Toolset

For professional deployment:

1. Install WiX Toolset
2. Create installer definition
3. Build MSI package
4. Distribute via Microsoft Store or website

---

## Recommended Deployment Steps

### For Personal Use:
1. Use **jpackage** to create an `.exe` installer
2. Run installer on your PC
3. Start from Start Menu

### For Distribution:
1. Create portable package with `run.bat`
2. Zip the folder
3. Share the ZIP file
4. Users extract and run `run.bat` as admin

### For Professional Distribution:
1. Use **jpackage** to create signed `.exe`
2. Code-sign the executable (optional)
3. Create website/GitHub release
4. Provide installation guide

---

## Quick Deployment Commands

### Step 1: Compile
```bash
javac --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -d bin src\*.java
```

### Step 2: Create JAR
```bash
cd bin
jar cfe AdBlocker.jar App *.class
cd ..
```

### Step 3: Create Installer (jpackage)
```bash
jpackage --type exe --name CyberAdBlocker --app-version 1.0 --input bin --main-jar AdBlocker.jar --main-class App --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls --win-menu --win-shortcut
```

### Result:
- **Output**: `CyberAdBlocker-1.0.exe` (Windows Installer)
- **Size**: ~100-200 MB (includes Java + JavaFX)
- **Installation**: Double-click to install
- **No Java required** on target machines!

---

## Distribution Checklist

Before distributing:

- [ ] Change default password
- [ ] Test on clean Windows machine
- [ ] Include LICENSE file
- [ ] Add README with setup instructions
- [ ] Test installer/package
- [ ] Document system requirements
- [ ] Add contact/support information
- [ ] Consider code signing (for trusted installer)

---

## System Requirements for End Users

**Minimum:**
- Windows 10 (64-bit)
- 2 GB RAM
- 100 MB disk space
- Administrator privileges

**Recommended:**
- Windows 11
- 4 GB RAM
- 200 MB disk space
- Stable network connection

---

## Firewall & Antivirus Notes

Your app may be flagged because it:
1. Runs on port 53 (DNS)
2. Intercepts network traffic
3. Uses encryption

**To prevent false positives:**
- Code-sign your executable
- Submit to antivirus vendors for whitelisting
- Provide clear documentation
- Include SHA-256 hash for verification

---

## Auto-Update System (Future Enhancement)

Consider adding:
- Version checking
- Automatic blocklist updates
- Self-updating mechanism
- Update notifications

---

## Cloud Deployment (Advanced)

Deploy as a service:
1. Set up Windows Server/VPS
2. Install as Windows Service
3. Configure DNS forwarding
4. Provide remote management
5. Multiple client support

---

**Need help with any deployment option? Let me know!**
