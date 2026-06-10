package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Sketch;
import com.tattoosalon.utils.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class SketchesController {

    @FXML private TextField titleField;
    @FXML private Label infoLabel;
    @FXML private ListView<Sketch> sketchesList;

    private byte[] currentImageData;

    @FXML
    public void initialize() {
        loadSketches();
        sketchesList.setCellFactory(lv -> new ListCell<Sketch>() {
            @Override
            protected void updateItem(Sketch s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.getTitle() + " (добавлен: " + s.getCreatedDate() + ")");
            }
        });
    }

    private void loadSketches() {
        try {
            Integer masterId = Session.getCurrentUser().getMasterId();
            if (masterId == null) {
                infoLabel.setText("Ошибка: не найден мастер");
                return;
            }
            List<Sketch> sketches = MainApp.dbManager.getSketchesByMaster(masterId);
            sketchesList.setItems(FXCollections.observableArrayList(sketches));
            infoLabel.setText("Эскизов: " + sketches.size());
        } catch (Exception e) {
            infoLabel.setText("Ошибка загрузки");
            e.printStackTrace();
        }
    }

    @FXML
    private void uploadImage() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(null);
        if (file != null) {
            try {
                currentImageData = Files.readAllBytes(file.toPath());
                infoLabel.setText("Загружено: " + file.getName());
            } catch (IOException e) {
                infoLabel.setText("Ошибка чтения файла");
            }
        }
    }

    @FXML
    private void addSketch() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            infoLabel.setText("Введите название эскиза");
            return;
        }
        if (currentImageData == null) {
            infoLabel.setText("Сначала загрузите изображение");
            return;
        }
        Sketch sketch = new Sketch();
        sketch.setMasterId(Session.getCurrentUser().getMasterId());
        sketch.setTitle(title);
        sketch.setImageData(currentImageData);
        boolean ok = MainApp.dbManager.addSketch(sketch);
        if (ok) {
            infoLabel.setText("Эскиз добавлен");
            titleField.clear();
            currentImageData = null;
            loadSketches();
        } else {
            infoLabel.setText("Ошибка сохранения");
        }
    }

    @FXML
    private void deleteSketch() {
        Sketch selected = sketchesList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            infoLabel.setText("Выберите эскиз");
            return;
        }
        boolean ok = MainApp.dbManager.deleteSketch(selected.getId(), Session.getCurrentUser().getMasterId());
        if (ok) loadSketches();
        else infoLabel.setText("Ошибка удаления");
    }
}