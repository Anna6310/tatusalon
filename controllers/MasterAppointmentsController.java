package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Appointment;
import com.tattoosalon.utils.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class MasterAppointmentsController {

    @FXML private TableView<Appointment> appointmentsTable;
    @FXML private TableColumn<Appointment, String> clientColumn;
    @FXML private TableColumn<Appointment, String> serviceColumn;
    @FXML private TableColumn<Appointment, String> dateColumn;
    @FXML private TableColumn<Appointment, String> statusColumn;
    @FXML private TableColumn<Appointment, Double> priceColumn;
    @FXML private Label infoLabel;

    @FXML
    public void initialize() {
        clientColumn.setCellValueFactory(new PropertyValueFactory<>("clientName"));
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
            Integer masterId = Session.getCurrentUser().getMasterId();
            if (masterId == null) {
                infoLabel.setText("Ошибка: у вас нет профиля мастера");
                return;
            }
            List<Appointment> list = MainApp.dbManager.getAppointmentsByMaster(masterId);
            appointmentsTable.setItems(FXCollections.observableArrayList(list));
            infoLabel.setText("Всего записей: " + list.size());
        } catch (Exception e) {
            infoLabel.setText("Ошибка загрузки");
            e.printStackTrace();
        }
    }

    @FXML
    private void markCompleted() {
        Appointment selected = appointmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Выберите запись");
            return;
        }
        if (!"CONFIRMED".equals(selected.getStatus())) {
            showAlert("Можно отметить только подтверждённые записи");
            return;
        }
        MainApp.dbManager.updateAppointmentStatus(selected.getId(), "COMPLETED");
        loadAppointments();
    }

    @FXML
    private void refresh() {
        loadAppointments();
    }

    @FXML
    private void deleteAppointment() {
        Appointment selected = appointmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Выберите запись для удаления.");
            return;
        }
        String status = selected.getStatus();
        if (!"COMPLETED".equals(status) && !"CANCELED".equals(status)) {
            showAlert("Можно удалять только выполненные или отменённые записи.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить запись клиента " + selected.getClientName() +
                        " на " + selected.getFormattedTime() + "? Это действие необратимо.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                boolean ok = MainApp.dbManager.deleteAppointment(selected.getId());
                if (ok) {
                    loadAppointments();
                    showAlert("Запись удалена.");
                } else {
                    showAlert("Ошибка удаления.");
                }
            }
        });
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}