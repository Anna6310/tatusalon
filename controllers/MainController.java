package com.tattoosalon.controllers;

import com.tattoosalon.utils.Session;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.io.IOException;

public class MainController {
    @FXML private TabPane tabPane;
    @FXML private Tab appointmentsTab;
    @FXML private Tab newAppointmentTab;
    @FXML private Tab portfolioTab;
    @FXML private Tab reviewsTab;

    private Tab masterAppointmentsTab;
    private Tab sketchesTab;
    private Tab adminMastersTab;
    private Tab adminServicesTab;

    @FXML
    public void initialize() {
        String role = Session.getCurrentUser().getRole();

        switch (role) {
            case "CLIENT":
                break;
            case "MASTER":
                tabPane.getTabs().remove(newAppointmentTab);
                addMasterTabs();
                break;
            case "ADMIN":
                addAdminTabs();
                break;
        }
        if ("MASTER".equals(role) || "ADMIN".equals(role)) {
            tabPane.getTabs().remove(reviewsTab);
        }

        try {
            appointmentsTab.setContent(loadFXML("/views/appointments_view.fxml"));
            newAppointmentTab.setContent(loadFXML("/views/new_appointment_view.fxml"));
            portfolioTab.setContent(loadFXML("/views/portfolio_view.fxml"));
            reviewsTab.setContent(loadFXML("/views/reviews_view.fxml"));
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void addMasterTabs() {
        masterAppointmentsTab = new Tab("Мои записи (мастер)");
        masterAppointmentsTab.setClosable(false);
        try { masterAppointmentsTab.setContent(loadFXML("/views/master_appointments_view.fxml")); }
        catch (IOException e) { masterAppointmentsTab.setContent(new javafx.scene.control.Label("Ошибка")); }
        tabPane.getTabs().add(1, masterAppointmentsTab);

        sketchesTab = new Tab("Мои эскизы");
        sketchesTab.setClosable(false);
        try { sketchesTab.setContent(loadFXML("/views/sketches_view.fxml")); }
        catch (IOException e) { sketchesTab.setContent(new javafx.scene.control.Label("Ошибка")); }
        tabPane.getTabs().add(sketchesTab);
    }

    private void addAdminTabs() {
        adminMastersTab = new Tab("Управление мастерами");
        adminMastersTab.setClosable(false);
        try { adminMastersTab.setContent(loadFXML("/views/admin_masters_view.fxml")); }
        catch (IOException e) { adminMastersTab.setContent(new javafx.scene.control.Label("Ошибка")); }
        tabPane.getTabs().add(adminMastersTab);

        adminServicesTab = new Tab("Управление услугами");
        adminServicesTab.setClosable(false);
        try { adminServicesTab.setContent(loadFXML("/views/admin_services_view.fxml")); }
        catch (IOException e) { adminServicesTab.setContent(new javafx.scene.control.Label("Ошибка")); }
        tabPane.getTabs().add(adminServicesTab);
    }

    private Node loadFXML(String fxmlPath) throws IOException {
        return FXMLLoader.load(getClass().getResource(fxmlPath));
    }

    @FXML
    private void handleLogout() {
        Session.logout();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
            Stage stage = (Stage) tabPane.getScene().getWindow();
            stage.setScene(new Scene(root, 400, 300));
        } catch (Exception e) { e.printStackTrace(); }
    }
}