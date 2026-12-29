package com.gmail.nossr50.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** Name lookups are read-only. UUID lookups may match a single pre-UUID record by name. */
final class SqlAccounts {
    private final String users;
    private final String rankedAccounts;

    SqlAccounts(String prefix) {
        users = prefix + "users";
        rankedAccounts = users + " u JOIN " + prefix + "skills s ON s.user_id = u.id";
    }

    int find(Connection connection, String name, UUID uuid) throws SQLException {
        return find(connection, name, uuid, false);
    }

    /** A name reused by multiple UUIDs has no unambiguous public rank. */
    int rankTarget(Connection connection, String name) throws SQLException {
        return find(connection, name, null, true);
    }

    private int find(Connection connection, String name, UUID uuid, boolean ranking) throws SQLException {
        if (uuid == null && !UserRecords.validName(name)) return -1;
        String predicate = uuid == null ? "user = ?" : "uuid = ? OR (uuid IS NULL AND user = ?)";
        try (PreparedStatement query = connection.prepareStatement("SELECT id FROM " + users + " WHERE " + predicate + " LIMIT 2")) {
            int index = 1;
            if (uuid != null) query.setString(index++, uuid.toString());
            query.setString(index, name);
            try (ResultSet rows = query.executeQuery()) {
                if (!rows.next()) return -1;
                int id = rows.getInt(1);
                if (rows.next()) {
                    if (ranking) return -1;
                    throw new SQLException("Ambiguous MCMMO account for " + name);
                }
                return id;
            }
        }
    }

    /** The expression is an internal skill column or the sum of enabled skill columns.
     * Count higher scores plus alphabetical ties through the requested account, including itself. */
    int rank(Connection connection, int userId, String expression) throws SQLException {
        if (userId < 0 || expression.isEmpty()) return 0;
        String sql = "SELECT COUNT(*) FROM " + rankedAccounts
                + " CROSS JOIN (SELECT u.user AS target_name, " + expression + " AS target_score FROM "
                + rankedAccounts + " WHERE u.id = ?) target"
                + " WHERE target.target_score > 0 AND (" + expression + " > target.target_score"
                + " OR (" + expression + " = target.target_score AND u.user <= target.target_name))";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, userId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        }
    }

    void bindLogin(Connection connection, int id, String name, UUID uuid) throws SQLException {
        // Only a real UUID login can claim a legacy record or persist a rename.
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE " + users + " SET user = ?, uuid = ? WHERE id = ? AND (uuid IS NULL OR uuid = ?)")) {
            update.setString(1, name);
            update.setString(2, uuid.toString());
            update.setInt(3, id);
            update.setString(4, uuid.toString());
            if (update.executeUpdate() != 1) throw new SQLException("MCMMO account changed during login");
        }
    }

    interface Write {
        boolean execute() throws SQLException;
    }

    /** Commit the profile, XP, cooldowns and display data together on transactional storage. */
    static boolean transaction(Connection connection, Write write) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        if (autoCommit) connection.setAutoCommit(false);
        boolean complete = false;
        try {
            if (!write.execute()) return false;
            connection.commit();
            complete = true;
            return true;
        } finally {
            if (!complete) connection.rollback();
            if (autoCommit) connection.setAutoCommit(true);
        }
    }
}
