package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.*;
import com.tattoosalon.utils.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AppointmentController {

    @FXML private ComboBox<Master> masterCombo;
    @FXML private ComboBox<Service> serviceCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> timeCombo;
    @FXML private Label priceLabel;
    @FXML private Label errorLabel;

    private static final List<String> ALL_SLOTS = List.of(
            "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00"
    );

    @FXML
    public void initialize() {
        loadMasters();
        loadServices();

        datePicker.setValue(LocalDate.now().plusDays(1));
        datePicker.setDayCellFactory(dp -> new DateCell() {
            @Override public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isBefore(LocalDate.now().plusDays(1)));
            }
        });

        masterCombo.setOnAction(e -> { updatePrice(); loadAvailableSlots(); });
        serviceCombo.setOnAction(e -> updatePrice());
        datePicker.setOnAction(e -> loadAvailableSlots());

        // ----- ИСПРАВЛЕНИЕ ОТОБРАЖЕНИЯ -----
        masterCombo.setCellFactory(lv -> new ListCell<Master>() {
            @Override protected void updateItem(Master m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null :
                        m.getFullName() + " (" + m.getSpecialization() + ", опыт: " + m.getExperience() + " лет)");
            }
        });
        masterCombo.setButtonCell(masterCombo.getCellFactory().call(null));

        serviceCombo.setCellFactory(lv -> new ListCell<Service>() {
            @Override protected void updateItem(Service s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.getName() + " — " + String.format("%.0f руб.", s.getBasePrice()));
            }
        });
        serviceCombo.setButtonCell(serviceCombo.getCellFactory().call(null));
        // ---------------------------------

        loadAvailableSlots();
    }

    private void loadMasters() {
        List<Master> masters = MainApp.dbManager.getAllMasters();
        masterCombo.setItems(FXCollections.observableArrayList(masters));
        masterCombo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Master m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null :
                        m.getFullName() + " (" + m.getSpecialization() + ", опыт: " + m.getExperience() + " лет)");
            }
        });
        if (!masters.isEmpty()) masterCombo.getSelectionModel().selectFirst();
    }

    private void loadServices() {
        List<Service> services = MainApp.dbManager.getAllServices();
        serviceCombo.setItems(FXCollections.observableArrayList(services));
        serviceCombo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Service s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.getName() + " — " + String.format("%.0f руб.", s.getBasePrice()));
            }
        });
        if (!services.isEmpty()) {
            serviceCombo.getSelectionModel().selectFirst();
            updatePrice();
        }
    }

    private void updatePrice() {
        Service s = serviceCombo.getValue();
        if (s != null) priceLabel.setText(String.format("Цена: %.0f руб.", s.getBasePrice()));
    }

    private void loadAvailableSlots() {
        Master master = masterCombo.getValue();
        LocalDate date = datePicker.getValue();
        if (master == null || date == null) return;

        List<String> booked = MainApp.dbManager.getBookedTimeSlots(master.getId(), date);
        List<String> available = new ArrayList<>();
        for (String slot : ALL_SLOTS) if (!booked.contains(slot)) available.add(slot);
        timeCombo.setItems(FXCollections.observableArrayList(available));
        if (!available.isEmpty()) timeCombo.getSelectionModel().selectFirst();
        errorLabel.setText(available.isEmpty() ? "На этот день все слоты заняты" : "");
    }

    @FXML
    private void bookAppointment() {
        Master master = masterCombo.getValue();
        Service service = serviceCombo.getValue();
        LocalDate date = datePicker.getValue();
        String timeStr = timeCombo.getValue();

        if (master == null || service == null || date == null || timeStr == null) {
            errorLabel.setText("Заполните все поля");
            return;
        }

        LocalDateTime dateTime = LocalDateTime.of(date, LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm")));
        if (dateTime.isBefore(LocalDateTime.now())) {
            errorLabel.setText("Нельзя записаться в прошлое");
            return;
        }

        Appointment app = new Appointment();
        app.setClientId(Session.getCurrentUser().getClientId());
        app.setMasterId(master.getId());
        app.setServiceId(service.getId());
        app.setAppointmentTime(dateTime);
        app.setStatus("CONFIRMED");
        app.setFinalPrice(service.getBasePrice());

        boolean success = MainApp.dbManager.createAppointment(app);
        if (success) {
            errorLabel.setStyle("-fx-text-fill: green;");
            errorLabel.setText("Запись успешно создана!");
            loadAvailableSlots();
        } else {
            errorLabel.setStyle("-fx-text-fill: red;");
            errorLabel.setText("Это время уже занято, выберите другое");
        }
    }
}