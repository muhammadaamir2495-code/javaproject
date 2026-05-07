package com.library.controller;

import com.library.dao.DatabaseHelper;
import com.library.model.Book;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class BookController {

    @FXML private TextField titleField;
    @FXML private TextField authorField;
    @FXML private TextField quantityField;
    
    @FXML private TableView<Book> bookTable;
    @FXML private TableColumn<Book, Integer> colId;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, String> colAuthor;
    @FXML private TableColumn<Book, Integer> colQuantity;
    @FXML private TableColumn<Book, Integer> colAvailable;

    private ObservableList<Book> bookList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colAuthor.setCellValueFactory(new PropertyValueFactory<>("author"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colAvailable.setCellValueFactory(new PropertyValueFactory<>("available"));

        loadBooks();

        // Listen for selection changes
        bookTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                titleField.setText(newSelection.getTitle());
                authorField.setText(newSelection.getAuthor());
                quantityField.setText(String.valueOf(newSelection.getQuantity()));
            }
        });
    }

    private void loadBooks() {
        bookList.clear();
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM books");
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                bookList.add(new Book(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getInt("quantity"),
                        rs.getInt("available")
                ));
            }
            bookTable.setItems(bookList);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void addBook(ActionEvent event) {
        String title = titleField.getText();
        String author = authorField.getText();
        String quantityStr = quantityField.getText();

        if (title.isEmpty() || author.isEmpty() || quantityStr.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "All fields are required.");
            return;
        }

        try {
            int quantity = Integer.parseInt(quantityStr);
            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("INSERT INTO books (title, author, quantity, available) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, title);
                ps.setString(2, author);
                ps.setInt(3, quantity);
                ps.setInt(4, quantity); // initially available = quantity
                ps.executeUpdate();
                loadBooks();
                clearFields();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Book added successfully.");
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Quantity must be a valid number.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void updateBook(ActionEvent event) {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.ERROR, "Selection Error", "Please select a book to update.");
            return;
        }

        try {
            int newQuantity = Integer.parseInt(quantityField.getText());
            int diff = newQuantity - selected.getQuantity();
            int newAvailable = selected.getAvailable() + diff;

            if (newAvailable < 0) {
                showAlert(Alert.AlertType.ERROR, "Update Error", "Cannot reduce quantity below issued amount.");
                return;
            }

            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE books SET title=?, author=?, quantity=?, available=? WHERE id=?")) {
                ps.setString(1, titleField.getText());
                ps.setString(2, authorField.getText());
                ps.setInt(3, newQuantity);
                ps.setInt(4, newAvailable);
                ps.setInt(5, selected.getId());
                ps.executeUpdate();
                loadBooks();
                clearFields();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Book updated successfully.");
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Quantity must be a valid number.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void deleteBook(ActionEvent event) {
        Book selected = bookTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.ERROR, "Selection Error", "Please select a book to delete.");
            return;
        }

        if (selected.getQuantity() != selected.getAvailable()) {
            showAlert(Alert.AlertType.ERROR, "Delete Error", "Cannot delete book while copies are issued.");
            return;
        }

        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM books WHERE id=?")) {
            ps.setInt(1, selected.getId());
            ps.executeUpdate();
            loadBooks();
            clearFields();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Book deleted successfully.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clearFields() {
        titleField.clear();
        authorField.clear();
        quantityField.clear();
        bookTable.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
