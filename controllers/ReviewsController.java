package com.tattoosalon.controllers;

import com.tattoosalon.MainApp;
import com.tattoosalon.models.Master;
import com.tattoosalon.models.Review;
import com.tattoosalon.utils.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.util.List;

public class ReviewsController {
    @FXML private ComboBox<Master> masterCombo;
    @FXML private ComboBox<Integer> ratingCombo;
    @FXML private TextArea commentArea;
    @FXML private ListView<String> reviewListView;

    @FXML
    public void initialize() {
        ratingCombo.setItems(FXCollections.observableArrayList(1,2,3,4,5));
        ratingCombo.setValue(5);
        List<Master> masters = MainApp.dbManager.getAllMasters();
        masterCombo.setItems(FXCollections.observableArrayList(masters));

        // ----- ИСПРАВЛЕНИЕ ОТОБРАЖЕНИЯ МАСТЕРОВ -----
        masterCombo.setCellFactory(lv -> new ListCell<Master>() {
            @Override protected void updateItem(Master m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null : m.getFullName() + " — " + m.getSpecialization());
            }
        });
        masterCombo.setButtonCell(masterCombo.getCellFactory().call(null));
        // -------------------------------------------

        if (!masters.isEmpty()) {
            masterCombo.getSelectionModel().selectFirst();
            loadReviews(masters.get(0).getId());
        }
        masterCombo.setOnAction(e -> {
            Master m = masterCombo.getValue();
            if (m != null) loadReviews(m.getId());
        });
    }

    private void loadReviews(int masterId) {
        reviewListView.getItems().clear();
        List<Review> reviews = MainApp.dbManager.getReviewsByMaster(masterId);
        for (Review r : reviews) {
            reviewListView.getItems().add("Оценка: " + r.getRating() + " | " + r.getComment() + " | " + r.getClientName());
        }
    }

    @FXML
    private void submitReview() {
        // 1. Проверка, что пользователь – клиент
        Integer clientId = Session.getCurrentUser().getClientId();
        if (clientId == null) {
            showAlert("Только клиенты могут оставлять отзывы.");
            return;
        }

        Master master = masterCombo.getValue();
        Integer rating = ratingCombo.getValue();
        String comment = commentArea.getText();

        if (master == null || rating == null || comment.trim().isEmpty()) {
            showAlert("Заполните все поля");
            return;
        }

        // Проверка, что клиент действительно посещал этого мастера
         if (!MainApp.dbManager.hasCompletedAppointment(clientId, master.getId())) {
             showAlert("Вы можете оставить отзыв только о мастере, у которого были на приёме.");
             return;
         }

        Review r = new Review();
        r.setClientId(clientId);
        r.setMasterId(master.getId());
        r.setRating(rating);
        r.setComment(comment);

        MainApp.dbManager.addReview(r);
        showAlert("Спасибо за отзыв!");
        commentArea.clear();
        loadReviews(master.getId());
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}