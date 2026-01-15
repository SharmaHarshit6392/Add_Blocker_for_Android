# Quick Start Guide

## Step 1: Configure JavaFX Path

You need to update the JavaFX path in two files:

### 1. Update `.vscode/settings.json`
Replace `C:\\path\\to\\javafx-sdk` with your actual JavaFX SDK path, for example:
```json
"C:\\Users\\Harshit\\Downloads\\javafx-sdk-21\\lib\\**\\*.jar"
```

### 2. Update `.vscode/launch.json`
Replace `C:\\path\\to\\javafx-sdk\\lib` with your actual JavaFX lib path, for example:
```json
"C:\\Users\\Harshit\\Downloads\\javafx-sdk-21\\lib"
```

## Step 2: Run the Application

### Option A: Using VS Code (Recommended)
1. **IMPORTANT**: Run VS Code as Administrator
   - Right-click VS Code icon → "Run as administrator"
   - This is required for the DNS server to bind to port 53

2. Open the project in VS Code
3. Press `F5` or click Run → Start Debugging
4. The application should launch

### Option B: Using Terminal
1. Open PowerShell as Administrator
2. Navigate to the project folder:
   ```powershell
   cd "c:\Users\Harshit\Documents\Java Projects\add Blocker\add Blocker"
   ```

3. Compile the project:
   ```powershell
   javac --module-path "C:\path\to\javafx-sdk\lib" --add-modules javafx.controls -d bin src\*.java
   ```

4. Run the application:
   ```powershell
   java --module-path "C:\path\to\javafx-sdk\lib" --add-modules javafx.controls -cp bin App
   ```

## Step 3: Start Blocking Ads

1. Click "Start Ad Blocker" in the application
2. Note your computer's IP address (displayed in the status)
3. Configure your devices to use this IP as DNS server
4. Enjoy ad-free browsing!

## Troubleshooting

### "Error: JavaFX runtime components are missing"
- Make sure you've updated the paths in settings.json and launch.json
- Verify JavaFX is properly downloaded and extracted

### "Port 53 is already in use"
- Make sure you're running as Administrator
- Stop any other DNS services running on your PC

### "Module not found" errors
- Ensure your JavaFX path is correct
- Check that JavaFX lib folder contains .jar files

## Where is JavaFX typically installed?

Common locations:
- `C:\Program Files\Java\javafx-sdk-21\lib`
- `C:\Users\YourName\Downloads\javafx-sdk-21\lib`
- `C:\JavaFX\javafx-sdk-21\lib`

The lib folder should contain files like:
- javafx.base.jar
- javafx.controls.jar
- javafx.graphics.jar
- And several .dll files
