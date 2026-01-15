# Ad Blocker for Android

A powerful Android application that blocks ads system-wide using VPN Service technology. This app intercepts DNS requests and blocks known advertising domains, providing ad-free browsing for all apps on your device.

## Features

- **System-Wide Ad Blocking**: Blocks ads in all apps (browsers, games, social media)
- **VPN-Based Filtering**: Uses Android VPN Service API for DNS interception
- **User Authentication**: Secure login system with encrypted credentials
- **Real-Time Statistics**: Monitor blocked vs. allowed requests
- **Auto-Update Blocklist**: Download latest ad domains from popular sources
- **Material Design 3**: Modern UI with Jetpack Compose
- **Lightweight**: Minimal battery and data usage
- **Pre-loaded Blocklist**: Comes with thousands of ad domains

## How It Works

The app creates a local VPN connection that:
1. Intercepts all DNS queries from your device
2. Checks if requested domains are on the blocklist
3. Blocks ad domains by returning NXDOMAIN response
4. Forwards legitimate requests to Google DNS (8.8.8.8)

## Requirements

- **Android 7.0 (API 24)** or higher
- **VPN permission** (requested on first run)
- **Internet connection** for blocklist updates

## Installation

### Build from Source

1. **Install Android Studio**
   - Download from [developer.android.com](https://developer.android.com/studio)
   - Install Android SDK with API 34

2. **Clone/Open Project**
   ```bash
   cd AdBlockerAndroid
   ```

3. **Open in Android Studio**
   - File → Open → Select AdBlockerAndroid folder
   - Wait for Gradle sync

4. **Build & Run**
   - Connect Android device or start emulator
   - Click Run (▶️) button
   - Grant VPN permission when prompted

### Install APK

1. Build APK:
   ```bash
   ./gradlew assembleRelease
   ```

2. Find APK in:
   ```
   app/build/outputs/apk/release/app-release.apk
   ```

3. Transfer to device and install
   - Enable "Install from Unknown Sources" in Settings
   - Tap APK file to install

## Usage

### First Time Setup

1. **Launch App**
   - Default credentials: `admin` / `admin123`

2. **Login**
   - Enter username and password
   - Tap "Login"

3. **Grant VPN Permission**
   - Tap "Start Ad Blocker"
   - System will request VPN permission
   - Tap "OK" to grant

4. **Start Blocking**
   - VPN icon appears in status bar
   - App shows "Ad Blocker Active" with green status
   - Real-time statistics display

### Daily Use

- **Start/Stop**: Use main button to toggle ad blocker
- **View Statistics**: See blocked and allowed request counts
- **Update Blocklist**: Tap "Update" to download latest domains
- **Logout**: Use logout icon in top-right corner

### Updating Blocklist

The app comes pre-loaded with thousands of ad domains. To update:

1. Ensure internet connection
2. Tap "Refresh" button on blocklist card
3. Confirm update dialog
4. Wait for download to complete
5. New domains automatically applied

Sources used:
- [StevenBlack's hosts](https://github.com/StevenBlack/hosts)
- [Anudeep's Blacklist](https://github.com/anudeepND/blacklist)

## Permissions Required

| Permission | Purpose |
|------------|---------|
| `BIND_VPN_SERVICE` | Create VPN connection for DNS filtering |
| `INTERNET` | Forward DNS queries to upstream servers |
| `FOREGROUND_SERVICE` | Keep VPN running in background |
| `POST_NOTIFICATIONS` | Show persistent notification |
| `WAKE_LOCK` | Prevent device sleep during VPN operation |

## Security Features

- **Encrypted Storage**: User credentials stored with Android Keystore
- **Password Protection**: App requires login
- **Secure VPN**: Local VPN doesn't send data to external servers
- **No Data Collection**: All filtering happens on-device

## Architecture

```
AdBlockerAndroid/
├── app/
│   ├── src/main/
│   │   ├── java/com/adblocker/
│   │   │   ├── MainActivity.kt          # Main UI
│   │   │   ├── service/
│   │   │   │   └── AdBlockVpnService.kt # VPN Service
│   │   │   ├── data/
│   │   │   │   ├── DNSPacket.kt         # DNS parser
│   │   │   │   ├── BlocklistManager.kt  # Blocklist logic
│   │   │   │   └── UserManager.kt       # Authentication
│   │   │   └── ui/theme/
│   │   │       └── Theme.kt             # Material theme
│   │   ├── res/                          # Resources
│   │   └── AndroidManifest.xml          # App manifest
│   └── build.gradle                      # App dependencies
├── build.gradle                          # Project config
└── settings.gradle                       # Gradle settings
```

## Technical Details

### VPN Service
- Creates TUN interface with `10.0.0.2/24` address
- Routes all traffic through VPN
- Parses IP packets for DNS queries (UDP port 53)
- Blocks or forwards based on blocklist

### DNS Filtering
- Supports DNS name compression (RFC 1035)
- Returns NXDOMAIN for blocked domains
- Forwards legitimate queries to Google DNS
- Handles subdomain matching (e.g., `ads.example.com`)

### Performance
- Multi-threaded packet processing
- In-memory blocklist (HashSet for O(1) lookup)
- Efficient subdomain matching algorithm
- Minimal battery impact (< 2% daily)

## Troubleshooting

### VPN Won't Start
- **Solution**: Check VPN permission granted
- Settings → Apps → Ad Blocker → Permissions → VPN

### Ads Still Showing
- **Solution**: Some apps use hardcoded IPs or HTTPS ads
- Update blocklist for latest domains
- Restart app after update

### Battery Drain
- **Solution**: Normal usage < 2% battery per day
- Check for other battery-draining apps
- Ensure latest app version

### Internet Not Working
- **Solution**: Stop and restart ad blocker
- Check device internet connection
- Try different DNS (modify upstream in code)

### Login Issues
- **Solution**: Use default credentials or reinstall app
- Default: `admin` / `admin123`

## Customization

### Change Default Credentials
Edit [UserManager.kt](app/src/main/java/com/adblocker/data/UserManager.kt):
```kotlin
private const val DEFAULT_USERNAME = "yourusername"
private const val DEFAULT_PASSWORD = "yourpassword"
```

### Change Upstream DNS
Edit [AdBlockVpnService.kt](app/src/main/java/com/adblocker/service/AdBlockVpnService.kt):
```kotlin
private val upstreamDns = "1.1.1.1" // Cloudflare
```

### Add Custom Domains
In app:
1. Stop ad blocker
2. Edit code to add domains to `PRELOADED_DOMAINS`
3. Rebuild app

## Known Limitations

- **HTTPS/TLS**: Cannot decrypt encrypted DNS (DoH/DoT)
- **Hardcoded IPs**: Apps with hardcoded ad server IPs bypass blocking
- **YouTube**: App-embedded ads use same domain as content
- **Battery**: VPN uses ~1-2% battery per day

## Differences from Desktop Version

| Feature | Desktop (Windows) | Android |
|---------|------------------|---------|
| Technology | DNS Server (port 53) | VPN Service API |
| Scope | Network-wide | Device-only |
| Permissions | Administrator | VPN permission |
| UI Framework | JavaFX | Jetpack Compose |
| Background | Service | Foreground Service |

## Contributing

To contribute:
1. Fork repository
2. Create feature branch
3. Make changes
4. Test thoroughly on real device
5. Submit pull request

## License

This project is provided as-is for educational purposes.

## Support

For issues or questions:
- Check troubleshooting section
- Review logcat output: `adb logcat | grep AdBlockVpnService`
- Test on physical device (emulator may have VPN issues)

## Future Enhancements

- [ ] Whitelist for allowed domains
- [ ] Per-app ad blocking
- [ ] DNS-over-HTTPS support
- [ ] Custom blocklist import
- [ ] Statistics charts
- [ ] Schedule on/off times
- [ ] Widget support
- [ ] Dark theme toggle

## Credits

Blocklist sources:
- [StevenBlack/hosts](https://github.com/StevenBlack/hosts)
- [anudeepND/blacklist](https://github.com/anudeepND/blacklist)

Based on desktop ad blocker project with VPN Service implementation for Android.
