package com.tattoosalon.models;

import java.time.LocalDate;

/**
 * Модель отзыва.
 * Поле clientName заполняется через JOIN в DatabaseManager.
 */
public class Review {
    private int id;
    private int clientId;
    private int masterId;
    private int rating;
    private String comment;
    private LocalDate date;

    // Из JOIN
    private String clientName;

    public Review() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public int getMasterId() { return masterId; }
    public void setMasterId(int masterId) { this.masterId = masterId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getClientName() { return clientName != null ? clientName : "Клиент #" + clientId; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    /**
     * Строка со звёздочками для отображения рейтинга.
     */
    public String getStars() {
        return "★".repeat(rating) + "☆".repeat(5 - rating);
    }
}