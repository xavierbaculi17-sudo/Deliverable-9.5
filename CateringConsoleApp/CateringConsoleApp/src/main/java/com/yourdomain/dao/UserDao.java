package com.yourdomain.dao;

import com.yourdomain.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** All users-table access. Every query is a parameterized PreparedStatement. */
public class UserDao {
    private final ActivityLogDao activity = new ActivityLogDao();

    /** Returns every registered account regardless of role or status. */
    public List<User> getAllUsers() {
        String sql = "SELECT user_id, username, password_hash, full_name, contact_no, email, role, status "
                   + "FROM users ORDER BY user_id";
        return queryList(sql, null);
    }

    /** Returns all accounts (any role) whose status is PENDING. */
    public List<User> getPendingUsers() {
        String sql = "SELECT user_id, username, password_hash, full_name, contact_no, email, role, status "
                   + "FROM users WHERE status = ? ORDER BY user_id";
        return queryList(sql, "PENDING");
    }

    /** Changes a user's status from PENDING to APPROVED. Returns true if a row was updated. */
    public boolean approveUser(int userId) {
        String sql = "UPDATE users SET status = 'APPROVED' WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not approve user: " + e.getMessage(), e);
        }
    }

    /** Approves a pending account and writes a USER_APPROVED activity log entry. */
    public boolean approveUser(int userId, int adminId) {
        boolean ok = approveUser(userId);
        if (ok) {
            activity.logAction(adminId, "USER_APPROVED",
                    "Admin [" + adminId + "] approved account for User ID " + userId);
        }
        return ok;
    }

    /**
     * Updates a user's role and status (inputs are converted to upper case first).
     * Returns true if a row was updated.
     */
    public boolean updateUserRoleAndStatus(int userId, String newRole, String newStatus) {
        String sql = "UPDATE users SET role = ?, status = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newRole.toUpperCase());
            ps.setString(2, newStatus.toUpperCase());
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update user: " + e.getMessage(), e);
        }
    }

    /** Same update, plus a USER_UPDATED entry in the activity log for each field that changed. */
    public boolean updateUserRoleAndStatus(int userId, String newRole, String newStatus, int adminId) {
        User before = findById(userId).orElse(null);
        if (before == null) return false;
        String role = newRole.toUpperCase();
        String status = newStatus.toUpperCase();
        boolean ok = updateUserRoleAndStatus(userId, role, status);
        if (ok && !before.role().equals(role)) {
            activity.logAction(adminId, "USER_UPDATED",
                    "Admin [" + adminId + "] changed role of User " + userId + " to " + role);
        }
        if (ok && !before.status().equals(status)) {
            activity.logAction(adminId, "USER_UPDATED",
                    "Admin [" + adminId + "] changed status of User " + userId + " to " + status);
        }
        return ok;
    }

    public Optional<User> findById(int userId) {
        String sql = "SELECT user_id, username, password_hash, full_name, contact_no, email, role, status "
                   + "FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read user: " + e.getMessage(), e);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT user_id, username, password_hash, full_name, contact_no, email, role, status "
                   + "FROM users WHERE username = ?";
        List<User> result = queryList(sql, username);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    /** Inserts a new account and returns its generated user_id. */
    public int createUser(String username, String passwordHash, String fullName,
                          String contactNo, String email, String role, String status) {
        String sql = "INSERT INTO users (username, password_hash, full_name, contact_no, email, role, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, fullName);
            ps.setString(4, contactNo);
            ps.setString(5, email);
            ps.setString(6, role);
            ps.setString(7, status);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create user: " + e.getMessage(), e);
        }
    }

    // ---- helpers ---------------------------------------------------------------------------

    private List<User> queryList(String sql, String param) {
        List<User> users = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) users.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read users: " + e.getMessage(), e);
        }
        return users;
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), rs.getString("contact_no"), rs.getString("email"),
                rs.getString("role"), rs.getString("status"));
    }
}
