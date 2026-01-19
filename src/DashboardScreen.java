import javafx.scene.control.ToggleButton;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonBar;
import javafx.scene.layout.GridPane;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

public class DashboardScreen {

    private Scene scene;
    private int userId;
    private String masterPassword;
    private ListView<String> passwordList;
    private PasswordManagerApp app;

    public DashboardScreen(PasswordManagerApp app, int userId, String masterPassword) {
        this.app = app;
        this.userId = userId;
        this.masterPassword = masterPassword;

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        Label title = new Label("Password Dashboard");
        title.setStyle("-fx-font-size: 24px;");
        root.setTop(title);

        passwordList = new ListView<>();
        root.setCenter(passwordList);

        VBox buttonBox = new VBox(10);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        Button addPasswordButton = new Button("Add Password");
        Button viewPasswordButton = new Button("View Password");
        Button editPasswordButton = new Button("Edit Password");
        Button deletePasswordButton = new Button("Delete Password");
        Button changeMasterPasswordButton = new Button("Change Master Password");
        Button purgeAccountButton = new Button("Purge Account");
        Button logoutButton = new Button("Logout");

        addPasswordButton.setOnAction(e -> showAddPasswordDialog());
        viewPasswordButton.setOnAction(e -> viewSelectedPassword());
        editPasswordButton.setOnAction(e -> showEditPasswordDialog());
        deletePasswordButton.setOnAction(e -> deleteSelectedPassword());
        changeMasterPasswordButton.setOnAction(e -> showChangeMasterPasswordDialog());
        purgeAccountButton.setOnAction(e -> showPurgeAccountDialog());
        logoutButton.setOnAction(e -> logout());

        buttonBox.getChildren().addAll(addPasswordButton, viewPasswordButton, editPasswordButton, deletePasswordButton, changeMasterPasswordButton, purgeAccountButton, logoutButton);
        root.setRight(buttonBox);

        scene = new Scene(root, 800, 600);
        loadPasswords();
    }

    public Scene getScene() {
        return scene;
    }

    private void loadPasswords() {
        List<String[]> passwords = PasswordManager.getPasswords(userId);
        List<String> displayPasswords = FXCollections.observableArrayList();
        for (String[] password : passwords) {
            displayPasswords.add("Website: " + password[1] + ", Username: " + password[2]);
        }
        passwordList.setItems(FXCollections.observableArrayList(displayPasswords));
    }

    private int getSelectedPasswordId() {
        String selectedPassword = passwordList.getSelectionModel().getSelectedItem();
        if (selectedPassword != null) {
            List<String[]> passwords = PasswordManager.getPasswords(userId);
            for (String[] password : passwords) {
                if (("Website: " + password[1] + ", Username: " + password[2]).equals(selectedPassword)) {
                    return Integer.parseInt(password[0]);
                }
            }
        }
        return -1;
    }

    private void viewSelectedPassword() {
        int passwordId = getSelectedPasswordId();
        if (passwordId != -1) {
            List<String[]> passwords = PasswordManager.getPasswords(userId);
            for (String[] password : passwords) {
                if (Integer.parseInt(password[0]) == passwordId) {
                    String decryptedPassword = Crypto.decrypt(password[3], masterPassword);
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Password Details");
                    alert.setHeaderText("Website: " + password[1] + ", Username: " + password[2]);
                    alert.setContentText("Password: " + decryptedPassword);
                    alert.showAndWait();
                    return;
                }
            }
        }
    }

