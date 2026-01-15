/**
 * Network Ad Blocker Application with Maximum Security
 * - User Authentication (password-protected)
 * - Encrypted Configuration
 * - Audit Logging
 * - Role-Based Access Control
 */
public class App {
    private static EncryptionUtil encryptionUtil;
    private static UserManager userManager;
    private static AuditLogger auditLogger;
    private static boolean authenticated = false;

    public static void main(String[] args) throws Exception {
        System.out.println("╔════════════════════════════════════════════════════╗");
        System.out.println("║        CYBER AD BLOCKER - SECURE VERSION           ║");
        System.out.println("║     Maximum Protection & Authentication Enabled     ║");
        System.out.println("╚════════════════════════════════════════════════════╝");
        System.out.println();

        // Initialize security components
        System.out.println("[INIT] Initializing security systems...");
        
        // Create encryption utility (uses master key)
        String masterKey = "CyberAdBlocker2025"; // In production, use environment variable
        encryptionUtil = new EncryptionUtil(masterKey);
        
        // Create audit logger
        auditLogger = new AuditLogger();
        System.out.println("[INIT] ✓ Audit logging initialized");
        
        // Create user manager
        userManager = new UserManager(encryptionUtil, auditLogger);
        System.out.println("[INIT] ✓ User authentication system initialized");
        System.out.println();

        // Launch JavaFX on the FX Application Thread
        System.out.println("[AUTH] Launching authentication portal...");
        AdBlockerGUI.launchAuthenticationAndApp(userManager, auditLogger, encryptionUtil);
    }
}
