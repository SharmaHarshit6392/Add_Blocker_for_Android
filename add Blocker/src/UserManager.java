import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * User authentication and authorization system
 */
public class UserManager {
    private Map<String, User> users;
    private User currentUser;
    private EncryptionUtil encryptionUtil;
    private static final String USERS_FILE = "users.secure";
    private AuditLogger auditLogger;

    public static class User {
        public String username;
        public String passwordHash;
        public String role; // ADMIN, USER
        public long createdAt;
        public boolean isActive;

        public User(String username, String passwordHash, String role) {
            this.username = username;
            this.passwordHash = passwordHash;
            this.role = role;
            this.createdAt = System.currentTimeMillis();
            this.isActive = true;
        }
    }

    public UserManager(EncryptionUtil encryptionUtil, AuditLogger auditLogger) {
        this.users = new ConcurrentHashMap<>();
        this.encryptionUtil = encryptionUtil;
        this.auditLogger = auditLogger;
        initializeUsers();
    }

    private void initializeUsers() {
        File usersFile = new File(USERS_FILE);
        if (usersFile.exists()) {
            loadUsers();
        } else {
            createDefaultAdmin();
            saveUsers();
        }
    }

    private void createDefaultAdmin() {
        try {
            String defaultPassword = "Harshit@2006"; // Change this!
            String hash = EncryptionUtil.hashPassword(defaultPassword);
            User admin = new User("Harshit", hash, "ADMIN");
            users.put("Harshit", admin);
            
            System.out.println("⚠️  DEFAULT ADMIN CREATED");
            System.out.println("    Username: Harshit");
            System.out.println("    Password: admin123");
            System.out.println("⚠️  CHANGE THIS PASSWORD IMMEDIATELY!");
        } catch (Exception e) {
            System.err.println("Error creating default admin: " + e.getMessage());
        }
    }

    public boolean authenticate(String username, String password) {
        try {
            User user = users.get(username);
            if (user == null || !user.isActive) {
                auditLogger.log("FAILED_LOGIN", username, "User not found or inactive");
                return false;
            }

            if (EncryptionUtil.verifyPassword(password, user.passwordHash)) {
                currentUser = user;
                auditLogger.log("LOGIN_SUCCESS", username, "User logged in");
                return true;
            } else {
                auditLogger.log("FAILED_LOGIN", username, "Invalid password");
                return false;
            }
        } catch (Exception e) {
            System.err.println("Authentication error: " + e.getMessage());
            return false;
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void logout() {
        if (currentUser != null) {
            auditLogger.log("LOGOUT", currentUser.username, "User logged out");
            currentUser = null;
        }
    }

    public boolean hasPermission(String permission) {
        if (currentUser == null) return false;
        
        if ("ADMIN".equals(currentUser.role)) {
            return true; // Admins have all permissions
        }
        
        // Add role-based permissions as needed
        return false;
    }

    public void createUser(String username, String password, String role) throws Exception {
        if (!hasPermission("CREATE_USER")) {
            throw new Exception("No permission to create users");
        }

        if (users.containsKey(username)) {
            throw new Exception("User already exists");
        }

        String hash = EncryptionUtil.hashPassword(password);
        User user = new User(username, hash, role);
        users.put(username, user);
        saveUsers();
        
        auditLogger.log("USER_CREATED", currentUser.username, "Created user: " + username);
    }

    public void changePassword(String username, String newPassword) throws Exception {
        if (!currentUser.username.equals(username) && !hasPermission("ADMIN")) {
            throw new Exception("No permission to change this password");
        }

        User user = users.get(username);
        if (user == null) {
            throw new Exception("User not found");
        }

        user.passwordHash = EncryptionUtil.hashPassword(newPassword);
        saveUsers();
        
        auditLogger.log("PASSWORD_CHANGED", currentUser.username, "Changed password for: " + username);
    }

    public void deleteUser(String username) throws Exception {
        if (!hasPermission("DELETE_USER")) {
            throw new Exception("No permission to delete users");
        }

        if ("admin".equals(username)) {
            throw new Exception("Cannot delete admin user");
        }

        users.remove(username);
        saveUsers();
        
        auditLogger.log("USER_DELETED", currentUser.username, "Deleted user: " + username);
    }

    private void saveUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(USERS_FILE))) {
            // Serialize users map
            Map<String, Object> userMap = new HashMap<>();
            for (User user : users.values()) {
                userMap.put(user.username, new Object[]{
                    user.passwordHash,
                    user.role,
                    user.createdAt,
                    user.isActive
                });
            }
            oos.writeObject(userMap);
            System.out.println("Users saved securely");
        } catch (IOException e) {
            System.err.println("Error saving users: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void loadUsers() {
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(USERS_FILE))) {
            Map<String, Object[]> userMap = (Map<String, Object[]>) ois.readObject();
            
            for (Map.Entry<String, Object[]> entry : userMap.entrySet()) {
                Object[] data = entry.getValue();
                User user = new User(entry.getKey(), (String) data[0], (String) data[1]);
                user.createdAt = (long) data[2];
                user.isActive = (boolean) data[3];
                users.put(entry.getKey(), user);
            }
            System.out.println("Users loaded: " + users.size());
        } catch (Exception e) {
            System.err.println("Error loading users: " + e.getMessage());
        }
    }

    public List<String> listUsers() {
        if (!hasPermission("LIST_USERS")) {
            return Collections.emptyList();
        }
        return new ArrayList<>(users.keySet());
    }
}
