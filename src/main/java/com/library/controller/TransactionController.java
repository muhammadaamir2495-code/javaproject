package com.library.controller;

import com.library.dao.DatabaseHelper;
import com.library.model.Transaction;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class TransactionController {

    @FXML
    private TextField userIdField;
    @FXML
    private TextField bookIdField;
    @FXML
    private DatePicker issueDatePicker;
    @FXML
    private DatePicker dueDatePicker;

    @FXML
    private TableView<Transaction> transactionTable;
    @FXML
    private TableColumn<Transaction, Integer> colId;
    @FXML
    private TableColumn<Transaction, Integer> colUserId;
    @FXML
    private TableColumn<Transaction, Integer> colBookId;
    @FXML
    private TableColumn<Transaction, Date> colIssueDate;
    @FXML
    private TableColumn<Transaction, Date> colDueDate;
    @FXML
    private TableColumn<Transaction, Date> colReturnDate;
    @FXML
    private TableColumn<Transaction, Double> colFine;

    private ObservableList<Transaction> transactionList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUserId.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colBookId.setCellValueFactory(new PropertyValueFactory<>("bookId"));
        colIssueDate.setCellValueFactory(new PropertyValueFactory<>("issueDate"));
        colDueDate.setCellValueFactory(new PropertyValueFactory<>("dueDate"));
        colReturnDate.setCellValueFactory(new PropertyValueFactory<>("returnDate"));
        colFine.setCellValueFactory(new PropertyValueFactory<>("fine"));

        issueDatePicker.setValue(LocalDate.now());
        dueDatePicker.setValue(LocalDate.now().plusDays(14)); // default 2 weeks

        loadTransactions();

        transactionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                userIdField.setText(String.valueOf(newSelection.getUserId()));
                bookIdField.setText(String.valueOf(newSelection.getBookId()));
                if(newSelection.getIssueDate() != null) {
                    issueDatePicker.setValue(newSelection.getIssueDate().toLocalDate());
                }
                if(newSelection.getDueDate() != null) {
                    dueDatePicker.setValue(newSelection.getDueDate().toLocalDate());
                }
            }
        });
    }

    private void loadTransactions() {
        transactionList.clear();
        String query = "SELECT * FROM transactions";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                transactionList.add(new Transaction(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("book_id"),
                        rs.getDate("issue_date"),
                        rs.getDate("due_date"),
                        rs.getDate("return_date"),
                        rs.getDouble("fine")
                ));
            }
            transactionTable.setItems(transactionList);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load transactions: " + e.getMessage());
        }
    }

    @FXML
    private void issueBook(ActionEvent event) {
        if (userIdField.getText().isEmpty() || bookIdField.getText().isEmpty() || issueDatePicker.getValue() == null || dueDatePicker.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill all fields.");
            return;
        }

        try {
            int userId = Integer.parseInt(userIdField.getText());
            int bookId = Integer.parseInt(bookIdField.getText());
            Date issueDate = Date.valueOf(issueDatePicker.getValue());
            Date dueDate = Date.valueOf(dueDatePicker.getValue());

            try (Connection conn = DatabaseHelper.getConnection()) {
                conn.setAutoCommit(false); // start transaction

                // Check book availability
                String checkQuery = "SELECT available FROM books WHERE id = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkQuery)) {
                    checkStmt.setInt(1, bookId);
                    ResultSet rs = checkStmt.executeQuery();
                    if (rs.next()) {
                        int available = rs.getInt("available");
                        if (available <= 0) {
                            showAlert(Alert.AlertType.WARNING, "Not Available", "This book is currently not available.");
                            conn.rollback();
                            return;
                        }
                    } else {
                        showAlert(Alert.AlertType.WARNING, "Not Found", "Book ID not found.");
                        conn.rollback();
                        return;
                    }
                }

                // Insert Transaction
                String insertQuery = "INSERT INTO transactions (user_id, book_id, issue_date, due_date) VALUES (?, ?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                    insertStmt.setInt(1, userId);
                    insertStmt.setInt(2, bookId);
                    insertStmt.setDate(3, issueDate);
                    insertStmt.setDate(4, dueDate);
                    insertStmt.executeUpdate();
                }

                // Update Book
                String updateBookQuery = "UPDATE books SET available = available - 1 WHERE id = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateBookQuery)) {
                    updateStmt.setInt(1, bookId);
                    updateStmt.executeUpdate();
                }

                conn.commit();
                loadTransactions();
                clearFields();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Book issued successfully.");

            } catch (SQLException e) {
                e.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to issue book: " + e.getMessage());
            }

        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Input Error", "User ID and Book ID must be valid integers.");
        }
    }

    @FXML
    private void returnBook(ActionEvent event) {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a transaction to return.");
            return;
        }

        if (selected.getReturnDate() != null) {
            showAlert(Alert.AlertType.INFORMATION, "Info", "This book is already returned.");
            return;
        }

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);

            Date returnDate = Date.valueOf(LocalDate.now());
            double fine = calculateFineAmount(selected.getDueDate().toLocalDate(), LocalDate.now());

            String updateTxnQuery = "UPDATE transactions SET return_date = ?, fine = ? WHERE id = ?";
            try (PreparedStatement updateTxnStmt = conn.prepareStatement(updateTxnQuery)) {
                updateTxnStmt.setDate(1, returnDate);
                updateTxnStmt.setDouble(2, fine);
                updateTxnStmt.setInt(3, selected.getId());
                updateTxnStmt.executeUpdate();
            }

            String updateBookQuery = "UPDATE books SET available = available + 1 WHERE id = ?";
            try (PreparedStatement updateBookStmt = conn.prepareStatement(updateBookQuery)) {
                updateBookStmt.setInt(1, selected.getBookId());
                updateBookStmt.executeUpdate();
            }

            conn.commit();
            loadTransactions();
            clearFields();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Book returned successfully. Fine: $" + fine);

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to return book: " + e.getMessage());
        }
    }

    @FXML
    private void calculateFine(ActionEvent event) {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a transaction.");
            return;
        }
        
        if (selected.getReturnDate() != null) {
            showAlert(Alert.AlertType.INFORMATION, "Fine Details", "Final fine amount is $" + selected.getFine());
            return;
        }

        double fine = calculateFineAmount(selected.getDueDate().toLocalDate(), LocalDate.now());
        showAlert(Alert.AlertType.INFORMATION, "Estimated Fine", "Estimated fine till today is $" + fine);
    }

    private double calculateFineAmount(LocalDate dueDate, LocalDate returnDate) {
        if (returnDate.isAfter(dueDate)) {
            long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
            return daysLate * 2.0; // $2 per day late
        }
        return 0.0;
    }

    private void clearFields() {
        userIdField.clear();
        bookIdField.clear();
        issueDatePicker.setValue(LocalDate.now());
        dueDatePicker.setValue(LocalDate.now().plusDays(14));
        transactionTable.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
