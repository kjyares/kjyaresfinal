package config;

import java.sql.*;
import java.util.*;

public class config {

    private static Connection con;

    // ============================
    // CONNECT TO DATABASE
    // ============================
    public static Connection connectDB() {
        try {
            if (con == null || con.isClosed()) {
                Class.forName("org.sqlite.JDBC");
                con = DriverManager.getConnection("jdbc:sqlite:Hoteldb.db");
            }
        } catch (Exception e) {
            System.out.println("Connection Error: " + e.getMessage());
        }
        return con;
    }

    // ============================
    // CREATE TABLES & FIX COLUMNS
    // ============================
    public void createTables() {
        try (Connection conn = connectDB();
             Statement stmt = conn.createStatement()) {

            // USERS TABLE
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbl_user (" +
                        "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "username TEXT UNIQUE, " +
                        "password TEXT, " +
                        "user_type TEXT, " +
                        "status TEXT)"
            );

            // GUEST TABLE
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbl_guest (" +
                        "guest_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER, " +
                        "name TEXT, " +
                        "email TEXT, " +
                        "phone TEXT, " +
                        "FOREIGN KEY(user_id) REFERENCES tbl_user(user_id))"
            );

            // ROOM TABLE
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbl_room (" +
                        "room_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "room_number TEXT, " +
                        "room_type TEXT, " +
                        "price REAL, " +
                        "status TEXT)"
            );

            // Add missing columns to tbl_room safely
            addColumnIfNotExists("tbl_room", "room_number", "TEXT");
            addColumnIfNotExists("tbl_room", "room_type", "TEXT");
            addColumnIfNotExists("tbl_room", "price", "REAL");
            addColumnIfNotExists("tbl_room", "status", "TEXT");

            // BOOKING TABLE
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbl_booking (" +
                        "booking_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_id INTEGER, " +
                        "room_id INTEGER, " +
                        "checkin_date TEXT, " +
                        "checkout_date TEXT, " +
                        "booking_status TEXT, " +
                        "FOREIGN KEY(user_id) REFERENCES tbl_user(user_id), " +
                        "FOREIGN KEY(room_id) REFERENCES tbl_room(room_id))"
            );

            // PAYMENT TABLE
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tbl_payment (" +
                        "payment_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "booking_id INTEGER, " +
                        "amount REAL, " +
                        "payment_date TEXT, " +
                        "payment_method TEXT, " +
                        "status TEXT, " +
                        "FOREIGN KEY(booking_id) REFERENCES tbl_booking(booking_id))"
            );

            System.out.println("All tables checked and created successfully!");

        } catch (Exception e) {
            System.out.println("Table Creation Error: " + e.getMessage());
        }
    }

    // ============================
    // ADD COLUMN IF NOT EXISTS
    // ============================
    private void addColumnIfNotExists(String tableName, String columnName, String columnType) {
        try (Statement stmt = connectDB().createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + tableName + ");")) {

            boolean exists = false;
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                stmt.executeUpdate("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType);
                System.out.println("Added missing column '" + columnName + "' to table " + tableName);
            }

        } catch (Exception e) {
            System.out.println("Add Column Error: " + e.getMessage());
        }
    }

    // ============================
    // ADD RECORD
    // ============================
    public void addRecord(String sql, Object... values) {
        try (PreparedStatement pstmt = connectDB().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.out.println("Add Error: " + e.getMessage());
        }
    }

    // ============================
    // UPDATE RECORD
    // ============================
    public void updateRecord(String sql, Object... values) {
        try (PreparedStatement pstmt = connectDB().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.out.println("Update Error: " + e.getMessage());
        }
    }

    // ============================
    // DELETE RECORD
    // ============================
    public void deleteRecord(String sql, Object... values) {
        try (PreparedStatement pstmt = connectDB().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.out.println("Delete Error: " + e.getMessage());
        }
    }

    // ============================
    // VIEW RECORDS
    // ============================
    public void viewRecords(String sqlQuery, String[] headers, String[] colNames, Object... values) {
        if (headers.length != colNames.length) {
            System.out.println("Error: Column header count does not match column names count.");
            return;
        }

        try (PreparedStatement pstmt = connectDB().prepareStatement(sqlQuery)) {
            if (values != null) {
                for (int i = 0; i < values.length; i++) {
                    pstmt.setObject(i + 1, values[i]);
                }
            }
            ResultSet rs = pstmt.executeQuery();

            System.out.println("-------------------------------------------------------------------------------");
            for (String header : headers) {
                System.out.printf("%-20s", header);
            }
            System.out.println("\n-------------------------------------------------------------------------------");

            while (rs.next()) {
                for (String col : colNames) {
                    String value = rs.getString(col);
                    System.out.printf("%-20s", value != null ? value : "");
                }
                System.out.println();
            }
            System.out.println("-------------------------------------------------------------------------------");

        } catch (Exception e) {
            System.out.println("View Error: " + e.getMessage());
        }
    }

    // ============================
    // FETCH RECORD
    // ============================
    public List<Map<String, Object>> fetchRecords(String sql, Object... values) {
        List<Map<String, Object>> list = new ArrayList<>();
        try (PreparedStatement pstmt = connectDB().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }

            ResultSet rs = pstmt.executeQuery();
            ResultSetMetaData md = rs.getMetaData();
            int columns = md.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columns; i++) {
                    row.put(md.getColumnName(i), rs.getObject(i));
                }
                list.add(row);
            }

        } catch (Exception e) {
            System.out.println("Fetch Error: " + e.getMessage());
        }
        return list;
    }
}
