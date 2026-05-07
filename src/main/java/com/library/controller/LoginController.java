package com.library.controller;

import com.library.dao.DatabaseHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.fxml.FXMLLoader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label errorLabel;

    @FXML
    public void login(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter username and password.");
            return;
        }

        try (Connection conn = DatabaseHelper.getConnection()) {
            String query = "SELECT * FROM users WHERE username = ? AND password = ?";
            PreparedStatement pstmt = conn.prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, password);

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                errorLabel.setStyle("-fx-text-fill: #00b894;");
                errorLabel.setText("Login Successful! Welcome " + rs.getString("name"));
                
                // Load Dashboard
                FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
                javafx.scene.Parent root = fxmlLoader.load();
                
                DashboardController dashboardController = fxmlLoader.getController();
                dashboardController.setLoggedInUser(username, rs.getString("name"));
                
                javafx.scene.Scene scene = new javafx.scene.Scene(root, 1000, 700);
                javafx.stage.Stage stage = (javafx.stage.Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
                stage.setScene(scene);
            } else {
                errorLabel.setStyle("-fx-text-fill: #e74c3c;");
                errorLabel.setText("Invalid username or password.");
            }
        } catch (Exception e) {
            errorLabel.setStyle("-fx-text-fill: #e74c3c;");
            errorLabel.setText("Database connection error!");
            e.printStackTrace();
        }
    }
}
