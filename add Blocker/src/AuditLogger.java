import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Audit logging system for security tracking
 */
public class AuditLogger {
    private static final String AUDIT_LOG_FILE = "audit.log";
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private List<String> logs;
    private static final int MAX_LOG_SIZE = 10000;

    public AuditLogger() {
        this.logs = Collections.synchronizedList(new ArrayList<>());
        loadLogs();
    }

    public void log(String action, String username, String details) {
        String timestamp = LocalDateTime.now().format(formatter);
        String logEntry = String.format("[%s] ACTION: %s | USER: %s | DETAILS: %s", 
                                       timestamp, action, username, details);
        
        logs.add(logEntry);
        System.out.println("[AUDIT] " + logEntry);
        
        // Keep log manageable
        if (logs.size() > MAX_LOG_SIZE) {
            saveLogs();
            logs.clear();
            loadLogs();
        }
        
        // Write to file immediately for security
        appendToFile(logEntry);
    }

    private void appendToFile(String logEntry) {
        try (FileWriter fw = new FileWriter(AUDIT_LOG_FILE, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(logEntry);
            bw.newLine();
        } catch (IOException e) {
            System.err.println("Error writing audit log: " + e.getMessage());
        }
    }

    private void saveLogs() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(AUDIT_LOG_FILE, true))) {
            for (String log : logs) {
                writer.println(log);
            }
        } catch (IOException e) {
            System.err.println("Error saving audit logs: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void loadLogs() {
        File file = new File(AUDIT_LOG_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                logs.add(line);
            }
        } catch (IOException e) {
            System.err.println("Error loading audit logs: " + e.getMessage());
        }
    }

    public List<String> getRecentLogs(int count) {
        int start = Math.max(0, logs.size() - count);
        return new ArrayList<>(logs.subList(start, logs.size()));
    }

    public List<String> getLogsByUser(String username) {
        List<String> userLogs = new ArrayList<>();
        for (String log : logs) {
            if (log.contains("USER: " + username)) {
                userLogs.add(log);
            }
        }
        return userLogs;
    }

    public List<String> getLogsByAction(String action) {
        List<String> actionLogs = new ArrayList<>();
        for (String log : logs) {
            if (log.contains("ACTION: " + action)) {
                actionLogs.add(log);
            }
        }
        return actionLogs;
    }

    public int getTotalLogs() {
        return logs.size();
    }

    public void clearOldLogs(int daysOld) {
        // Keep only recent logs
        LocalDateTime cutoff = LocalDateTime.now().minusDays(daysOld);
        logs.removeIf(log -> {
            try {
                String dateStr = log.substring(1, 20); // Extract timestamp
                LocalDateTime logTime = LocalDateTime.parse(dateStr, formatter);
                return logTime.isBefore(cutoff);
            } catch (Exception e) {
                return false;
            }
        });
        saveLogs();
    }
}
