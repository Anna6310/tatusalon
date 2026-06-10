package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.User;
import com.tattoosalon.utils.Session;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {
    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void handleLogin() {
        String login = loginField.getText().trim();
        String pass = passwordField.getText();
        if (login.isEmpty() || pass.isEmpty()) {
            errorLabel.setText("Заполните логин и пароль");
            return;
        }
        User user = MainApp.dbManager.authenticate(login, pass);
        if (user != null) {
            Session.setCurrentUser(user);
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/main.fxml"));
                Parent root = loader.load();
                Stage stage = (Stage) loginField.getScene().getWindow();
                stage.setScene(new Scene(root, 1000, 700));
                stage.setTitle("Тату-салон - " + user.getRole());
                stage.show();
            } catch (Exception e) { e.printStackTrace(); }
        } else {
            errorLabel.setText("Неверный логин или пароль");
        }
    }

    @FXML
    private void handleRegister() throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/views/register.fxml"));
        Stage stage = (Stage) loginField.getScene().getWindow();
        stage.setScene(new Scene(root, 400, 500));
        stage.setTitle("Регистрация");
    }
}