package com.library.controller;

import com.library.dao.DatabaseHelper;
import com.library.model.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class UserController {

    @FXML
    private TextField nameField;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField contactField;
    @FXML
    private TextField roleField;

    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, Integer> colId;
    @FXML
    private TableColumn<User, String> colName;
    @FXML
    private TableColumn<User, String> colUsername;
    @FXML
    private TableColumn<User, String> colRole;
    @FXML
    private TableColumn<User, String> colContact;

    private ObservableList<User> userList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colContact.setCellValueFactory(new PropertyValueFactory<>("contact"));

        loadUsers();

        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                nameField.setText(newSelection.getName());
                usernameField.setText(newSelection.getUsername());
                passwordField.setText(newSelection.getPassword());
                contactField.setText(newSelection.getContact());
                roleField.setText(newSelection.getRole());
            }
        });
    }

    private void loadUsers() {
        userList.clear();
        String query = "SELECT * FROM users";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                userList.add(new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getString("role"),
                        rs.getString("contact")
                ));
            }
            userTable.setItems(userList);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load users: " + e.getMessage());
        }
    }

    @FXML
    private void addUser(ActionEvent event) {
        String name = nameField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();
        String contact = contactField.getText();
        String role = roleField.getText();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty() || role.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill required fields (Name, Username, Password, Role).");
            return;
        }

        String query = "INSERT INTO users (name, username, password, role, contact) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, name);
            pstmt.setString(2, username);
            pstmt.setString(3, password);
            pstmt.setString(4, role);
            pstmt.setString(5, contact);
            pstmt.executeUpdate();

            loadUsers();
            clearFields();
            showAlert(Alert.AlertType.INFORMATION, "Success", "User added successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to add user: " + e.getMessage());
        }
    }

    @FXML
    private void updateUser(ActionEvent event) {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a user to update.");
            return;
        }

        String name = nameField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();
        String contact = contactField.getText();
        String role = roleField.getText();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty() || role.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill required fields.");
            return;
        }

        String query = "UPDATE users SET name = ?, username = ?, password = ?, role = ?, contact = ? WHERE id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, name);
            pstmt.setString(2, username);
            pstmt.setString(3, password);
            pstmt.setString(4, role);
            pstmt.setString(5, contact);
            pstmt.setInt(6, selected.getId());
            pstmt.executeUpdate();

            loadUsers();
            clearFields();
            showAlert(Alert.AlertType.INFORMATION, "Success", "User updated successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to update user: " + e.getMessage());
        }
    }

    @FXML
    private void deleteUser(ActionEvent event) {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a user to delete.");
            return;
        }

        String query = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, selected.getId());
            pstmt.executeUpdate();

            loadUsers();
            clearFields();
            showAlert(Alert.AlertType.INFORMATION, "Success", "User deleted successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to delete user: " + e.getMessage());
        }
    }

    @FXML
    private void clearFields() {
        nameField.clear();
        usernameField.clear();
        passwordField.clear();
        contactField.clear();
        roleField.clear();
        userTable.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
