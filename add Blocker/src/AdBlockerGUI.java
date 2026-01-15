import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.effect.*;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.animation.*;
import javafx.util.Duration;
import java.net.InetAddress;

/**
 * GUI for the Ad Blocker application - Cyberpunk Dark Theme with Security
 */
public class AdBlockerGUI extends Application {
    private DNSServer dnsServer;
    private BlocklistManager blocklistManager;
    private Button startStopButton;
    private Label statusLabel;
    private Label statsLabel;
    private TextArea logArea;
    private TextField customDomainField;
    private int blockedCount = 0;
    private int allowedCount = 0;
    private Label blockedLabel;
    private Label allowedLabel;
    private double xOffset = 0;
    private double yOffset = 0;
    
    // Security components
    private static UserManager userManager;
    private static AuditLogger auditLogger;
    private static EncryptionUtil encryptionUtil;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.initStyle(StageStyle.UNDECORATED);
        primaryStage.setTitle("CYBER AD BLOCKER");

        // Show login first (on FX thread - safe!)
        if (userManager != null) {
            LoginWindow loginWindow = new LoginWindow(userManager, auditLogger);
            loginWindow.show();

            if (!loginWindow.isAuthenticated()) {
                System.out.println("[AUTH] ✗ Authentication failed or cancelled");
                auditLogger.log("LOGIN_CANCELLED", "unknown", "User cancelled authentication");
                Platform.exit();
                return;
            }

            System.out.println("[AUTH] ✓ User authenticated successfully");
            System.out.println();
        }

        // Initialize components
        blocklistManager = new BlocklistManager();
        dnsServer = new DNSServer(blocklistManager);
        dnsServer.setListener(new DNSServerListener());

