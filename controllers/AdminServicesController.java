package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Service;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public class AdminServicesController {

    @FXML private TableView<Service> servicesTable;
    @FXML private TableColumn<Service, String> nameColumn;
    @FXML private TableColumn<Service, Double> priceColumn;
    @FXML private TableColumn<Service, Integer> complexityColumn;
    @FXML private TableColumn<Service, Integer> durationColumn;

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("basePrice"));
        complexityColumn.setCellValueFactory(new PropertyValueFactory<>("complexity"));
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("durationHours"));

        priceColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : String.format("%.0f", price));
            }
        });

        refresh();
    }

    @FXML
    private void refresh() {
        servicesTable.setItems(FXCollections.observableArrayList(MainApp.dbManager.getAllServices()));
    }

    @FXML
    private void showAddDialog() {
        Service newService = new Service();
        if (showServiceDialog(newService, "Добавление услуги")) {
            try {
                MainApp.dbManager.addService(newService);
                refresh();
            } catch (Exception e) { showAlert("Ошибка добавления: " + e.getMessage()); }
        }
    }

    @FXML
    private void editService() {
        Service selected = servicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Выберите услугу"); return; }
        Service editService = new Service();
        editService.setId(selected.getId());
        editService.setName(selected.getName());
        editService.setBasePrice(selected.getBasePrice());
        editService.setComplexity(selected.getComplexity());
        editService.setDurationHours(selected.getDurationHours());
        if (showServiceDialog(editService, "Редактирование услуги")) {
            try {
                MainApp.dbManager.updateService(editService);
                refresh();
            } catch (Exception e) { showAlert("Ошибка обновления: " + e.getMessage()); }
        }
    }

    @FXML
    private void deleteService() {
        Service selected = servicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Выберите услугу"); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Удалить услугу \"" + selected.getName() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    MainApp.dbManager.deleteService(selected.getId());
                    refresh();
                } catch (Exception e) { showAlert("Ошибка удаления: " + e.getMessage()); }
            }
        });
    }

    private boolean showServiceDialog(Service service, String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20));

        TextField nameField = new TextField(service.getName());
        TextField priceField = new TextField(String.valueOf(service.getBasePrice()));
        TextField complexityField = new TextField(String.valueOf(service.getComplexity()));
        TextField durationField = new TextField(String.valueOf(service.getDurationHours()));

        grid.add(new Label("Название:"), 0,0); grid.add(nameField,1,0);
        grid.add(new Label("Цена (руб):"),0,1); grid.add(priceField,1,1);
        grid.add(new Label("Сложность (1-5):"),0,2); grid.add(complexityField,1,2);
        grid.add(new Label("Длительность (ч):"),0,3); grid.add(durationField,1,3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                service.setName(nameField.getText().trim());
                service.setBasePrice(Double.parseDouble(priceField.getText().trim()));
                service.setComplexity(Integer.parseInt(complexityField.getText().trim()));
                service.setDurationHours(Integer.parseInt(durationField.getText().trim()));
                return true;
            } catch (NumberFormatException e) {
                showAlert("Цена, сложность и длительность должны быть числами");
                return false;
            }
        }
        return false;
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}