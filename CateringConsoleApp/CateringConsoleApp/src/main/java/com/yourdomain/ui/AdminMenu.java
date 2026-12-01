package com.yourdomain.ui;

import com.yourdomain.dao.ActivityLogDao;
import com.yourdomain.dao.DataAccessException;
import com.yourdomain.dao.UserDao;
import com.yourdomain.model.ActivityLog;
import com.yourdomain.model.User;

import java.util.ArrayList;
import java.util.List;

/** Administrator / Caterer Owner console: full access. */
public class AdminMenu {
    private final User admin;
    private final UserDao userDao = new UserDao();
    private final ActivityLogDao auditDao = new ActivityLogDao();
    private final PackageConsole packages;
    private final BookingConsole bookings;

    public AdminMenu(User admin) {
        this.admin = admin;
        this.packages = new PackageConsole(admin);
        this.bookings = new BookingConsole(admin);
    }

    public void show() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("==========================================");
            System.out.println("  ADMIN MENU  -  " + admin.fullName());
            System.out.println("==========================================");
            System.out.println(" 1. View All System Users");
            System.out.println(" 2. View Pending Registrations");
            System.out.println(" 3. Approve User Account");
            System.out.println(" 4. Update User Role & Status");
            System.out.println(" 5. Manage Catering Packages");
            System.out.println(" 6. Manage Bookings & Payments");
            System.out.println(" 7. Reports");
            System.out.println(" 8. View System Audit Logs");
            System.out.println(" 9. Deactivate / Reactivate User Account");
            System.out.println(" 0. Logout");
            int choice = readIntInput("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> viewAllUsers();
                    case 2 -> viewPendingRegistrations();
                    case 3 -> approveUserAccount();
                    case 4 -> updateUserRoleAndStatus();
                    case 5 -> packages.manageMenu();
                    case 6 -> bookings.manageMenu(true);
                    case 7 -> new ReportConsole().menu();
                    case 8 -> logsMenu();
                    case 9 -> deactivateOrReactivate();
                    case 0 -> running = false;
                    default -> System.out.println("  [!] Invalid option.");
                }
            } catch (DataAccessException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            }
        }
    }

    // ---- Required admin features -------------------------------------------------------------

    private void viewAllUsers() {
        ConsoleUtil.title("ALL SYSTEM USERS");
        List<User> users = userDao.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        printUserTable(users);
        System.out.println("Total accounts: " + users.size());
    }

    private void viewPendingRegistrations() {
        ConsoleUtil.title("PENDING REGISTRATIONS");
        List<User> pending = userDao.getPendingUsers();
        if (pending.isEmpty()) {
            System.out.println("No accounts are awaiting approval.");
            return;
        }
        printUserTable(pending);
        System.out.println("Pending accounts: " + pending.size());
    }

    private void approveUserAccount() {
        ConsoleUtil.title("APPROVE USER ACCOUNT");
        List<User> pending = userDao.getPendingUsers();
        if (pending.isEmpty()) {
            System.out.println("No accounts are awaiting approval.");
            return;
        }
        printUserTable(pending);

        while (true) {
            int targetId = readIntInput("Enter Target User ID to approve (0 to cancel): ");
            if (targetId == 0) {
                System.out.println("Approval cancelled.");
                return;
            }
            User target = pending.stream().filter(u -> u.id() == targetId).findFirst().orElse(null);
            if (target == null) {
                System.out.println("  [!] User ID " + targetId + " is not in the pending list. Try again.");
                continue;
            }
            if (userDao.approveUser(targetId, admin.id())) {
                System.out.println();
                System.out.println("[SUCCESS] Account approved: ID " + target.id() + " - "
                        + target.username() + " (" + target.role() + ") is now APPROVED.");
            } else {
                System.out.println("  [ERROR] Approval failed. No record was updated.");
            }
            return;
        }
    }

    /** Deliverable 7: update another user's role and status, with validation and self-edit guard. */
    private void updateUserRoleAndStatus() {
        ConsoleUtil.title("UPDATE USER ROLE & STATUS");
        List<User> users = userDao.getAllUsers();
        printUserTable(users);

        User target;
        while (true) {
            int targetId = readIntInput("Enter Target User ID (0 to cancel): ");
            if (targetId == 0) {
                System.out.println("Update cancelled.");
                return;
            }
            if (targetId == admin.id()) {
                System.out.println("WARNING: Modifying the currently active admin account is restricted.");
                continue;
            }
            target = users.stream().filter(u -> u.id() == targetId).findFirst().orElse(null);
            if (target != null) break;
            System.out.println("  [!] User ID " + targetId + " does not exist. Try again.");
        }
        System.out.println("Selected: " + target.username() + " (current role: " + target.role()
                + ", status: " + target.status() + ")");

        String newRole = readValidRole();
        if (newRole == null) {
            System.out.println("Update cancelled.");
            return;
        }
        String newStatus = readValidStatus();
        if (newStatus == null) {
            System.out.println("Update cancelled.");
            return;
        }
        if (userDao.updateUserRoleAndStatus(target.id(), newRole, newStatus, admin.id())) {
            System.out.println();
            System.out.println("[SUCCESS] User ID " + target.id() + " (" + target.username()
                    + ") updated: role = " + newRole + ", status = " + newStatus + ".");
        } else {
            System.out.println("  [ERROR] Update failed. No record was changed.");
        }
    }

    /** Soft delete (INACTIVE) and reactivation of accounts, as required by the proposal. */
    private void deactivateOrReactivate() {
        ConsoleUtil.title("DEACTIVATE / REACTIVATE ACCOUNT");
        List<User> users = userDao.getAllUsers();
        printUserTable(users);
        int id = readIntInput("Enter User ID (0 to cancel): ");
        if (id == 0) {
            System.out.println("Cancelled.");
            return;
        }
        User target = users.stream().filter(u -> u.id() == id).findFirst().orElse(null);
        if (target == null) {
            System.out.println("  [!] User ID not found.");
        } else if (target.id() == admin.id()) {
            System.out.println("WARNING: Modifying the currently active admin account is restricted.");
        } else if (target.status().equals("PENDING")) {
            System.out.println("  [!] Pending accounts must be approved first.");
        } else {
            String next = target.status().equals("APPROVED") ? "INACTIVE" : "APPROVED";
            if (ConsoleUtil.confirm("Set " + target.username() + " to " + next + "?")
                    && userDao.updateUserRoleAndStatus(id, target.role(), next, admin.id())) {
                System.out.println("[SUCCESS] Account is now " + next + ".");
            }
        }
    }

    // ---- Input validation wrappers (never throw on bad input) -------------------------------

    /** Reads an integer; letters or symbols print a message and re-prompt instead of crashing. */
    private static int readIntInput(String prompt) {
        while (true) {
            String input = ConsoleUtil.readLine(prompt);
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Invalid input. Please enter a whole number (digits only).");
            }
        }
    }

    /** Keeps asking until ADMIN, STAFF or CUSTOMER is typed. Returns null if the admin enters 0. */
    private static String readValidRole() {
        while (true) {
            String input = ConsoleUtil.readLine("New role (ADMIN / STAFF / CUSTOMER, 0 to cancel): ").toUpperCase();
            if (input.equals("0")) return null;
            if (input.equals("ADMIN") || input.equals("STAFF") || input.equals("CUSTOMER")) return input;
            System.out.println("  [!] Invalid role. Choose ADMIN, STAFF or CUSTOMER.");
        }
    }

    /** Keeps asking until APPROVED or PENDING is typed. Returns null if the admin enters 0. */
    private static String readValidStatus() {
        while (true) {
            String input = ConsoleUtil.readLine("New status (APPROVED / PENDING, 0 to cancel): ").toUpperCase();
            if (input.equals("0")) return null;
            if (input.equals("APPROVED") || input.equals("PENDING")) return input;
            System.out.println("  [!] Invalid status. Choose APPROVED or PENDING.");
        }
    }

    // ---- System audit logs (Deliverable 8) ---------------------------------------------------

    private void logsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- SYSTEM AUDIT LOGS ---");
            System.out.println(" 1. View All System Logs");
            System.out.println(" 2. Filter Logs by User ID");
            System.out.println(" 3. Clear All Logs");
            System.out.println(" 0. Back");
            int c = readIntInput("Choose an option: ");
            switch (c) {
                case 1 -> {
                    ConsoleUtil.title("ALL SYSTEM LOGS");
                    printLogs(auditDao.getAllLogs());
                }
                case 2 -> {
                    int uid = readIntInput("Enter User ID (0 to cancel): ");
                    if (uid != 0) {
                        ConsoleUtil.title("LOGS FOR USER ID " + uid);
                        printLogs(auditDao.getLogsByUserId(uid));
                    }
                }
                case 3 -> clearLogs();
                case 0 -> back = true;
                default -> System.out.println("  [!] Invalid option.");
            }
        }
    }

    /** Clearing is guarded by a typed confirmation, and the clear itself is logged afterwards. */
    private void clearLogs() {
        System.out.println("WARNING: this permanently deletes ALL activity log history.");
        String answer = ConsoleUtil.readLine("Type CLEAR to confirm (anything else cancels): ");
        if (!answer.equals("CLEAR")) {
            System.out.println("Cancelled. No logs were deleted.");
            return;
        }
        int removed = auditDao.clearLogs();
        auditDao.logAction(admin.id(), "LOGS_CLEARED", "Admin [" + admin.id() + "] cleared " + removed + " log entries");
        System.out.println("[SUCCESS] " + removed + " log entries cleared.");
    }

    private void printLogs(List<ActivityLog> logs) {
        if (logs.isEmpty()) {
            System.out.println("No log entries found.");
            return;
        }
        String border = "+-------+----------+--------------------+-------------------------------------+----------------------+";
        String fmt = "| %-5s | %-8s | %-18s | %-35s | %-20s |%n";
        System.out.println(border);
        System.out.printf(fmt, "ID", "User ID", "Action", "Description", "Timestamp");
        System.out.println(border);
        for (ActivityLog l : logs) {
            String desc = l.description();
            // long descriptions wrap onto extra lines instead of being cut off
            System.out.printf(fmt, l.logId(), l.userId(), ConsoleUtil.truncate(l.actionType(), 18),
                    desc.substring(0, Math.min(35, desc.length())), l.timestamp());
            for (int i = 35; i < desc.length(); i += 35) {
                System.out.printf(fmt, "", "", "", desc.substring(i, Math.min(i + 35, desc.length())), "");
            }
        }
        System.out.println(border);
        System.out.println("Entries: " + logs.size());
    }

    // ---- Formatted table helper (required) ---------------------------------------------------

    /**
     * Renders any list of users as an aligned, bordered table using
     * %-5s (ID), %-15s (Username), %-12s (Role) and %-10s (Status).
     */
    public static void printUserTable(List<User> users) {
        String border = "+-------+-----------------+--------------+------------+";
        String rowFormat = "| %-5s | %-15s | %-12s | %-10s |%n";

        System.out.println(border);
        System.out.printf(rowFormat, "ID", "Username", "Role", "Status");
        System.out.println(border);
        for (User u : users) {
            System.out.printf(rowFormat,
                    String.valueOf(u.id()),
                    ConsoleUtil.truncate(u.username(), 15),
                    u.role(),
                    u.status());
        }
        System.out.println(border);
    }
}
