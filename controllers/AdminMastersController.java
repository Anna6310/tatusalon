package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Master;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public class AdminMastersController {

    @FXML private TableView<Master> mastersTable;
    @FXML private TableColumn<Master, String> nameColumn;
    @FXML private TableColumn<Master, String> specColumn;
    @FXML private TableColumn<Master, Integer> expColumn;
    @FXML private TableColumn<Master, String> phoneColumn;

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        specColumn.setCellValueFactory(new PropertyValueFactory<>("specialization"));
        expColumn.setCellValueFactory(new PropertyValueFactory<>("experience"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        refresh();
    }

    @FXML
    private void refresh() {
        mastersTable.setItems(FXCollections.observableArrayList(MainApp.dbManager.getAllMasters()));
    }

    @FXML
    private void showAddDialog() {
        Master newMaster = new Master();
        if (showMasterDialog(newMaster, "Добавление мастера")) {
            MainApp.dbManager.addMaster(newMaster);
            refresh();
        }
    }

    @FXML
    private void editMaster() {
        Master selected = mastersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Выберите мастера");
            return;
        }
        if (showMasterDialog(selected, "Редактирование мастера")) {
            MainApp.dbManager.updateMaster(selected);
            refresh();
        }
    }

    @FXML
    private void deleteMaster() {
        Master selected = mastersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Выберите мастера");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить мастера " + selected.getFullName() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                boolean ok = MainApp.dbManager.deleteMaster(selected.getId());
                if (ok) refresh();
                else showAlert("Невозможно удалить: у мастера есть записи");
            }
        });
    }

    private boolean showMasterDialog(Master master, String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20));

        TextField nameField = new TextField(master.getFullName());
        TextField specField = new TextField(master.getSpecialization());
        TextField expField = new TextField(String.valueOf(master.getExperience()));
        TextField phoneField = new TextField(master.getPhone());

        grid.add(new Label("ФИО:"), 0,0); grid.add(nameField, 1,0);
        grid.add(new Label("Специализация:"), 0,1); grid.add(specField, 1,1);
        grid.add(new Label("Опыт (лет):"), 0,2); grid.add(expField, 1,2);
        grid.add(new Label("Телефон:"), 0,3); grid.add(phoneField, 1,3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            master.setFullName(nameField.getText().trim());
            master.setSpecialization(specField.getText().trim());
            try {
                master.setExperience(Integer.parseInt(expField.getText().trim()));
            } catch (NumberFormatException e) {
                showAlert("Опыт должен быть числом");
                return false;
            }
            master.setPhone(phoneField.getText().trim());
            return true;
        }
        return false;
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}