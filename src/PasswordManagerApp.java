
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class PasswordManagerApp extends Application {

    private Stage primaryStage;
    private LoginScreen loginScreen;
    private SignUpScreen signUpScreen;
    private DashboardScreen dashboardScreen;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Password Manager");

        loginScreen = new LoginScreen();
        signUpScreen = new SignUpScreen();

        Database.createTables();

        loginScreen.getSignUpButton().setOnAction(e -> primaryStage.setScene(signUpScreen.getScene()));
        signUpScreen.getBackButton().setOnAction(e -> primaryStage.setScene(loginScreen.getScene()));

        loginScreen.getLoginButton().setOnAction(e -> {
            String username = loginScreen.getUsername();
            String password = loginScreen.getPassword();

            String[] userData = Database.getUser(username);

            if (userData != null) {
                String storedHashedPassword = userData[1];
                String enteredHashedPassword = Crypto.hashPassword(password);

                if (storedHashedPassword.equals(enteredHashedPassword)) {
                    int userId = Integer.parseInt(userData[0]);
                    dashboardScreen = new DashboardScreen(this, userId, password);
                    primaryStage.setScene(dashboardScreen.getScene());
                } else {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setHeaderText(null);
                    alert.setContentText("Incorrect password!");
                    alert.showAndWait();
                }
            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText(null);
                alert.setContentText("User not found!");
                alert.showAndWait();
            }
        });

        signUpScreen.getSignUpButton().setOnAction(e -> {
            String username = signUpScreen.getUsername();
            String password = signUpScreen.getPassword();
            String confirmPassword = signUpScreen.getConfirmPassword();

            if (password.equals(confirmPassword)) {
                String hashedPassword = Crypto.hashPassword(password);
                Database.insertUser(username, hashedPassword);

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Success");
                alert.setHeaderText(null);
                alert.setContentText("User created successfully!");
                alert.showAndWait();

                primaryStage.setScene(loginScreen.getScene());
            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText(null);
                alert.setContentText("Passwords do not match!");
                alert.showAndWait();
            }
        });

        primaryStage.setScene(loginScreen.getScene());
        primaryStage.show();
    }

    public void showLoginScreen() {
        primaryStage.setScene(loginScreen.getScene());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
