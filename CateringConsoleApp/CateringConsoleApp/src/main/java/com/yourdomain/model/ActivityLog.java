package com.yourdomain.model;

/** Row of the activity_logs table. */
public record ActivityLog(int logId, int userId, String actionType, String description, String timestamp) {
}
