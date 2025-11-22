package main;

import java.util.*;
import config.config;

public class main {

    private static final Scanner sc = new Scanner(System.in);
    private static final config db = new config();

    public static void main(String[] args) {
        db.connectDB();
        db.createTables();
        System.out.println("Connected to Hoteldb.db (tables checked/created).");

        boolean running = true;
        while (running) {
            System.out.println("\n=== HOTEL BOOKING SYSTEM ===");
            System.out.println("[1] Login");
            System.out.println("[2] Register");
            System.out.println("[01] Exit");
            System.out.print("Enter choice: ");

            int choice = readIntSafe();
            switch (choice) {
                case 1: loginUser(); break;
                case 2: registerUser(); break;
                case 0:
                    System.out.println("Exiting system...");
                    running = false;
                    break;
                default: System.out.println("Invalid choice!");
            }
        }
    }

    // ---------- Helpers ----------
    private static int readIntSafe() {
        try { return Integer.parseInt(sc.nextLine().trim()); }
        catch (Exception e) { return -1; }
    }

    private static double readDoubleSafe() {
        try { return Double.parseDouble(sc.nextLine().trim()); }
        catch (Exception e) { return -1; }
    }

    // ========== Register ==========
    private static void registerUser() {
        System.out.println("\n=== REGISTER ACCOUNT ===");
        System.out.print("Enter Username: ");
        String username = sc.nextLine().trim();
        System.out.print("Enter Password: ");
        String password = sc.nextLine().trim();

        List<Map<String, Object>> existing = db.fetchRecords(
                "SELECT * FROM tbl_user WHERE username = ?", username);
        if (!existing.isEmpty()) {
            System.out.println("Username already exists!");
            return;
        }

        System.out.println("Select User Type:");
        System.out.println("[1] Admin");
        System.out.println("[2] Guest");
        System.out.print("Enter choice: ");
        int typeChoice = readIntSafe();
        if (typeChoice != 1) typeChoice = 2;

        String userType = (typeChoice == 1) ? "admin" : "guest";
        String status = userType.equals("admin") ? "approved" : "pending";

        db.addRecord("INSERT INTO tbl_user (username, password, user_type, status) VALUES (?, ?, ?, ?)",
                username, password, userType, status);

        if ("guest".equals(userType)) {
            System.out.print("Enter Full Name: ");
            String name = sc.nextLine().trim();
            System.out.print("Enter Email: ");
            String email = sc.nextLine().trim();
            System.out.print("Enter Phone: ");
            String phone = sc.nextLine().trim();

            List<Map<String, Object>> last = db.fetchRecords(
                    "SELECT user_id FROM tbl_user ORDER BY user_id DESC LIMIT 1");
            if (!last.isEmpty()) {
                int uid = Integer.parseInt(last.get(0).get("user_id").toString());
                db.addRecord("INSERT INTO tbl_guest (user_id, name, email, phone) VALUES (?, ?, ?, ?)",
                        uid, name, email, phone);
            }
            System.out.println("Account registered (guest). Please wait for admin approval.");
        } else {
            System.out.println("Admin account created and approved.");
        }
    }

    // ========== Login ==========
    private static void loginUser() {
        System.out.println("\n=== LOGIN ===");
        System.out.print("Enter Username: ");
        String username = sc.nextLine().trim();
        System.out.print("Enter Password: ");
        String password = sc.nextLine().trim();

        List<Map<String, Object>> user = db.fetchRecords(
                "SELECT * FROM tbl_user WHERE username = ? AND password = ?",
                username, password);

        if (user.isEmpty()) {
            System.out.println("Invalid username or password!");
            return;
        }

        Map<String, Object> currentUser = user.get(0);
        String type = currentUser.get("user_type").toString();
        String status = currentUser.get("status").toString();
        int userId = Integer.parseInt(currentUser.get("user_id").toString());

        if ("guest".equals(type) && "pending".equalsIgnoreCase(status)) {
            System.out.println("Your account is still pending admin approval.");
            return;
        }

        if ("admin".equals(type)) adminDashboard(userId, username);
        else guestDashboard(userId, username);
    }

