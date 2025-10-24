package main;

import java.util.*;
import config.config;

public class main {

    private static final Scanner sc = new Scanner(System.in);
    private static final config db = new config();

    public static void main(String[] args) {
        db.connectDB();
        System.out.println("Connected to Hoteldb.db (or created it if missing).");

        boolean running = true;
        while (running) {
            System.out.println("\n=== HOTEL BOOKING SYSTEM ===");
            System.out.println("[1] Login");
            System.out.println("[2] Register");
            System.out.println("[0] Exit");
            System.out.print("Enter choice: ");

            int choice = -1;
            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("Invalid input! Enter a number only.");
                continue;
            }

            switch (choice) {
                case 1:
                    loginUser();
                    break;
                case 2:
                    registerUser();
                    break;
                case 0:
                    System.out.println("Exiting system...");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // ===== Register =====
    private static void registerUser() {
        System.out.println("\n=== REGISTER ACCOUNT ===");
        System.out.print("Enter Username: ");
        String username = sc.nextLine().trim();
        System.out.print("Enter Password: ");
        String password = sc.nextLine().trim();

        List<Map<String, Object>> existing = db.fetchRecords("SELECT * FROM tbl_user WHERE username = ?", username);
        if (!existing.isEmpty()) {
            System.out.println("Username already exists!");
            return;
        }

        System.out.println("Select User Type:");
        System.out.println("[1] Admin");
        System.out.println("[2] Guest");
        System.out.print("Enter choice: ");
        int typeChoice;
        try {
            typeChoice = Integer.parseInt(sc.nextLine().trim());
        } catch (Exception e) {
            typeChoice = 2;
        }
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

            // get last inserted user id
            List<Map<String,Object>> last = db.fetchRecords("SELECT user_id FROM tbl_user ORDER BY user_id DESC LIMIT 1");
            if (!last.isEmpty()) {
                int uid = Integer.parseInt(last.get(0).get("user_id").toString());
                db.addRecord("INSERT INTO tbl_guest (user_id, name, email, phone) VALUES (?, ?, ?, ?)",
                        uid, name, email, phone);
            } else {
                System.out.println("Warning: could not fetch new user id; guest details not saved.");
            }
            System.out.println("Account registered (guest). Please wait for admin approval.");
        } else {
            System.out.println("Admin account created and approved.");
        }
    }

    // ===== Login =====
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
        String type = (currentUser.get("user_type") != null) ? currentUser.get("user_type").toString() : "guest";
        String status = (currentUser.get("status") != null) ? currentUser.get("status").toString() : "pending";
        int userId = Integer.parseInt(currentUser.get("user_id").toString());

        if ("guest".equals(type) && "pending".equalsIgnoreCase(status)) {
            System.out.println("Your account is still pending admin approval.");
            return;
        }

        if ("admin".equalsIgnoreCase(type)) {
            adminDashboard();
        } else {
            guestDashboard(userId);
        }
    }

    // ===== Admin Dashboard =====
    private static void adminDashboard() {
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
            int choice;
            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("Invalid choice.");
                continue;
            }
            switch (choice) {
                case 1: approveGuests(); break;
                case 2: manageGuests(); break;
                case 3: manageRooms(); break;
                case 4: manageBookings(); break;
                case 5: managePayments(); break;
                case 0: stay = false; break;
                default: System.out.println("Invalid choice."); break;
            }
        }
    }

    private static void approveGuests() {
        db.viewRecords("SELECT user_id, username, status FROM tbl_user WHERE user_type='guest' AND status='pending'",
                new String[]{"ID","Username","Status"},
                new String[]{"user_id","username","status"});
        System.out.print("Enter ID to approve (0 to cancel): ");
        int id = Integer.parseInt(sc.nextLine().trim());
        if (id != 0) {
            db.updateRecord("UPDATE tbl_user SET status='approved' WHERE user_id=?", id);
            System.out.println("Approved.");
        }
    }

    // ===== Guest Dashboard =====
    private static void guestDashboard(int userId) {
        boolean stay = true;
        while (stay) {
            System.out.println("\n=== GUEST DASHBOARD ===");
            System.out.println("[1] View Available Rooms");
            System.out.println("[2] Book Room");
            System.out.println("[3] View My Bookings");
            System.out.println("[0] Logout");
            System.out.print("Enter choice: ");
            int choice;
            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (Exception e) {
                System.out.println("Invalid choice.");
                continue;
            }

            switch (choice) {
                case 1:
                    db.viewRecords("SELECT room_id, room_number, room_type, price, status FROM tbl_room WHERE status='Available'",
                            new String[]{"Room ID","Room No","Type","Price","Status"},
                            new String[]{"room_id","room_number","room_type","price","status"});
                    break;
                case 2:
                    System.out.print("Enter Room ID: ");
                    int rid = Integer.parseInt(sc.nextLine().trim());
                    System.out.print("Enter Check-In (YYYY-MM-DD): ");
                    String ci = sc.nextLine().trim();
                    System.out.print("Enter Check-Out (YYYY-MM-DD): ");
                    String co = sc.nextLine().trim();
                    db.addRecord("INSERT INTO tbl_booking (user_id, room_id, checkin_date, checkout_date, booking_status) VALUES (?, ?, ?, ?, ?)",
                            userId, rid, ci, co, "Pending");
                    System.out.println("Booking requested.");
                    break;
                case 3:
                    db.viewRecords(
                            "SELECT b.booking_id, r.room_number, b.checkin_date, b.checkout_date, b.booking_status " +
                                    "FROM tbl_booking b JOIN tbl_room r ON b.room_id = r.room_id " +
                                    "WHERE b.user_id = " + userId,
                            new String[]{"Booking ID","Room","Check-In","Check-Out","Status"},
                            new String[]{"booking_id","room_number","checkin_date","checkout_date","booking_status"});
                    break;
                case 0: stay = false; break;
                default: System.out.println("Invalid choice."); break;
            }
        }
    }

    // admin manage helpers (simple reads)
    private static void manageGuests() {
        db.viewRecords("SELECT guest_id, user_id, name, email, phone FROM tbl_guest",
                new String[]{"Guest ID","User ID","Name","Email","Phone"},
                new String[]{"guest_id","user_id","name","email","phone"});
    }

    private static void manageRooms() {
        db.viewRecords("SELECT room_id, room_number, room_type, price, status FROM tbl_room",
                new String[]{"Room ID","Room No","Type","Price","Status"},
                new String[]{"room_id","room_number","room_type","price","status"});
    }

    private static void manageBookings() {
        db.viewRecords("SELECT booking_id, user_id, room_id, checkin_date, checkout_date, booking_status FROM tbl_booking",
                new String[]{"Booking ID","User ID","Room ID","Check-In","Check-Out","Status"},
                new String[]{"booking_id","user_id","room_id","checkin_date","checkout_date","booking_status"});
    }

    private static void managePayments() {
        db.viewRecords("SELECT payment_id, booking_id, amount, payment_date, payment_method, status FROM tbl_payment",
                new String[]{"Payment ID","Booking ID","Amount","Date","Method","Status"},
                new String[]{"payment_id","booking_id","amount","payment_date","payment_method","status"});
    }
}
