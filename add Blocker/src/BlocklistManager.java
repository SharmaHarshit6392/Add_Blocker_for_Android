import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the blocklist of ad domains
 */
public class BlocklistManager {
    private Set<String> blockedDomains;
    private Set<String> wildcardDomains;
    private static final String BLOCKLIST_FILE = "blocklist.txt";
    
    // Popular ad domain lists
    private static final String[] DEFAULT_BLOCKLISTS = {
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        "https://adaway.org/hosts.txt"
    };

    public BlocklistManager() {
        this.blockedDomains = ConcurrentHashMap.newKeySet();
        this.wildcardDomains = ConcurrentHashMap.newKeySet();
        loadBlocklist();
    }

    private void loadBlocklist() {
        File file = new File(BLOCKLIST_FILE);
        if (file.exists()) {
            loadFromFile(file);
        } else {
            // Load default blocklist
            loadDefaultBlocklist();
            saveBlocklist();
        }
    }

    private void loadFromFile(File file) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    addDomain(line);
                }
            }
            System.out.println("Loaded " + blockedDomains.size() + " domains from blocklist");
        } catch (IOException e) {
            System.err.println("Error loading blocklist: " + e.getMessage());
        }
    }

    private void loadDefaultBlocklist() {
        System.out.println("Loading default blocklist...");
        
        // Add common ad domains
        String[] commonAdDomains = {
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "google-analytics.com",
            "scorecardresearch.com",
            "2mdn.net",
            "adnxs.com",
            "advertising.com",
            "outbrain.com",
            "taboola.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com",
            "ads.youtube.com",
            "ads.facebook.com",
            "ads.twitter.com",
            "ads.linkedin.com",
            "ads.reddit.com",
            "adserver.yahoo.com",
            "ads.yahoo.com",
            "pubads.g.doubleclick.net",
            "ad.doubleclick.net",
            "static.doubleclick.net",
            "m.doubleclick.net",
            "mediavisor.doubleclick.net",
            "adservice.google.co.in",
            "adservice.google.co.uk",
            "googleads.g.doubleclick.net",
            "partner.googleadservices.com",
            "tpc.googlesyndication.com",
            "video-ad-stats.googlesyndication.com",
            "pagead-tpc.l.google.com",
            "adclick.g.doublecklick.net",
            "spclient.wg.spotify.com",
            "ads-fa.spotify.com",
            "analytics.spotify.com",
            "crashdump.spotify.com"
        };
        
        for (String domain : commonAdDomains) {
            addDomain(domain);
        }
        
        System.out.println("Loaded " + blockedDomains.size() + " default ad domains");
    }

    public void downloadAndUpdateBlocklist() {
        System.out.println("Downloading updated blocklists...");
        int initialSize = blockedDomains.size();
        
        // Disabled auto-download to prevent over-blocking
        // Users should manually add domains they want to block
        System.out.println("⚠️  Auto-download disabled. Use 'Add Domain' to customize blocklist.");
        System.out.println("Current blocklist size: " + blockedDomains.size() + " domains");
    }

    private void downloadBlocklist(String urlString) throws IOException {
        try {
            URL url = new URI(urlString).toURL();
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty("User-Agent", "AdBlocker/1.0");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    
                    // Parse hosts file format (127.0.0.1 or 0.0.0.0 followed by domain)
                    if (line.startsWith("127.0.0.1") || line.startsWith("0.0.0.0")) {
                        String[] parts = line.split("\\s+");
                        if (parts.length >= 2) {
                            String domain = parts[1].trim();
                            if (!domain.equals("localhost") && !domain.isEmpty()) {
                                addDomain(domain);
                            }
                        }
                    }
                }
            }
        } catch (java.net.URISyntaxException e) {
            throw new IOException("Invalid URL: " + urlString, e);
        }
    }

    public void addDomain(String domain) {
        domain = domain.toLowerCase().trim();
        if (domain.startsWith("*.")) {
            wildcardDomains.add(domain.substring(2));
        } else {
            blockedDomains.add(domain);
        }
    }

    public void removeDomain(String domain) {
        domain = domain.toLowerCase().trim();
        blockedDomains.remove(domain);
        wildcardDomains.remove(domain);
    }

    public boolean isBlocked(String domain) {
        domain = domain.toLowerCase().trim();
        
        // Check exact match first
        if (blockedDomains.contains(domain)) {
            System.out.println("[DEBUG] Exact match blocked: " + domain);
            return true;
        }
        
        // Check if domain ends with a blocked parent domain
        // Only match if preceded by a dot to avoid over-blocking
        for (String blocked : blockedDomains) {
            // Only block subdomains (ads.google.com blocks googlesyndication.com but NOT google.com)
            if (domain.endsWith("." + blocked)) {
                System.out.println("[DEBUG] Subdomain match blocked: " + domain + " (parent: " + blocked + ")");
                return true;
            }
        }
        
        // Check wildcard domains
        for (String wildcardDomain : wildcardDomains) {
            if (domain.equals(wildcardDomain) || domain.endsWith("." + wildcardDomain)) {
                System.out.println("[DEBUG] Wildcard match blocked: " + domain);
                return true;
            }
        }
        
        return false;
    }

    public void saveBlocklist() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(BLOCKLIST_FILE))) {
            writer.println("# Ad Blocker Domain List");
            writer.println("# Generated on " + new Date());
            writer.println();
            
            List<String> sortedDomains = new ArrayList<>(blockedDomains);
            Collections.sort(sortedDomains);
            
            for (String domain : sortedDomains) {
                writer.println(domain);
            }
            
            for (String domain : wildcardDomains) {
                writer.println("*." + domain);
            }
            
            System.out.println("Blocklist saved to " + BLOCKLIST_FILE);
        } catch (IOException e) {
            System.err.println("Error saving blocklist: " + e.getMessage());
        }
    }

    public int getBlockedDomainCount() {
        return blockedDomains.size() + wildcardDomains.size();
    }

    public Set<String> getBlockedDomains() {
        return new HashSet<>(blockedDomains);
    }
}
