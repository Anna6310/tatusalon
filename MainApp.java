package com.tattoosalon;

import com.tattoosalon.db.DatabaseManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class MainApp extends Application {
    public static DatabaseManager dbManager; // глобальный доступ

    @Override
    public void start(Stage primaryStage) throws Exception {
        dbManager = new DatabaseManager();
        if (!dbManager.isConnected()) {
            System.err.println("Нет подключения к БД. Приложение будет закрыто.");

            // Показываем окно с ошибкой
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ошибка подключения");
            alert.setHeaderText("Не удалось подключиться к базе данных");
            alert.setContentText("Проверьте, запущен ли SQL Server, и правильность параметров подключения в файле db.properties.\n\nПриложение будет закрыто.");
            alert.showAndWait();

            Platform.exit();
            return;
        }
        Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
        primaryStage.setTitle("Тату-салон");
        primaryStage.setScene(new Scene(root, 400, 300));
        primaryStage.setOnCloseRequest(e -> {
            dbManager.close();
            Platform.exit();
            System.exit(0);
        });
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}