        // Main layout with dark cyberpunk theme
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #0a0e27, #1a1a2e); " +
                     "-fx-background-radius: 15; -fx-border-color: #00ffff; " +
                     "-fx-border-width: 2; -fx-border-radius: 15;");
        
        // Custom title bar
        HBox titleBar = createTitleBar(primaryStage);
        root.setTop(titleBar);

        // Main content
        VBox mainContent = new VBox(20);
        mainContent.setPadding(new Insets(20));
        
        VBox topSection = createTopSection();
        VBox statsSection = createStatsSection();
        VBox controlSection = createControlSection();
        VBox logSection = createLogSection();
        
        mainContent.getChildren().addAll(topSection, statsSection, controlSection, logSection);
        root.setCenter(mainContent);

        Scene scene = new Scene(root, 850, 700);
        scene.setFill(Color.TRANSPARENT);
        primaryStage.setScene(scene);
        
        primaryStage.setOnCloseRequest(e -> {
            if (dnsServer.isRunning()) {
                dnsServer.stop();
            }
            Platform.exit();
        });
        
        primaryStage.show();
        
        // Add pulsing effect to title
        addPulseEffect();
    }

    private HBox createTitleBar(Stage stage) {
        HBox titleBar = new HBox();
        titleBar.setPadding(new Insets(10, 15, 10, 15));
        titleBar.setAlignment(Pos.CENTER_RIGHT);
        titleBar.setStyle("-fx-background-color: #0a0e27; -fx-background-radius: 15 15 0 0;");
        
        // Make draggable
        titleBar.setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });
        titleBar.setOnMouseDragged(event -> {
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        });
        
        Label title = new Label("⚡ CYBER AD BLOCKER");
        title.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        title.setTextFill(Color.web("#00ffff"));
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Button minimizeBtn = new Button("─");
        Button closeBtn = new Button("✕");
        
        String btnStyle = "-fx-background-color: transparent; -fx-text-fill: #00ffff; " +
                         "-fx-font-size: 16px; -fx-cursor: hand; -fx-padding: 0 10;";
        minimizeBtn.setStyle(btnStyle);
        closeBtn.setStyle(btnStyle);
        
        minimizeBtn.setOnAction(e -> stage.setIconified(true));
        closeBtn.setOnAction(e -> {
            if (dnsServer.isRunning()) {
                dnsServer.stop();
            }
            Platform.exit();
        });
        
        minimizeBtn.setOnMouseEntered(e -> minimizeBtn.setStyle(btnStyle + "-fx-text-fill: #ff00ff;"));
        minimizeBtn.setOnMouseExited(e -> minimizeBtn.setStyle(btnStyle));
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle(btnStyle + "-fx-text-fill: #ff0080;"));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle(btnStyle));
        
        titleBar.getChildren().addAll(title, spacer, minimizeBtn, closeBtn);
        return titleBar;
    }

    private VBox createTopSection() {
        VBox topSection = new VBox(15);
        topSection.setAlignment(Pos.CENTER);
        topSection.setPadding(new Insets(10, 0, 0, 0));

        Label titleLabel = new Label("◢ NETWORK SHIELD ◣");
        titleLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 32));
        titleLabel.setTextFill(Color.web("#00ffff"));
        titleLabel.setEffect(createNeonGlow(Color.web("#00ffff")));
        titleLabel.setId("mainTitle");

        statusLabel = new Label("● OFFLINE");
        statusLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        statusLabel.setTextFill(Color.web("#ff0080"));
        statusLabel.setEffect(createNeonGlow(Color.web("#ff0080")));

        topSection.getChildren().addAll(titleLabel, statusLabel);
        return topSection;
    }

    private VBox createStatsSection() {
        VBox statsSection = new VBox(15);
        statsSection.setAlignment(Pos.CENTER);
        statsSection.setPadding(new Insets(10));
        statsSection.setStyle("-fx-background-color: rgba(26, 26, 46, 0.6); " +
                             "-fx-background-radius: 10; -fx-border-color: #00ffff; " +
                             "-fx-border-width: 1; -fx-border-radius: 10;");

        HBox statsBox = new HBox(40);
        statsBox.setAlignment(Pos.CENTER);

        // Blocked counter
        VBox blockedBox = new VBox(5);
        blockedBox.setAlignment(Pos.CENTER);
        blockedLabel = new Label("0");
        blockedLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 48));
        blockedLabel.setTextFill(Color.web("#ff0080"));
        blockedLabel.setEffect(createNeonGlow(Color.web("#ff0080")));
        Label blockedText = new Label("BLOCKED");
        blockedText.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        blockedText.setTextFill(Color.web("#00ffff"));
        blockedBox.getChildren().addAll(blockedLabel, blockedText);

        // Separator
        Region separator = new Region();
        separator.setStyle("-fx-background-color: #00ffff; -fx-pref-width: 2; -fx-pref-height: 60;");

        // Allowed counter
        VBox allowedBox = new VBox(5);
        allowedBox.setAlignment(Pos.CENTER);
        allowedLabel = new Label("0");
        allowedLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 48));
        allowedLabel.setTextFill(Color.web("#00ff00"));
        allowedLabel.setEffect(createNeonGlow(Color.web("#00ff00")));
        Label allowedText = new Label("ALLOWED");
        allowedText.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        allowedText.setTextFill(Color.web("#00ffff"));
        allowedBox.getChildren().addAll(allowedLabel, allowedText);

        statsBox.getChildren().addAll(blockedBox, separator, allowedBox);

        statsLabel = new Label("BLOCKLIST: " + blocklistManager.getBlockedDomainCount() + " DOMAINS");
        statsLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        statsLabel.setTextFill(Color.web("#00ffff"));

        statsSection.getChildren().addAll(statsBox, statsLabel);
        return statsSection;
    }

    private VBox createControlSection() {
        VBox controlSection = new VBox(15);
        controlSection.setPadding(new Insets(10));
        controlSection.setStyle("-fx-background-color: rgba(26, 26, 46, 0.6); " +
                               "-fx-background-radius: 10; -fx-border-color: #ff00ff; " +
                               "-fx-border-width: 1; -fx-border-radius: 10;");

        // Control buttons
        HBox controlBox = new HBox(15);
        controlBox.setAlignment(Pos.CENTER);

        startStopButton = new Button("▶ ACTIVATE SHIELD");
        startStopButton.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        startStopButton.setStyle("-fx-background-color: linear-gradient(to right, #ff0080, #ff00ff); " +
                                "-fx-text-fill: white; -fx-padding: 15 30; " +
                                "-fx-background-radius: 5; -fx-cursor: hand;");
        startStopButton.setEffect(createNeonGlow(Color.web("#ff00ff")));
        startStopButton.setOnAction(e -> toggleServer());
        startStopButton.setOnMouseEntered(e -> startStopButton.setStyle(
            "-fx-background-color: linear-gradient(to right, #ff00ff, #ff0080); " +
            "-fx-text-fill: white; -fx-padding: 15 30; " +
            "-fx-background-radius: 5; -fx-cursor: hand; -fx-scale-x: 1.05; -fx-scale-y: 1.05;"));
        startStopButton.setOnMouseExited(e -> startStopButton.setStyle(
            "-fx-background-color: linear-gradient(to right, #ff0080, #ff00ff); " +
            "-fx-text-fill: white; -fx-padding: 15 30; " +
            "-fx-background-radius: 5; -fx-cursor: hand;"));

        Button updateButton = new Button("⟳ UPDATE DATABASE");
        updateButton.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        updateButton.setStyle("-fx-background-color: linear-gradient(to right, #00ffff, #00ff00); " +
                             "-fx-text-fill: #0a0e27; -fx-padding: 15 30; " +
                             "-fx-background-radius: 5; -fx-cursor: hand;");
        updateButton.setEffect(createNeonGlow(Color.web("#00ffff")));
        updateButton.setOnAction(e -> updateBlocklist());
        updateButton.setOnMouseEntered(e -> updateButton.setStyle(
            "-fx-background-color: linear-gradient(to right, #00ff00, #00ffff); " +
            "-fx-text-fill: #0a0e27; -fx-padding: 15 30; " +
            "-fx-background-radius: 5; -fx-cursor: hand; -fx-scale-x: 1.05; -fx-scale-y: 1.05;"));
        updateButton.setOnMouseExited(e -> updateButton.setStyle(
            "-fx-background-color: linear-gradient(to right, #00ffff, #00ff00); " +
            "-fx-text-fill: #0a0e27; -fx-padding: 15 30; " +
            "-fx-background-radius: 5; -fx-cursor: hand;"));

        controlBox.getChildren().addAll(startStopButton, updateButton);

        // Custom domain management
        VBox domainBox = new VBox(10);
        domainBox.setPadding(new Insets(10));
        domainBox.setStyle("-fx-background-color: rgba(26, 26, 46, 0.4); " +
                          "-fx-border-color: #ff00ff; -fx-border-width: 1; " +
                          "-fx-border-radius: 5; -fx-background-radius: 5;");

        Label domainLabel = new Label("▸ CUSTOM DOMAIN CONTROL");
        domainLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        domainLabel.setTextFill(Color.web("#ff00ff"));

        HBox domainInputBox = new HBox(10);
        domainInputBox.setAlignment(Pos.CENTER);

        customDomainField = new TextField();
        customDomainField.setPromptText("domain.example.com");
        customDomainField.setPrefWidth(250);
        customDomainField.setStyle("-fx-background-color: rgba(10, 14, 39, 0.8); " +
                                  "-fx-text-fill: #00ffff; -fx-prompt-text-fill: #666; " +
                                  "-fx-border-color: #00ffff; -fx-border-width: 1; " +
                                  "-fx-border-radius: 3; -fx-background-radius: 3; " +
                                  "-fx-font-family: 'Consolas'; -fx-font-size: 12px;");

        Button addButton = new Button("+ ADD");
        addButton.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        addButton.setStyle("-fx-background-color: #ff00ff; -fx-text-fill: white; " +
                          "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
                          "-fx-cursor: hand;");
        addButton.setOnAction(e -> addCustomDomain());
        addButton.setOnMouseEntered(e -> addButton.setStyle(
            "-fx-background-color: #ff00ff; -fx-text-fill: white; " +
            "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
            "-fx-cursor: hand; -fx-scale-x: 1.1; -fx-scale-y: 1.1;"));
        addButton.setOnMouseExited(e -> addButton.setStyle(
            "-fx-background-color: #ff00ff; -fx-text-fill: white; " +
            "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
            "-fx-cursor: hand;"));

        Button removeButton = new Button("− REMOVE");
        removeButton.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        removeButton.setStyle("-fx-background-color: #ff0080; -fx-text-fill: white; " +
                             "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
                             "-fx-cursor: hand;");
        removeButton.setOnAction(e -> removeCustomDomain());
        removeButton.setOnMouseEntered(e -> removeButton.setStyle(
            "-fx-background-color: #ff0080; -fx-text-fill: white; " +
            "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
            "-fx-cursor: hand; -fx-scale-x: 1.1; -fx-scale-y: 1.1;"));
        removeButton.setOnMouseExited(e -> removeButton.setStyle(
            "-fx-background-color: #ff0080; -fx-text-fill: white; " +
            "-fx-padding: 8 20; -fx-border-radius: 3; -fx-background-radius: 3; " +
            "-fx-cursor: hand;"));

        domainInputBox.getChildren().addAll(customDomainField, addButton, removeButton);
        domainBox.getChildren().addAll(domainLabel, domainInputBox);

        controlSection.getChildren().addAll(controlBox, domainBox);
        return controlSection;
    }

    private VBox createLogSection() {
        VBox logSection = new VBox(8);
        logSection.setPadding(new Insets(0));

        Label logLabel = new Label("◥ SYSTEM ACTIVITY LOG ◤");
        logLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        logLabel.setTextFill(Color.web("#00ffff"));

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(120);
        logArea.setStyle("-fx-control-inner-background: rgba(10, 14, 39, 0.9); " +
                        "-fx-text-fill: #00ff00; -fx-font-family: 'Consolas'; " +
                        "-fx-font-size: 10px; -fx-border-color: #00ffff; " +
                        "-fx-border-width: 1; -fx-border-radius: 5; -fx-background-radius: 5;");
        logArea.setText("[SYSTEM] Awaiting activation...\n");

        logSection.getChildren().addAll(logLabel, logArea);
        return logSection;
    }

    private DropShadow createNeonGlow(Color color) {
        DropShadow glow = new DropShadow();
        glow.setColor(color);
        glow.setRadius(15);
        glow.setSpread(0.6);
        return glow;
    }

    private void addPulseEffect() {
        // Pulse animation for main title
        Timeline pulse = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(statusLabel.scaleXProperty(), 1.0),
                                       new KeyValue(statusLabel.scaleYProperty(), 1.0)),
            new KeyFrame(Duration.seconds(1), new KeyValue(statusLabel.scaleXProperty(), 1.1),
                                             new KeyValue(statusLabel.scaleYProperty(), 1.1)),
            new KeyFrame(Duration.seconds(2), new KeyValue(statusLabel.scaleXProperty(), 1.0),
                                             new KeyValue(statusLabel.scaleYProperty(), 1.0))
        );
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.play();
    }

    private void toggleServer() {
        if (dnsServer.isRunning()) {
            dnsServer.stop();
            startStopButton.setText("▶ ACTIVATE SHIELD");
            startStopButton.setStyle("-fx-background-color: linear-gradient(to right, #ff0080, #ff00ff); " +
                                    "-fx-text-fill: white; -fx-padding: 15 30; " +
                                    "-fx-background-radius: 5; -fx-cursor: hand;");
            statusLabel.setText("● OFFLINE");
            statusLabel.setTextFill(Color.web("#ff0080"));
            statusLabel.setEffect(createNeonGlow(Color.web("#ff0080")));
        } else {
            Thread serverThread = new Thread(() -> {
                try {
                    dnsServer.start();
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        showError("SYSTEM ERROR: " + e.getMessage());
                        startStopButton.setText("▶ ACTIVATE SHIELD");
                        startStopButton.setStyle("-fx-background-color: linear-gradient(to right, #ff0080, #ff00ff); " +
                                                "-fx-text-fill: white; -fx-padding: 15 30; " +
                                                "-fx-background-radius: 5; -fx-cursor: hand;");
                        statusLabel.setText("● ERROR");
                        statusLabel.setTextFill(Color.web("#ff0000"));
                        statusLabel.setEffect(createNeonGlow(Color.web("#ff0000")));
                    });
                }
            });
            serverThread.setDaemon(true);
            serverThread.start();
        }
    }

    private void updateBlocklist() {
        logArea.appendText("[SYSTEM] Updating threat database...\n");
        Thread updateThread = new Thread(() -> {
            blocklistManager.downloadAndUpdateBlocklist();
            Platform.runLater(() -> {
                statsLabel.setText("BLOCKLIST: " + blocklistManager.getBlockedDomainCount() + " DOMAINS");
                logArea.appendText("[SUCCESS] Database updated!\n");
            });
        });
        updateThread.setDaemon(true);
        updateThread.start();
    }

    private void addCustomDomain() {
        String domain = customDomainField.getText().trim();
        if (!domain.isEmpty()) {
            blocklistManager.addDomain(domain);
            blocklistManager.saveBlocklist();
            customDomainField.clear();
            statsLabel.setText("BLOCKLIST: " + blocklistManager.getBlockedDomainCount() + " DOMAINS");
            logArea.appendText("[ADDED] " + domain + "\n");
            auditLogger.log("DOMAIN_ADDED", userManager.getCurrentUser().username, "Added domain: " + domain);
        }
    }

    private void removeCustomDomain() {
        String domain = customDomainField.getText().trim();
        if (!domain.isEmpty()) {
            blocklistManager.removeDomain(domain);
            blocklistManager.saveBlocklist();
            customDomainField.clear();
            statsLabel.setText("BLOCKLIST: " + blocklistManager.getBlockedDomainCount() + " DOMAINS");
            logArea.appendText("[REMOVED] " + domain + "\n");
            auditLogger.log("DOMAIN_REMOVED", userManager.getCurrentUser().username, "Removed domain: " + domain);
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("SYSTEM ERROR");
        alert.setHeaderText(null);
        alert.setContentText(message);
        
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #ff0080; " +
                           "-fx-border-width: 2;");
        dialogPane.lookup(".content.label").setStyle("-fx-text-fill: #00ffff; " +
                                                     "-fx-font-family: 'Consolas';");
        alert.showAndWait();
    }

    private class DNSServerListener implements DNSServer.DNSServerListener {
        @Override
        public void onRequestBlocked(String domain) {
            blockedCount++;
            Platform.runLater(() -> {
                blockedLabel.setText(String.valueOf(blockedCount));
                // Animate the blocked counter
                ScaleTransition st = new ScaleTransition(Duration.millis(200), blockedLabel);
                st.setFromX(1.0); st.setFromY(1.0);
                st.setToX(1.3); st.setToY(1.3);
                st.setAutoReverse(true);
                st.setCycleCount(2);
                st.play();
                
                logArea.appendText("[BLOCKED] " + domain + "\n");
            });
        }

        @Override
        public void onRequestAllowed(String domain) {
            allowedCount++;
            Platform.runLater(() -> {
                allowedLabel.setText(String.valueOf(allowedCount));
                if (allowedCount % 5 == 0) { // Log every 5th allowed request
                    logArea.appendText("[ALLOWED] " + domain + "\n");
                }
            });
        }

        @Override
        public void onServerStarted(String address, int port) {
            Platform.runLater(() -> {
                startStopButton.setText("■ DEACTIVATE SHIELD");
                startStopButton.setStyle("-fx-background-color: linear-gradient(to right, #ff0000, #ff0080); " +
                                        "-fx-text-fill: white; -fx-padding: 15 30; " +
                                        "-fx-background-radius: 5; -fx-cursor: hand;");
                statusLabel.setText("● ONLINE @ " + address + ":" + port);
                statusLabel.setTextFill(Color.web("#00ff00"));
                statusLabel.setEffect(createNeonGlow(Color.web("#00ff00")));
                logArea.appendText("[SUCCESS] DNS Shield activated on " + address + ":" + port + "\n");
                logArea.appendText("[INFO] Configure device DNS → " + address + "\n");
            });
        }

        @Override
        public void onServerStopped() {
            Platform.runLater(() -> {
                logArea.appendText("[SYSTEM] DNS Shield deactivated\n");
            });
        }

        @Override
        public void onError(String error) {
            Platform.runLater(() -> {
                logArea.appendText("[ERROR] " + error + "\n");
                showError(error);
            });
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    public static void launchWithSecurity(UserManager um, AuditLogger al, EncryptionUtil eu) {
        userManager = um;
        auditLogger = al;
        encryptionUtil = eu;
        launch();
    }

    public static void launchAuthenticationAndApp(UserManager um, AuditLogger al, EncryptionUtil eu) {
        userManager = um;
        auditLogger = al;
        encryptionUtil = eu;
        launch();
    }
}