    private void showEditPasswordDialog() {
        int passwordId = getSelectedPasswordId();
        if (passwordId != -1) {
            List<String[]> passwords = PasswordManager.getPasswords(userId);
            for (String[] passwordData : passwords) {
                if (Integer.parseInt(passwordData[0]) == passwordId) {
                    Dialog<ButtonType> dialog = new Dialog<>();
                    dialog.setTitle("Edit Password");
                    dialog.setHeaderText("Enter the new details for the password:");

                    ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
                    dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

                    GridPane grid = new GridPane();
                    grid.setHgap(10);
                    grid.setVgap(10);
                    grid.setPadding(new Insets(20, 150, 10, 10));

                    TextField websiteField = new TextField(passwordData[1]);
                    TextField usernameField = new TextField(passwordData[2]);
                    
                    PasswordField passwordField = new PasswordField();
                    passwordField.setText(Crypto.decrypt(passwordData[3], masterPassword));
                    
                    TextField visiblePasswordField = new TextField();
                    visiblePasswordField.setText(Crypto.decrypt(passwordData[3], masterPassword));
                    visiblePasswordField.setVisible(false);
                    
                    passwordField.textProperty().bindBidirectional(visiblePasswordField.textProperty());
                    
                    Label passwordStrengthLabel = new Label();
                    grid.add(passwordStrengthLabel, 1, 3);

                    passwordField.textProperty().addListener((observable, oldValue, newValue) -> {
                        checkPasswordStrength(newValue, passwordStrengthLabel);
                    });

                    ToggleButton showPasswordButton = new ToggleButton("Show");
                    showPasswordButton.setOnAction(e -> {
                        if (showPasswordButton.isSelected()) {
                            visiblePasswordField.setVisible(true);
                            passwordField.setVisible(false);
                            grid.getChildren().remove(passwordField);
                            grid.add(visiblePasswordField, 1, 2);
                        } else {
                            visiblePasswordField.setVisible(false);
                            passwordField.setVisible(true);
                            grid.getChildren().remove(visiblePasswordField);
                            grid.add(passwordField, 1, 2);
                        }
                    });

                    grid.add(new Label("Website:"), 0, 0);
                    grid.add(websiteField, 1, 0);
                    grid.add(new Label("Username:"), 0, 1);
                    grid.add(usernameField, 1, 1);
                    grid.add(new Label("Password:"), 0, 2);
                    grid.add(passwordField, 1, 2);
                    grid.add(showPasswordButton, 3, 2);

                    dialog.getDialogPane().setContent(grid);

                    Optional<ButtonType> result = dialog.showAndWait();
                    if (result.isPresent() && result.get() == saveButtonType) {
                        String encryptedPassword = Crypto.encrypt(passwordField.getText(), masterPassword);
                        PasswordManager.updatePassword(passwordId, websiteField.getText(), usernameField.getText(), encryptedPassword);
                        loadPasswords();

                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.setTitle("Success");
                        alert.setHeaderText(null);
                        alert.setContentText("Password updated successfully!");
                        alert.showAndWait();
                    }
                    return;
                }
            }
        }
    }

