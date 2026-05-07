package com.library.controller;

import com.library.dao.DatabaseHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class DashboardController {

    @FXML
    private BorderPane mainBorderPane;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label totalBooksLabel;

    @FXML
    private Label availableBooksLabel;

    @FXML
    private Label issuedBooksLabel;

    private String loggedInUser;
    private Node initialCenter;

    @FXML
    public void initialize() {
        // Will store the initial center after it's injected
        javafx.application.Platform.runLater(() -> {
            initialCenter = mainBorderPane.getCenter();
        });
    }

    public void setLoggedInUser(String username, String name) {
        this.loggedInUser = username;
        welcomeLabel.setText("Welcome, " + name);
        loadStatistics();
    }

    private void loadStatistics() {
        try (Connection conn = DatabaseHelper.getConnection()) {
            PreparedStatement psTotal = conn.prepareStatement("SELECT SUM(quantity) as total FROM books");
            ResultSet rsTotal = psTotal.executeQuery();
            int total = 0;
            if (rsTotal.next() && rsTotal.getString("total") != null) {
                total = rsTotal.getInt("total");
                totalBooksLabel.setText(String.valueOf(total));
            } else {
                totalBooksLabel.setText("0");
            }

            PreparedStatement psAvailable = conn.prepareStatement("SELECT SUM(available) as total FROM books");
            ResultSet rsAvailable = psAvailable.executeQuery();
            int available = 0;
            if (rsAvailable.next() && rsAvailable.getString("total") != null) {
                available = rsAvailable.getInt("total");
                availableBooksLabel.setText(String.valueOf(available));
            } else {
                availableBooksLabel.setText("0");
            }

            issuedBooksLabel.setText(String.valueOf(total - available));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void handleLogout(ActionEvent event) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/Login.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 800, 600);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(scene);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void showDashboard(ActionEvent event) {
        if (initialCenter != null) {
            mainBorderPane.setCenter(initialCenter);
            loadStatistics();
        }
    }

    @FXML
    void showBooks(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/BookManagement.fxml"));
            Node node = loader.load();
            mainBorderPane.setCenter(node);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void showTransactions(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/TransactionManagement.fxml"));
            Node node = loader.load();
            mainBorderPane.setCenter(node);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void showUsers(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/UserManagement.fxml"));
            Node node = loader.load();
            mainBorderPane.setCenter(node);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
