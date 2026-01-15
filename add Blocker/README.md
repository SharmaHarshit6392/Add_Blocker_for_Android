# Network Ad Blocker

A powerful Windows application that blocks ads across your entire network by acting as a DNS server. This application intercepts DNS requests and blocks known advertising domains, providing ad-free browsing for all devices on your network.

## Features

- **Network-Wide Ad Blocking**: Block ads on all devices connected to your network
- **DNS-Based Filtering**: Works at the DNS level, blocking ads before they load
- **User-Friendly GUI**: Easy-to-use interface built with JavaFX
- **Customizable Blocklist**: Add or remove domains as needed
- **Auto-Update**: Download and update blocklists from popular sources
- **Real-Time Monitoring**: See blocked and allowed requests in real-time
- **Pre-loaded Blocklist**: Comes with thousands of ad domains pre-configured

## How It Works

The application creates a local DNS server on your computer that:
1. Receives DNS queries from devices on your network
2. Checks if the requested domain is on the blocklist
3. Blocks ad domains by returning an error response
4. Forwards legitimate requests to upstream DNS servers (Google DNS)

## Requirements

- **Java 11 or higher** with JavaFX support
- **Administrator privileges** (required to run DNS server on port 53)
- **Windows Operating System**

## Setup Instructions

### 1. Install JavaFX

If you don't have JavaFX, download it from:
- [OpenJFX](https://openjfx.io/)
- Or use a JDK that includes JavaFX (like Liberica JDK Full)

### 2. Run the Application

**Important**: You must run this application as Administrator for it to bind to port 53.

Right-click on your IDE or terminal and select "Run as Administrator", then:

```bash
java --module-path "path\to\javafx-sdk\lib" --add-modules javafx.controls,javafx.fxml -cp bin App
```

Or if using VS Code, configure your launch.json to run as administrator.

### 3. Configure Your Network

Once the application is running:

1. Click "Start Ad Blocker"
2. Note the IP address displayed (e.g., 192.168.1.100)
3. On each device you want to protect, change the DNS settings to use this IP address

#### Windows DNS Configuration:
- Open Settings → Network & Internet → Change adapter options
- Right-click your network adapter → Properties
- Select "Internet Protocol Version 4 (TCP/IPv4)" → Properties
- Select "Use the following DNS server addresses"
- Enter your computer's IP address as the Preferred DNS server
- Click OK

#### Mobile Devices:
- iOS: Settings → Wi-Fi → Tap your network → Configure DNS → Manual
- Android: Settings → Wi-Fi → Long press your network → Modify network → Advanced → DNS

### 4. Start Blocking Ads

Once DNS is configured, all requests from your devices will go through the ad blocker. You'll see real-time activity in the application log.

## Using the Application

### Control Panel

- **Start/Stop Ad Blocker**: Toggle the DNS server on/off
- **Update Blocklist**: Download the latest ad domain lists from online sources
- **Add Custom Domain**: Block specific domains manually
- **Remove Domain**: Unblock previously blocked domains

### Activity Log

The log shows:
- 🚫 BLOCKED: Domains that were blocked
- ✓ ALLOWED: Domains that were allowed through
- Real-time statistics of blocked vs. allowed requests

### Blocklist Management

The application maintains a `blocklist.txt` file with all blocked domains. You can:
- Edit this file manually
- Use the GUI to add/remove domains
- Update from online sources (fetches from popular blocklist repositories)

## Default Blocklist Includes

- Google Ads (DoubleClick, AdSense, AdWords)
- Facebook Ads
- YouTube Ads
- Twitter/LinkedIn/Reddit Ads
- Outbrain, Taboola
- And thousands more from community-maintained lists

## Troubleshooting

### "Port 53 is already in use"
- Make sure you're running as Administrator
- Check if another DNS service is running (disable Windows DNS Client service temporarily)
- Restart your computer

### DNS Not Working
- Verify the application shows "Status: Running"
- Ensure your device's DNS is correctly set to your computer's IP
- Check that Windows Firewall isn't blocking port 53

### Ads Still Appearing
- Some ads are served from the same domain as content and can't be blocked
- Update the blocklist for the latest ad domains
- Add specific domains manually if you notice them

## Building from Source

The project structure:
```
add Blocker/
├── src/
│   ├── App.java              # Main entry point
│   ├── AdBlockerGUI.java     # JavaFX GUI
│   ├── DNSServer.java        # DNS server implementation
│   └── BlocklistManager.java # Blocklist management
├── bin/                       # Compiled classes
├── lib/                       # Dependencies
├── blocklist.txt             # Domain blocklist (generated)
└── README.md                 # This file
```

To compile:
```bash
javac --module-path "path\to\javafx-sdk\lib" --add-modules javafx.controls -d bin src/*.java
```

## Security & Privacy

- This application runs locally on your machine
- No data is sent to external servers except DNS queries to upstream servers
- All filtering happens on your computer
- Open source - review the code yourself

## Contributing

Feel free to:
- Add more domains to the blocklist
- Improve the blocking algorithm
- Enhance the GUI
- Submit bug reports and feature requests

## License

This project is for educational purposes. Use responsibly and in accordance with your network's policies.

## Credits

Blocklists sourced from:
- [StevenBlack/hosts](https://github.com/StevenBlack/hosts)
- [AdAway](https://adaway.org/)

---

**Warning**: Running a DNS server on your network may violate some ISP terms of service. Use at your own discretion.
