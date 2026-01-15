import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * DNS Server that intercepts DNS requests and blocks ad domains
 */
public class DNSServer {
    private static final int DNS_PORT = 53;
    private static final String UPSTREAM_DNS = "8.8.8.8"; // Google DNS
    private DatagramSocket serverSocket;
    private BlocklistManager blocklistManager;
    private ExecutorService threadPool;
    private volatile boolean running = false;
    private DNSServerListener listener;

    public interface DNSServerListener {
        void onRequestBlocked(String domain);
        void onRequestAllowed(String domain);
        void onServerStarted(String address, int port);
        void onServerStopped();
        void onError(String error);
    }

    public DNSServer(BlocklistManager blocklistManager) {
        this.blocklistManager = blocklistManager;
        this.threadPool = Executors.newFixedThreadPool(10);
    }

    public void setListener(DNSServerListener listener) {
        this.listener = listener;
    }

    public void start() throws IOException {
        try {
            serverSocket = new DatagramSocket(DNS_PORT);
            running = true;
            
            String localAddress = InetAddress.getLocalHost().getHostAddress();
            if (listener != null) {
                listener.onServerStarted(localAddress, DNS_PORT);
            }
            
            System.out.println("DNS Server started on " + localAddress + ":" + DNS_PORT);
            System.out.println("Set this IP as your DNS server to block ads network-wide");
            
            while (running) {
                try {
                    byte[] buffer = new byte[512];
                    DatagramPacket request = new DatagramPacket(buffer, buffer.length);
                    serverSocket.receive(request);
                    
                    threadPool.execute(() -> handleDNSRequest(request));
                } catch (SocketException e) {
                    if (running) {
                        System.err.println("Socket error: " + e.getMessage());
                    }
                }
            }
        } catch (BindException e) {
            String error = "Port 53 is already in use. Please run as Administrator or stop other DNS services.";
            if (listener != null) {
                listener.onError(error);
            }
            throw new IOException(error, e);
        }
    }

    private void handleDNSRequest(DatagramPacket request) {
        try {
            byte[] requestData = Arrays.copyOf(request.getData(), request.getLength());
            String domain = extractDomain(requestData);
            
            if (domain != null && blocklistManager.isBlocked(domain)) {
                // Block the request - return NXDOMAIN or blocked IP
                byte[] response = createBlockedResponse(requestData);
                sendResponse(response, request.getAddress(), request.getPort());
                
                if (listener != null) {
                    listener.onRequestBlocked(domain);
                }
                System.out.println("BLOCKED: " + domain);
            } else {
                // Forward to upstream DNS
                byte[] response = forwardToUpstreamDNS(requestData);
                sendResponse(response, request.getAddress(), request.getPort());
                
                if (listener != null && domain != null) {
                    listener.onRequestAllowed(domain);
                }
                if (domain != null) {
                    System.out.println("ALLOWED: " + domain);
                }
            }
        } catch (Exception e) {
            System.err.println("Error handling DNS request: " + e.getMessage());
        }
    }

    private String extractDomain(byte[] dnsQuery) {
        try {
            // Skip DNS header (12 bytes)
            int pos = 12;
            StringBuilder domain = new StringBuilder();
            
            while (pos < dnsQuery.length && dnsQuery[pos] != 0) {
                int length = dnsQuery[pos] & 0xFF;
                if (length == 0) break;
                
                if (domain.length() > 0) {
                    domain.append(".");
                }
                
                pos++;
                for (int i = 0; i < length && pos < dnsQuery.length; i++) {
                    domain.append((char) dnsQuery[pos++]);
                }
            }
            
            return domain.length() > 0 ? domain.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] createBlockedResponse(byte[] request) {
        byte[] response = Arrays.copyOf(request, request.length);
        
        // Set response flags
        response[2] = (byte) 0x81; // Response, recursion desired
        response[3] = (byte) 0x83; // NXDOMAIN (name error)
        
        // Set answer count to 0
        response[6] = 0;
        response[7] = 0;
        
        return response;
    }

    private byte[] forwardToUpstreamDNS(byte[] request) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(5000); // 5 second timeout
            
            InetAddress dnsServer = InetAddress.getByName(UPSTREAM_DNS);
            DatagramPacket packet = new DatagramPacket(request, request.length, dnsServer, DNS_PORT);
            socket.send(packet);
            
            byte[] buffer = new byte[512];
            DatagramPacket response = new DatagramPacket(buffer, buffer.length);
            socket.receive(response);
            
            return Arrays.copyOf(response.getData(), response.getLength());
        }
    }

    private void sendResponse(byte[] response, InetAddress address, int port) {
        try {
            DatagramPacket packet = new DatagramPacket(response, response.length, address, port);
            serverSocket.send(packet);
        } catch (IOException e) {
            System.err.println("Error sending response: " + e.getMessage());
        }
    }

    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
        threadPool.shutdown();
        if (listener != null) {
            listener.onServerStopped();
        }
        System.out.println("DNS Server stopped");
    }

    public boolean isRunning() {
        return running;
    }
}
