package com.yourdomain.dao;

import com.yourdomain.model.ActivityLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Activity logging / audit trail. All SQL uses parameterized PreparedStatements. */
public class ActivityLogDao {
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Records one action performed by a user. */
    public void logAction(int userId, String actionType, String description) {
        String sql = "INSERT INTO activity_logs (user_id, action_type, description, timestamp) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, actionType);
            ps.setString(3, description);
            ps.setString(4, LocalDateTime.now().format(TS));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not write activity log: " + e.getMessage(), e);
        }
    }

    /** All logs, newest first. */
    public List<ActivityLog> getAllLogs() {
        String sql = "SELECT id, user_id, action_type, description, timestamp "
                   + "FROM activity_logs ORDER BY timestamp DESC, id DESC";
        return query(sql, null);
    }

    /** Logs for one user, newest first. */
    public List<ActivityLog> getLogsByUserId(int userId) {
        String sql = "SELECT id, user_id, action_type, description, timestamp "
                   + "FROM activity_logs WHERE user_id = ? ORDER BY timestamp DESC, id DESC";
        return query(sql, userId);
    }

    /** Deletes every log entry; returns how many rows were removed. */
    public int clearLogs() {
        String sql = "DELETE FROM activity_logs";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not clear logs: " + e.getMessage(), e);
        }
    }

    private List<ActivityLog> query(String sql, Integer userId) {
        List<ActivityLog> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ActivityLog(rs.getInt(1), rs.getInt(2), rs.getString(3),
                            rs.getString(4), rs.getString(5)));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read activity logs: " + e.getMessage(), e);
        }
        return list;
    }
}