    // ========== Admin Dashboard ==========
    private static void adminDashboard(int adminId, String adminUsername) {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== ADMIN DASHBOARD ===");
            System.out.println("[1] Approve Guests");
            System.out.println("[2] Manage Guests");
            System.out.println("[3] Manage Rooms");
            System.out.println("[4] Manage Bookings");
            System.out.println("[5] Manage Payments");
            System.out.println("[0] Logout");
            System.out.print("Enter choice: ");

            int choice = readIntSafe();
            switch (choice) {
                case 1: approveGuests(); break;
                case 2: manageGuests(); break;
                case 3: manageRooms(); break;
                case 4: adminManageBookings(); break;
                case 5: adminManagePayments(); break;
                case 0: stay = false; break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    private static void approveGuests() {
        db.viewRecords(
            "SELECT user_id, username, status FROM tbl_user WHERE user_type='guest' AND status='pending'",
            new String[]{"ID","Username","Status"},
            new String[]{"user_id","username","status"});

        System.out.print("Enter ID to approve (0 to cancel): ");
        int id = readIntSafe();
        if (id != 0) {
            db.updateRecord("UPDATE tbl_user SET status='approved' WHERE user_id=?", id);
            System.out.println("Approved.");
        }
    }

    private static void manageGuests() {
        db.viewRecords(
            "SELECT guest_id, user_id, name, email, phone FROM tbl_guest",
            new String[]{"Guest ID","User ID","Name","Email","Phone"},
            new String[]{"guest_id","user_id","name","email","phone"});
    }

    // ---------- Manage Rooms ----------
    private static void manageRooms() {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== MANAGE ROOMS ===");
            System.out.println("[1] View Rooms");
            System.out.println("[2] Add Room");
            System.out.println("[3] Update Room Status");
            System.out.println("[4] Delete Room");
            System.out.println("[0] Back");
            System.out.print("Enter choice: ");
            int choice = readIntSafe();

            switch (choice) {
                case 1:
                    db.viewRecords(
                        "SELECT rowid AS room_id, room_number, room_type, price, status FROM tbl_room",
                        new String[]{"Room ID","Room No","Type","Price","Status"},
                        new String[]{"room_id","room_number","room_type","price","status"});
                    break;

                case 2:
                    System.out.print("Enter Room Number: ");
                    String rno = sc.nextLine().trim();
                    System.out.print("Enter Room Type: ");
                    String rtype = sc.nextLine().trim();
                    System.out.print("Enter Price: ");
                    double price = readDoubleSafe();
                    if (price < 0) { System.out.println("Invalid price."); break; }

                    db.addRecord(
                        "INSERT INTO tbl_room (room_number, room_type, price, status) VALUES (?, ?, ?, 'Available')",
                        rno, rtype, price);

                    System.out.println("Room added successfully!");
                    break;

                case 3:
                    System.out.print("Enter Room ID: ");
                    int rid = readIntSafe();
                    if (rid <= 0) { System.out.println("Invalid ID."); break; }

                    System.out.println("Set Status:\n[1] Available\n[2] Occupied\n[3] Maintenance");
                    int st = readIntSafe();
                    String status = (st == 1) ? "Available" : (st == 2) ? "Occupied" : "Maintenance";

                    db.updateRecord("UPDATE tbl_room SET status=? WHERE rowid=?", status, rid);

                    System.out.println("Room status updated!");
                    break;

                case 4:
                    System.out.print("Enter Room ID to delete: ");
                    int del = readIntSafe();
                    if (del <= 0) { System.out.println("Invalid ID."); break; }

                    db.updateRecord("DELETE FROM tbl_room WHERE rowid=?", del);
                    System.out.println("Room deleted.");
                    break;

                case 0:
                    stay = false;
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // ---------- Admin Manage Bookings ----------
    private static void adminManageBookings() {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== MANAGE BOOKINGS (ADMIN) ===");
            System.out.println("[1] View All Bookings");
            System.out.println("[2] Confirm Booking");
            System.out.println("[3] Cancel Booking");
            System.out.println("[0] Back");
            System.out.print("Enter choice: ");

            int choice = readIntSafe();
            switch (choice) {
                case 1:
                    db.viewRecords(
                        "SELECT booking_id, user_id, room_id, checkin_date, checkout_date, booking_status FROM tbl_booking",
                        new String[]{"Booking ID","User ID","Room ID","Check-In","Check-Out","Status"},
                        new String[]{"booking_id","user_id","room_id","checkin_date","checkout_date","booking_status"});
                    break;

                case 2:
                    System.out.print("Enter Booking ID to confirm: ");
                    int bid = readIntSafe();
                    if (bid <= 0) { System.out.println("Invalid ID."); break; }

                    db.updateRecord("UPDATE tbl_booking SET booking_status='Confirmed' WHERE booking_id=?", bid);

                    List<Map<String,Object>> res =
                        db.fetchRecords("SELECT room_id FROM tbl_booking WHERE booking_id = ?", bid);

                    if (!res.isEmpty() && res.get(0).get("room_id") != null) {
                        int roomId = Integer.parseInt(res.get(0).get("room_id").toString());
                        db.updateRecord("UPDATE tbl_room SET status='Occupied' WHERE rowid=?", roomId);
                    }

                    System.out.println("Booking confirmed.");
                    break;

                case 3:
                    System.out.print("Enter Booking ID to cancel/delete: ");
                    int cb = readIntSafe();
                    if (cb <= 0) { System.out.println("Invalid ID."); break; }

                    List<Map<String,Object>> r =
                        db.fetchRecords("SELECT room_id, booking_status FROM tbl_booking WHERE booking_id = ?", cb);

                    if (!r.isEmpty()) {
                        Object roomObj = r.get(0).get("room_id");
                        String bstatus = r.get(0).get("booking_status").toString();

                        if (roomObj != null && "Confirmed".equalsIgnoreCase(bstatus)) {
                            int roomId = Integer.parseInt(roomObj.toString());
                            db.updateRecord("UPDATE tbl_room SET status='Available' WHERE rowid=?", roomId);
                        }
                    }

                    db.updateRecord("DELETE FROM tbl_booking WHERE booking_id = ?", cb);
                    System.out.println("Booking deleted/cancelled.");
                    break;

                case 0:
                    stay = false;
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // ---------- Admin Manage Payments ----------
    private static void adminManagePayments() {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== MANAGE PAYMENTS (ADMIN) ===");
            System.out.println("[1] View Payments");
            System.out.println("[2] Add Payment for Booking");
            System.out.println("[0] Back");
            System.out.print("Enter choice: ");

            int choice = readIntSafe();

            switch (choice) {
                case 1:
                    db.viewRecords(
                        "SELECT payment_id, booking_id, amount, payment_date, payment_method, status FROM tbl_payment",
                        new String[]{"Payment ID","Booking ID","Amount","Date","Method","Status"},
                        new String[]{"payment_id","booking_id","amount","payment_date","payment_method","status"});
                    break;

                case 2:
                    System.out.print("Enter Booking ID: ");
                    int bid = readIntSafe();
                    if (bid <= 0) { System.out.println("Invalid booking ID."); break; }

                    System.out.print("Enter Amount: ");
                    double amt = readDoubleSafe();
                    if (amt < 0) { System.out.println("Invalid amount."); break; }

                    System.out.print("Enter Payment Method (Cash/Card/Other): ");
                    String method = sc.nextLine().trim();

                    String today = java.time.LocalDate.now().toString();

                    db.addRecord(
                        "INSERT INTO tbl_payment (booking_id, amount, payment_date, payment_method, status) VALUES (?, ?, ?, ?, ?)",
                        bid, amt, today, method, "Completed");

                    db.updateRecord("UPDATE tbl_booking SET booking_status = 'Paid' WHERE booking_id = ?", bid);

                    System.out.println("Payment recorded.");
                    break;

                case 0:
                    stay = false;
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // ========== Guest Dashboard ==========
    private static void guestDashboard(int userId, String username) {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== GUEST DASHBOARD ===");
            System.out.println("[1] View Available Rooms");
            System.out.println("[2] Book Room");
            System.out.println("[3] View My Bookings");
            System.out.println("[0] Logout");
            System.out.print("Enter choice: ");

            int choice = readIntSafe();

            switch (choice) {
                case 1:
                    db.viewRecords(
                        "SELECT rowid AS room_id, room_number, room_type, price, status FROM tbl_room WHERE status='Available'",
                        new String[]{"Room ID","Room No","Type","Price","Status"},
                        new String[]{"room_id","room_number","room_type","price","status"});
                    break;

                case 2:
                    bookRoomFlow(userId);
                    break;

                case 3:
                    db.viewRecords(
                        "SELECT b.booking_id, r.room_number, b.checkin_date, b.checkout_date, b.booking_status " +
                        "FROM tbl_booking b LEFT JOIN tbl_room r ON b.room_id = r.rowid WHERE b.user_id = ?",
                        new String[]{"Booking ID","Room","Check-In","Check-Out","Status"},
                        new String[]{"booking_id","room_number","checkin_date","checkout_date","booking_status"},
                        userId);
                    break;

                case 0:
                    stay = false;
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void bookRoomFlow(int userId) {
        db.viewRecords(
            "SELECT rowid AS room_id, room_number, room_type, price FROM tbl_room WHERE status='Available'",
            new String[]{"Room ID","Room No","Type","Price"},
            new String[]{"room_id","room_number","room_type","price"});

        System.out.print("Enter Room ID to book (0 to cancel): ");
        int rid = readIntSafe();
        if (rid == 0) {
            System.out.println("Booking cancelled."); 
            return;
        }

        List<Map<String,Object>> rr = db.fetchRecords("SELECT status FROM tbl_room WHERE rowid = ?", rid);
        if (rr.isEmpty()) {
            System.out.println("Room not found.");
            return;
        }

        String st = rr.get(0).get("status").toString();
        if (!"Available".equalsIgnoreCase(st)) {
            System.out.println("Room is not available.");
            return;
        }

        System.out.print("Enter Check-In (YYYY-MM-DD): ");
        String ci = sc.nextLine().trim();
        System.out.print("Enter Check-Out (YYYY-MM-DD): ");
        String co = sc.nextLine().trim();

        db.addRecord(
            "INSERT INTO tbl_booking (user_id, room_id, checkin_date, checkout_date, booking_status) VALUES (?, ?, ?, ?, ?)",
            userId, rid, ci, co, "Reserved");

        db.updateRecord("UPDATE tbl_room SET status='Occupied' WHERE rowid = ?", rid);

        System.out.println("Booking requested. Please wait for admin confirmation.");
    }
}
