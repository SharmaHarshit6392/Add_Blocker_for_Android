import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Login screen for authentication
 */
public class LoginWindow {
    private Stage stage;
    private boolean authenticated = false;
    private UserManager userManager;
    private AuditLogger auditLogger;

    public LoginWindow(UserManager userManager, AuditLogger auditLogger) {
        this.userManager = userManager;
        this.auditLogger = auditLogger;
        this.stage = new Stage();
        initializeUI();
    }

    private void initializeUI() {
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setTitle("CYBER AD BLOCKER - AUTHENTICATION");
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> {
            authenticated = false;
            stage.close();
        });

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #0a0e27, #1a1a2e); " +
                     "-fx-border-color: #ff00ff; -fx-border-width: 2; -fx-border-radius: 15;");

        // Title bar
        HBox titleBar = createTitleBar();
        root.setTop(titleBar);

        // Login form
        VBox loginForm = createLoginForm();
        root.setCenter(loginForm);

        Scene scene = new Scene(root, 500, 400);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);
    }

    private HBox createTitleBar() {
        HBox titleBar = new HBox();
        titleBar.setPadding(new Insets(10, 15, 10, 15));
        titleBar.setAlignment(Pos.CENTER);
        titleBar.setStyle("-fx-background-color: #0a0e27;");

        Label title = new Label("🔐 AUTHENTICATION REQUIRED");
        title.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        title.setTextFill(Color.web("#00ffff"));

        titleBar.getChildren().add(title);
        return titleBar;
    }

    private VBox createLoginForm() {
        VBox form = new VBox(20);
        form.setPadding(new Insets(40));
        form.setAlignment(Pos.CENTER);

        Label welcome = new Label("SECURE ACCESS PORTAL");
        welcome.setFont(Font.font("Consolas", FontWeight.BOLD, 20));
        welcome.setTextFill(Color.web("#ff00ff"));

        Label subtitle = new Label("Enter your credentials to proceed");
        subtitle.setFont(Font.font("Consolas", FontWeight.NORMAL, 12));
        subtitle.setTextFill(Color.web("#00ffff"));

        // Username field
        VBox usernameBox = new VBox(5);
        Label userLabel = new Label("USERNAME:");
        userLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        userLabel.setTextFill(Color.web("#00ffff"));
        
        TextField usernameField = new TextField();
        usernameField.setPromptText("Enter username");
        usernameField.setStyle("-fx-background-color: rgba(10, 14, 39, 0.8); " +
                               "-fx-text-fill: #00ffff; -fx-prompt-text-fill: #666; " +
                               "-fx-border-color: #00ffff; -fx-border-width: 1; " +
                               "-fx-border-radius: 5; -fx-background-radius: 5; " +
                               "-fx-font-family: 'Consolas'; -fx-padding: 10;");
        usernameBox.getChildren().addAll(userLabel, usernameField);

        // Password field
        VBox passwordBox = new VBox(5);
        Label passLabel = new Label("PASSWORD:");
        passLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        passLabel.setTextFill(Color.web("#00ffff"));
        
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setStyle("-fx-background-color: rgba(10, 14, 39, 0.8); " +
                               "-fx-text-fill: #00ffff; -fx-prompt-text-fill: #666; " +
                               "-fx-border-color: #00ffff; -fx-border-width: 1; " +
                               "-fx-border-radius: 5; -fx-background-radius: 5; " +
                               "-fx-font-family: 'Consolas'; -fx-padding: 10;");
        passwordBox.getChildren().addAll(passLabel, passwordField);

        // Status label
        Label statusLabel = new Label("");
        statusLabel.setFont(Font.font("Consolas", FontWeight.NORMAL, 11));
        statusLabel.setTextFill(Color.web("#ff0080"));

        // Login button
        Button loginBtn = new Button("► LOGIN");
        loginBtn.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        loginBtn.setStyle("-fx-background-color: linear-gradient(to right, #ff0080, #ff00ff); " +
                         "-fx-text-fill: white; -fx-padding: 12 40; -fx-background-radius: 5; " +
                         "-fx-cursor: hand;");
        loginBtn.setPrefWidth(200);

        loginBtn.setOnAction(e -> {
            String username = usernameField.getText();
            String password = passwordField.getText();

            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("❌ Username and password required");
                return;
            }

            if (userManager.authenticate(username, password)) {
                statusLabel.setText("✓ Authentication successful!");
                statusLabel.setTextFill(Color.web("#00ff00"));
                authenticated = true;
                
                // Close immediately
                stage.close();
            } else {
                statusLabel.setText("❌ Invalid credentials");
                statusLabel.setTextFill(Color.web("#ff0000"));
                passwordField.clear();
            }
        });

        // Enter key to login
        passwordField.setOnAction(e -> loginBtn.fire());

        form.getChildren().addAll(welcome, subtitle, usernameBox, passwordBox, statusLabel, loginBtn);
        return form;
    }

    public void show() {
        stage.showAndWait();
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public Stage getStage() {
        return stage;
    }
}
