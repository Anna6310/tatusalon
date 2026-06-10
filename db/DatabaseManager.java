package com.tattoosalon.db;
import java.io.InputStream;
import com.tattoosalon.models.*;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class DatabaseManager {

    private Connection connection;
    private final String connectionUrl;

    // Конструктор читает настройки из db.properties
    public DatabaseManager() {
        Properties props = new Properties();
        try (InputStream is = getClass().getResourceAsStream("/db.properties")) {
            if (is == null) throw new IOException("Файл db.properties не найден в resources");
            props.load(is);
        } catch (IOException e) {
            System.err.println("Не удалось загрузить db.properties, использую значения по умолчанию");
            props.setProperty("db.host", "localhost");
            props.setProperty("db.port", "1433");
            props.setProperty("db.name", "TattooSalon");
            props.setProperty("db.user", "javauser");
            props.setProperty("db.password", "qwerty123");
        }
        this.connectionUrl = buildUrl(
                props.getProperty("db.host"),
                props.getProperty("db.port"),
                props.getProperty("db.name"),
                props.getProperty("db.user"),
                props.getProperty("db.password")
        );
        connect();
    }

    private String buildUrl(String host, String port, String dbName, String user, String password) {
        return "jdbc:sqlserver://" + host + ":" + port
                + ";databaseName=" + dbName
                + ";user=" + user
                + ";password=" + password
                + ";encrypt=false;loginTimeout=3";
    }

    private void connect() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<Connection> future = executor.submit(() -> DriverManager.getConnection(connectionUrl));
        try {
            connection = future.get(5, TimeUnit.SECONDS);
            System.out.println("Подключение к БД успешно");
        } catch (Exception e) {
            connection = null;
            System.err.println("Ошибка подключения к БД: " + e.getMessage());
        } finally {
            executor.shutdownNow();
        }
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────── АУТЕНТИФИКАЦИЯ ────────────
    public User authenticate(String login, String password) {
        if (!isConnected()) return null;
        String sql = "SELECT * FROM Users WHERE login = ? AND password = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, login);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new User(
                        rs.getInt("id"),
                        rs.getString("login"),
                        rs.getString("password"),
                        rs.getString("role"),
                        rs.getObject("client_id") != null ? rs.getInt("client_id") : null,
                        rs.getObject("master_id") != null ? rs.getInt("master_id") : null
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // ──────────── КЛИЕНТЫ ────────────
    public boolean registerClient(String fullName, String phone, String email, String login, String password) {
        if (!isConnected()) return false;
        try {
            connection.setAutoCommit(false);
            // вставка клиента
            String clientSql = "INSERT INTO Client (full_name, phone, email) VALUES (?, ?, ?)";
            int clientId;
            try (PreparedStatement stmt = connection.prepareStatement(clientSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, fullName);
                stmt.setString(2, phone);
                stmt.setString(3, email.isEmpty() ? null : email);
                stmt.executeUpdate();
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) clientId = rs.getInt(1);
                else throw new SQLException("Не удалось получить ID клиента");
            }
            // вставка пользователя
            String userSql = "INSERT INTO Users (login, password, role, client_id) VALUES (?, ?, 'CLIENT', ?)";
            try (PreparedStatement stmt = connection.prepareStatement(userSql)) {
                stmt.setString(1, login);
                stmt.setString(2, password);
                stmt.setInt(3, clientId);
                stmt.executeUpdate();
            }
            connection.commit();
            return true;
        } catch (SQLException e) {
            try { connection.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            return false;
        } finally {
            try { connection.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // ──────────── МАСТЕРА ────────────
    public List<Master> getAllMasters() {
        List<Master> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT * FROM Master ORDER BY full_name";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Master m = new Master();
                m.setId(rs.getInt("id"));
                m.setFullName(rs.getString("full_name"));
                m.setSpecialization(rs.getString("specialization"));
                m.setExperience(rs.getInt("experience"));
                m.setPhone(rs.getString("phone"));
                m.setPortfolioUrl(rs.getString("portfolio_url"));
                list.add(m);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void addMaster(Master master) {
        if (!isConnected()) return;
        String sql = "INSERT INTO Master (full_name, specialization, experience, phone) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, master.getFullName());
            stmt.setString(2, master.getSpecialization());
            stmt.setInt(3, master.getExperience());
            stmt.setString(4, master.getPhone());
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void updateMaster(Master master) {
        if (!isConnected()) return;
        String sql = "UPDATE Master SET full_name = ?, specialization = ?, experience = ?, phone = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, master.getFullName());
            stmt.setString(2, master.getSpecialization());
            stmt.setInt(3, master.getExperience());
            stmt.setString(4, master.getPhone());
            stmt.setInt(5, master.getId());
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public boolean deleteMaster(int masterId) {
        if (!isConnected()) return false;
        // Проверка, есть ли записи
        String checkSql = "SELECT COUNT(*) FROM Appointment WHERE master_id = ?";
        try (PreparedStatement check = connection.prepareStatement(checkSql)) {
            check.setInt(1, masterId);
            ResultSet rs = check.executeQuery();
            rs.next();
            if (rs.getInt(1) > 0) return false;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        String sql = "DELETE FROM Master WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, masterId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────── УСЛУГИ ────────────
    public List<Service> getAllServices() {
        List<Service> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT * FROM Service ORDER BY name";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Service s = new Service();
                s.setId(rs.getInt("id"));
                s.setName(rs.getString("name"));
                s.setBasePrice(rs.getDouble("base_price"));
                s.setComplexity(rs.getInt("complexity"));
                s.setDurationHours(rs.getInt("duration_hours"));
                list.add(s);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // ──────────── ЗАПИСИ ────────────
    public boolean createAppointment(Appointment app) {
        if (!isConnected()) return false;

        // Проверка: есть ли активная запись у этого мастера в это время
        String checkSql = "SELECT COUNT(*) FROM Appointment WHERE master_id = ? AND appointment_time = ? AND status != 'CANCELED'";
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, app.getMasterId());
            checkStmt.setTimestamp(2, Timestamp.valueOf(app.getAppointmentTime()));
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            if (rs.getInt(1) > 0) {
                return false; // время уже занято активной записью
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        // Вставка
        String sql = "INSERT INTO Appointment (client_id, master_id, service_id, appointment_time, status, final_price) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, app.getClientId());
            stmt.setInt(2, app.getMasterId());
            stmt.setInt(3, app.getServiceId());
            stmt.setTimestamp(4, Timestamp.valueOf(app.getAppointmentTime()));
            stmt.setString(5, app.getStatus());
            stmt.setDouble(6, app.getFinalPrice());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            // 2627 – уникальность (защита от дублирования, если вдруг две вставки одновременно)
            if (e.getErrorCode() == 2627) return false;
            e.printStackTrace();
            return false;
        }
    }

    public List<Appointment> getAppointmentsByClient(int clientId) {
        List<Appointment> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT a.*, m.full_name AS master_name, s.name AS service_name " +
                "FROM Appointment a JOIN Master m ON a.master_id = m.id " +
                "JOIN Service s ON a.service_id = s.id " +
                "WHERE a.client_id = ? AND a.status != 'CANCELED' " +
                "ORDER BY a.appointment_time DESC";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, clientId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Appointment a = mapAppointment(rs);
                a.setMasterName(rs.getString("master_name"));
                a.setServiceName(rs.getString("service_name"));
                list.add(a);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void cancelAppointment(int appointmentId) {
        if (!isConnected()) return;
        String sql = "UPDATE Appointment SET status = 'CANCELED' WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, appointmentId);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<Appointment> getAppointmentsByMaster(int masterId) {
        List<Appointment> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT a.*, c.full_name AS client_name, s.name AS service_name " +
                "FROM Appointment a JOIN Client c ON a.client_id = c.id " +
                "JOIN Service s ON a.service_id = s.id WHERE a.master_id = ? ORDER BY a.appointment_time";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, masterId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Appointment a = mapAppointment(rs);
                a.setClientName(rs.getString("client_name"));
                a.setServiceName(rs.getString("service_name"));
                list.add(a);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void updateAppointmentStatus(int appointmentId, String newStatus) {
        if (!isConnected()) return;
        String sql = "UPDATE Appointment SET status = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, newStatus);
            stmt.setInt(2, appointmentId);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String> getBookedTimeSlots(int masterId, LocalDate date) {
        List<String> slots = new ArrayList<>();
        if (!isConnected()) return slots;
        String sql = "SELECT appointment_time FROM Appointment WHERE master_id = ? AND CAST(appointment_time AS DATE) = ? AND status != 'CANCELED'";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, masterId);
            stmt.setDate(2, Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                LocalDateTime dt = rs.getTimestamp("appointment_time").toLocalDateTime();
                slots.add(String.format("%02d:%02d", dt.getHour(), dt.getMinute()));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return slots;
    }

    // ──────────── ЭСКИЗЫ ────────────
    public List<Sketch> getSketchesByMaster(int masterId) {
        List<Sketch> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT * FROM Sketch WHERE master_id = ? ORDER BY created_date DESC";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, masterId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Sketch s = new Sketch();
                s.setId(rs.getInt("id"));
                s.setMasterId(rs.getInt("master_id"));
                s.setTitle(rs.getString("title"));
                s.setImageData(rs.getBytes("image_data"));
                s.setCreatedDate(rs.getDate("created_date") != null ? rs.getDate("created_date").toLocalDate() : null);
                list.add(s);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean addSketch(Sketch sketch) {
        if (!isConnected()) return false;
        String sql = "INSERT INTO Sketch (master_id, title, image_data) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, sketch.getMasterId());
            stmt.setString(2, sketch.getTitle());
            stmt.setBytes(3, sketch.getImageData());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean deleteSketch(int sketchId, int masterId) {
        if (!isConnected()) return false;
        String sql = "DELETE FROM Sketch WHERE id = ? AND master_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, sketchId);
            stmt.setInt(2, masterId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ──────────── ОТЗЫВЫ ────────────
    public void addReview(Review review) {
        if (!isConnected()) return;
        String sql = "INSERT INTO Review (client_id, master_id, rating, comment) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, review.getClientId());
            stmt.setInt(2, review.getMasterId());
            stmt.setInt(3, review.getRating());
            stmt.setString(4, review.getComment());
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<Review> getReviewsByMaster(int masterId) {
        List<Review> list = new ArrayList<>();
        if (!isConnected()) return list;
        String sql = "SELECT r.*, c.full_name AS client_name FROM Review r JOIN Client c ON r.client_id = c.id WHERE r.master_id = ? ORDER BY r.date DESC";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, masterId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Review r = new Review();
                r.setId(rs.getInt("id"));
                r.setClientId(rs.getInt("client_id"));
                r.setMasterId(rs.getInt("master_id"));
                r.setRating(rs.getInt("rating"));
                r.setComment(rs.getString("comment"));
                r.setDate(rs.getDate("date") != null ? rs.getDate("date").toLocalDate() : null);
                r.setClientName(rs.getString("client_name"));
                list.add(r);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ──────────── АДМИН: УСЛУГИ ────────────
    public void addService(Service service) throws SQLException {
        if (!isConnected()) throw new SQLException("Нет подключения");
        String sql = "INSERT INTO Service (name, base_price, complexity, duration_hours) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, service.getName());
            stmt.setDouble(2, service.getBasePrice());
            stmt.setInt(3, service.getComplexity());
            stmt.setInt(4, service.getDurationHours());
            stmt.executeUpdate();
        }
    }

    public void updateService(Service service) throws SQLException {
        if (!isConnected()) throw new SQLException("Нет подключения");
        String sql = "UPDATE Service SET name = ?, base_price = ?, complexity = ?, duration_hours = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, service.getName());
            stmt.setDouble(2, service.getBasePrice());
            stmt.setInt(3, service.getComplexity());
            stmt.setInt(4, service.getDurationHours());
            stmt.setInt(5, service.getId());
            stmt.executeUpdate();
        }
    }

    public void deleteService(int serviceId) throws SQLException {
        if (!isConnected()) throw new SQLException("Нет подключения");
        String checkSql = "SELECT COUNT(*) FROM Appointment WHERE service_id = ?";
        try (PreparedStatement chk = connection.prepareStatement(checkSql)) {
            chk.setInt(1, serviceId);
            ResultSet rs = chk.executeQuery();
            rs.next();
            if (rs.getInt(1) > 0) throw new SQLException("Невозможно удалить услугу, есть записи клиентов");
        }
        String sql = "DELETE FROM Service WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, serviceId);
            stmt.executeUpdate();
        }
    }

    // ──────────── ВСПОМОГАТЕЛЬНЫЕ ────────────
    private Appointment mapAppointment(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setId(rs.getInt("id"));
        a.setClientId(rs.getInt("client_id"));
        a.setMasterId(rs.getInt("master_id"));
        a.setServiceId(rs.getInt("service_id"));
        a.setAppointmentTime(rs.getTimestamp("appointment_time").toLocalDateTime());
        a.setStatus(rs.getString("status"));
        a.setFinalPrice(rs.getDouble("final_price"));
        try { a.setMasterName(rs.getString("master_name")); } catch (SQLException ignore) {}
        try { a.setServiceName(rs.getString("service_name")); } catch (SQLException ignore) {}
        return a;
    }

    public boolean hasCompletedAppointment(int clientId, int masterId) {
        if (!isConnected()) return false;
        String sql = "SELECT COUNT(*) FROM Appointment WHERE client_id = ? AND master_id = ? AND status = 'COMPLETED'";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, clientId);
            stmt.setInt(2, masterId);
            ResultSet rs = stmt.executeQuery();
            rs.next();
            return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteAppointment(int appointmentId) {
        if (!isConnected()) return false;
        String sql = "DELETE FROM Appointment WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, appointmentId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}