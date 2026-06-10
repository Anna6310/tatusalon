package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Appointment;
import com.tattoosalon.utils.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class AppointmentsController {

    @FXML private TableView<Appointment> appointmentsTable;
    @FXML private TableColumn<Appointment, String> masterColumn;
    @FXML private TableColumn<Appointment, String> serviceColumn;
    @FXML private TableColumn<Appointment, String> dateColumn;
    @FXML private TableColumn<Appointment, String> statusColumn;
    @FXML private TableColumn<Appointment, Double> priceColumn;
    @FXML private Label infoLabel;

    @FXML
    public void initialize() {
        masterColumn.setCellValueFactory(new PropertyValueFactory<>("masterName"));
        serviceColumn.setCellValueFactory(new PropertyValueFactory<>("serviceName"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("formattedTime"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("localizedStatus"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("finalPrice"));

        priceColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : String.format("%.0f руб.", price));
            }
        });

        loadAppointments();
    }

    private void loadAppointments() {
        try {
            Integer clientId = Session.getCurrentUser().getClientId();
            if (clientId == null) {
                infoLabel.setText("У данного пользователя нет профиля клиента.");
                return;
            }
            List<Appointment> list = MainApp.dbManager.getAppointmentsByClient(clientId);
            if (list.isEmpty()) infoLabel.setText("У вас ещё нет записей.");
            else infoLabel.setText("Всего записей: " + list.size());
            appointmentsTable.setItems(FXCollections.observableArrayList(list));
        } catch (Exception e) {
            infoLabel.setText("Ошибка загрузки записей.");
            e.printStackTrace();
        }
    }

    @FXML
    private void refreshAppointments() {
        loadAppointments();
    }

    @FXML
    private void cancelAppointment() {
        Appointment selected = appointmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Выберите запись для отмены.");
            return;
        }
        if ("CANCELED".equals(selected.getStatus())) {
            showAlert("Эта запись уже отменена.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Отменить запись к " + selected.getMasterName() + " на " + selected.getFormattedTime() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                MainApp.dbManager.cancelAppointment(selected.getId());
                loadAppointments();
            }
        });
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}