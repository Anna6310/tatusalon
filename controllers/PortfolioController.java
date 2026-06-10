package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Master;
import com.tattoosalon.models.Sketch;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.util.List;

public class PortfolioController {
    @FXML private ComboBox<Master> masterCombo;
    @FXML private FlowPane imageFlowPane;

    @FXML
    public void initialize() {
        List<Master> masters = MainApp.dbManager.getAllMasters();
        masterCombo.setItems(FXCollections.observableArrayList(masters));

        // ----- ИСПРАВЛЕНИЕ ОТОБРАЖЕНИЯ МАСТЕРОВ -----
        masterCombo.setCellFactory(lv -> new ListCell<Master>() {
            @Override protected void updateItem(Master m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null : m.getFullName());
            }
        });
        masterCombo.setButtonCell(masterCombo.getCellFactory().call(null));
        // -------------------------------------------

        if (!masters.isEmpty()) {
            masterCombo.getSelectionModel().selectFirst();
            loadPortfolio(masters.get(0).getId());
        }
        masterCombo.setOnAction(e -> {
            Master selected = masterCombo.getValue();
            if (selected != null) loadPortfolio(selected.getId());
        });
    }

    private void loadPortfolio(int masterId) {
        imageFlowPane.getChildren().clear();
        List<Sketch> sketches = MainApp.dbManager.getSketchesByMaster(masterId);
        for (Sketch s : sketches) {
            if (s.getImageData() != null) {
                Image img = new Image(new ByteArrayInputStream(s.getImageData()));
                ImageView iv = new ImageView(img);
                iv.setFitWidth(200);
                iv.setFitHeight(200);
                iv.setPreserveRatio(true);
                iv.setStyle("-fx-border-color: gray; -fx-padding: 5px; -fx-cursor: hand;");

// Добавляем обработчик клика для увеличения
                iv.setOnMouseClicked(event -> {
                    Stage zoomStage = new Stage();
                    zoomStage.setTitle("Эскиз: " + s.getTitle());
                    ImageView zoomView = new ImageView(img);
                    zoomView.setPreserveRatio(true);
                    zoomView.setFitWidth(600);
                    zoomView.setFitHeight(600);
                    ScrollPane scroll = new ScrollPane(zoomView);
                    scroll.setFitToWidth(true);
                    scroll.setFitToHeight(true);
                    Scene scene = new Scene(scroll, 650, 650);
                    zoomStage.setScene(scene);
                    zoomStage.show();
                });

                imageFlowPane.getChildren().add(iv);
            }
        }
    }
}