package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class RegisterController {

    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void handleRegister() {
        String fullName = fullNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String login = loginField.getText().trim();
        String password = passwordField.getText();

        if (fullName.isEmpty() || phone.isEmpty() || login.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Заполните все обязательные поля");
            return;
        }

        boolean success = MainApp.dbManager.registerClient(fullName, phone, email, login, password);
        if (success) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
                Parent root = loader.load();
                Stage stage = (Stage) errorLabel.getScene().getWindow();
                stage.setScene(new Scene(root, 400, 300));
                stage.setTitle("Тату-салон - вход");
            } catch (Exception e) { e.printStackTrace(); }
        } else {
            errorLabel.setText("Ошибка: телефон или логин уже заняты");
        }
    }

    @FXML
    private void handleGoToLogin() throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
        Stage stage = (Stage) errorLabel.getScene().getWindow();
        stage.setScene(new Scene(root, 400, 300));
    }
}