    private void deleteSelectedPassword() {
        int passwordId = getSelectedPasswordId();
        if (passwordId != -1) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Delete Password");
            alert.setHeaderText("Are you sure you want to delete this password?");
            alert.setContentText("This action cannot be undone.");

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                PasswordManager.deletePassword(passwordId);
                loadPasswords();
            }
        }
    }

    private void showAddPasswordDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add New Password");
        dialog.setHeaderText("Enter details for the new password:");

        ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField websiteField = new TextField();
        websiteField.setPromptText("Website");
        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        TextField visiblePasswordField = new TextField();
        visiblePasswordField.setPromptText("Password");
        visiblePasswordField.setVisible(false);
        
        Label passwordStrengthLabel = new Label();
        
        passwordField.textProperty().bindBidirectional(visiblePasswordField.textProperty());
        
        grid.add(passwordStrengthLabel, 1, 3);

        passwordField.textProperty().addListener((observable, oldValue, newValue) -> {
            checkPasswordStrength(newValue, passwordStrengthLabel);
        });

        Button generatePasswordButton = new Button("Generate Password");
        generatePasswordButton.setOnAction(e -> {
            String generatedPassword = Crypto.generateStrongPassword();
            passwordField.setText(generatedPassword);
        });
        
        ToggleButton showPasswordButton = new ToggleButton("Show");
        showPasswordButton.setOnAction(e -> {
            if (showPasswordButton.isSelected()) {
                visiblePasswordField.setVisible(true);
                passwordField.setVisible(false);
                grid.getChildren().remove(passwordField);
                grid.add(visiblePasswordField, 1, 2);
            } else {
                visiblePasswordField.setVisible(false);
                passwordField.setVisible(true);
                grid.getChildren().remove(visiblePasswordField);
                grid.add(passwordField, 1, 2);
            }
        });

        grid.add(new Label("Website:"), 0, 0);
        grid.add(websiteField, 1, 0);
        grid.add(new Label("Username:"), 0, 1);
        grid.add(usernameField, 1, 1);
        grid.add(new Label("Password:"), 0, 2);
        grid.add(passwordField, 1, 2);
        grid.add(generatePasswordButton, 2, 2);
        grid.add(showPasswordButton, 3, 2);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == addButtonType) {
            String encryptedPassword = Crypto.encrypt(passwordField.getText(), masterPassword);
            PasswordManager.addPassword(userId, websiteField.getText(), usernameField.getText(), encryptedPassword);
            loadPasswords();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText(null);
            alert.setContentText("Password added successfully!");
            alert.showAndWait();
        }
    }
    
    private void showChangeMasterPasswordDialog() {
        TextInputDialog currentPasswordDialog = new TextInputDialog();
        currentPasswordDialog.setTitle("Change Master Password");
        currentPasswordDialog.setHeaderText("Enter your current master password:");
        currentPasswordDialog.setContentText("Current Master Password:");

        Optional<String> currentPasswordResult = currentPasswordDialog.showAndWait();
        if (currentPasswordResult.isEmpty() || !currentPasswordResult.get().equals(masterPassword)) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("Incorrect current master password!");
            alert.showAndWait();
            return;
        }

        TextInputDialog newPasswordDialog = new TextInputDialog();
        newPasswordDialog.setTitle("Change Master Password");
        newPasswordDialog.setHeaderText("Enter your new master password:");
        newPasswordDialog.setContentText("New Master Password:");

        Optional<String> newPasswordResult = newPasswordDialog.showAndWait();
        if (newPasswordResult.isEmpty()) {
            return;
        }
        String newMasterPassword = newPasswordResult.get();

        TextInputDialog confirmNewPasswordDialog = new TextInputDialog();
        confirmNewPasswordDialog.setTitle("Change Master Password");
        confirmNewPasswordDialog.setHeaderText("Confirm your new master password:");
        confirmNewPasswordDialog.setContentText("Confirm New Master Password:");

        Optional<String> confirmNewPasswordResult = confirmNewPasswordDialog.showAndWait();
        if (confirmNewPasswordResult.isEmpty() || !confirmNewPasswordResult.get().equals(newMasterPassword)) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("New passwords do not match!");
            alert.showAndWait();
            return;
        }
        
        List<String[]> passwords = PasswordManager.getPasswords(userId);
        for (String[] password : passwords) {
            String decryptedPassword = Crypto.decrypt(password[3], masterPassword);
            String encryptedPassword = Crypto.encrypt(decryptedPassword, newMasterPassword);
            PasswordManager.updatePassword(Integer.parseInt(password[0]), password[1], password[2], encryptedPassword);
        }

        String newHashedPassword = Crypto.hashPassword(newMasterPassword);
        PasswordManager.updateMasterPassword(userId, newHashedPassword);
        masterPassword = newMasterPassword;
        loadPasswords();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText("Master password changed successfully!");
        alert.showAndWait();
    }

    private void showPurgeAccountDialog() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Purge Account");
        dialog.setHeaderText("This action will permanently delete your account and all your data.");
        dialog.setContentText("To confirm, please type 'DELETE' in the box below:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && result.get().equals("DELETE")) {
            PasswordManager.deleteAllPasswords(userId);

            PasswordManager.deleteUser(userId);
            logout();
        } else {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("Confirmation text does not match. Account not deleted.");
            alert.showAndWait();
        }
    }

    private void logout() {
        app.showLoginScreen();
    }

    private void checkPasswordStrength(String password, Label strengthLabel) {
        String strongPasswordPattern = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$";
        String mediumPasswordPattern = "^(?=.*[0-9])(?=.*[a-zA-Z]).{8,}$";

        if (password.length() < 4) {
            strengthLabel.setText("Very Weak");
            strengthLabel.setStyle("-fx-text-fill: red;");
        } else if (password.length() < 8) {
            strengthLabel.setText("Weak");
            strengthLabel.setStyle("-fx-text-fill: orange;");
        } else if (password.matches(strongPasswordPattern)) {
            strengthLabel.setText("Strong");
            strengthLabel.setStyle("-fx-text-fill: green;");
        } else if (password.matches(mediumPasswordPattern)) {
            strengthLabel.setText("Moderate");
            strengthLabel.setStyle("-fx-text-fill: blue;");
        } else {
            strengthLabel.setText("Weak");
            strengthLabel.setStyle("-fx-text-fill: orange;");
        }
    }
}