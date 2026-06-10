package com.tattoosalon.models;

import java.time.LocalDate;

public class Sketch {
    private int id;
    private int masterId;
    private String title;
    private byte[] imageData;
    private LocalDate createdDate;

    public Sketch() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getMasterId() { return masterId; }
    public void setMasterId(int masterId) { this.masterId = masterId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public byte[] getImageData() { return imageData; }
    public void setImageData(byte[] imageData) { this.imageData = imageData; }
    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }
}