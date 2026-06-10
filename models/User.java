package com.tattoosalon.models;

public class User {
    private int id;
    private String login;
    private String password;
    private String role;
    private Integer clientId;
    private Integer masterId;

    public User() {}

    public User(int id, String login, String password, String role, Integer clientId, Integer masterId) {
        this.id = id;
        this.login = login;
        this.password = password;
        this.role = role;
        this.clientId = clientId;
        this.masterId = masterId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public Integer getMasterId() { return masterId; }
    public void setMasterId(Integer masterId) { this.masterId = masterId; }
}