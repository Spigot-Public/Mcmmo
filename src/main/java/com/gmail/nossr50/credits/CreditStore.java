package com.gmail.nossr50.credits;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Local UUID balances. All disk access belongs on the credits worker. */
public final class CreditStore implements AutoCloseable {
    public enum Reason { INVALID_AMOUNT, SELF, INSUFFICIENT, OVERFLOW, PENDING, ALREADY_UNLOCKED }

    public static final class Rejected extends Exception {
        private static final long serialVersionUID = 1L;
        private final Reason reason;

        private Rejected(Reason reason) {
            super(reason.name());
            this.reason = reason;
        }

        public Reason reason() {
            return reason;
        }
    }

    private final Connection db;
    // Only the serial credit worker consumes these snapshots. Never publish a partial transfer.
    private Map<UUID, Long> writes;
    private Map<UUID, Long> committed;

    synchronized Map<UUID, Long> drainBalances() {
        if (committed == null) return Collections.emptyMap();
        Map<UUID, Long> result = committed;
        committed = null;
        return result;
    }

    public CreditStore(Path file) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver is unavailable", e);
        }
        db = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (Statement sql = db.createStatement()) {
            sql.execute("PRAGMA busy_timeout = 3000");
            sql.execute("PRAGMA synchronous = FULL");
            sql.execute("CREATE TABLE IF NOT EXISTS credit_balances ("
                    + "uuid TEXT NOT NULL PRIMARY KEY, balance INTEGER NOT NULL CHECK(balance >= 0))");
            sql.execute("CREATE TABLE IF NOT EXISTS credit_redemptions ("
                    + "uuid TEXT NOT NULL PRIMARY KEY, skill TEXT NOT NULL, "
                    + "level_before INTEGER NOT NULL CHECK(level_before >= 0), amount INTEGER NOT NULL CHECK(amount > 0))");
            sql.execute("CREATE TABLE IF NOT EXISTS credit_vouchers ("
                    + "voucher TEXT NOT NULL PRIMARY KEY, uuid TEXT NOT NULL, amount INTEGER NOT NULL CHECK(amount > 0))");
            sql.execute("CREATE TABLE IF NOT EXISTS skill_purchases ("
                    + "uuid TEXT NOT NULL, skill TEXT NOT NULL, price INTEGER NOT NULL CHECK(price > 0), "
                    + "paid INTEGER NOT NULL CHECK(paid IN (0, 1)), PRIMARY KEY (uuid, skill))");
        } catch (SQLException | RuntimeException failure) {
            discard(failure);
            throw failure;
        }
    }

    synchronized void stopWaitingForLocks() throws SQLException {
        try (Statement sql = db.createStatement()) {
            // Spigot 1.8.8's SQLite driver predates the busy_timeout pragma.
            sql.setQueryTimeout(0);
            sql.execute("PRAGMA busy_timeout = 0");
        }
    }

    private void ensureOpen() throws SQLException {
        if (db.isClosed()) throw new SQLException("Credit store is closed");
    }

    public synchronized long balance(UUID account) throws SQLException {
        ensureOpen();
        try (PreparedStatement read = db.prepareStatement(
                "SELECT balance, typeof(balance) FROM credit_balances WHERE uuid = ?")) {
            read.setString(1, account.toString());
            try (ResultSet rows = read.executeQuery()) {
                if (!rows.next()) return 0;
                long balance = rows.getLong(1);
                if (balance < 0 || !"integer".equals(rows.getString(2))) {
                    throw new SQLException("Invalid stored credit balance for " + account);
                }
                return balance;
            }
        }
    }

    public void give(UUID target, long amount) throws SQLException, Rejected {
        transfer(null, Objects.requireNonNull(target), amount);
    }

    public void take(UUID target, long amount) throws SQLException, Rejected {
        transfer(Objects.requireNonNull(target), null, amount);
    }

    public void pay(UUID from, UUID to, long amount) throws SQLException, Rejected {
        transfer(Objects.requireNonNull(from), Objects.requireNonNull(to), amount);
    }

    // A missing endpoint is an administrative grant or deduction.
    private void transfer(UUID from, UUID to, long amount) throws SQLException, Rejected {
        if (amount <= 0) throw new Rejected(Reason.INVALID_AMOUNT);
        if (from != null && from.equals(to)) throw new Rejected(Reason.SELF);
        this.<Rejected>transaction(() -> {
            if (from != null) debit(from, amount);
            if (to != null) credit(to, amount);
            return true;
        });
    }

    /** Claim a voucher and grant the reward in a single commit, even across restarts. */
    public boolean awardHead(UUID player, int amount, UUID voucher) throws SQLException, Rejected {
        if (amount <= 0) throw new Rejected(Reason.INVALID_AMOUNT);
        return this.<Rejected>transaction(() -> {
            try (PreparedStatement query = db.prepareStatement("SELECT 1 FROM credit_vouchers WHERE voucher = ?")) {
                query.setString(1, voucher.toString());
                try (ResultSet rows = query.executeQuery()) {
                    if (rows.next()) return false;
                }
            }
            try (PreparedStatement claim = db.prepareStatement(
                    "INSERT INTO credit_vouchers (voucher, uuid, amount) VALUES (?, ?, ?)")) {
                claim.setString(1, voucher.toString());
                claim.setString(2, player.toString());
                claim.setInt(3, amount);
                if (claim.executeUpdate() != 1) throw new SQLException("Could not claim voucher " + voucher);
            }
            credit(player, amount);
            return true;
        });
    }

    private void credit(UUID player, long amount) throws SQLException, Rejected {
        long current = balance(player);
        // Leave room to restore an in-flight redemption if applying levels fails.
        if (amount > Long.MAX_VALUE - current - held(player)) throw new Rejected(Reason.OVERFLOW);
        write(player, current + amount);
    }

    private void debit(UUID player, long amount) throws SQLException, Rejected {
        long current = balance(player);
        if (current < amount) throw new Rejected(Reason.INSUFFICIENT);
        write(player, current - amount);
    }

    /** Hold credits durably before the skill profile is changed on the server thread. */
    public void reserve(UUID player, String skill, int before, int amount) throws SQLException, Rejected {
        if (before < 0 || amount <= 0) throw new Rejected(Reason.INVALID_AMOUNT);
        if (before > Integer.MAX_VALUE - amount) throw new Rejected(Reason.OVERFLOW);
        String name = skillName(skill);
        this.<Rejected>transaction(() -> {
            if (held(player) != 0) throw new Rejected(Reason.PENDING);
            debit(player, amount);
            try (PreparedStatement insert = db.prepareStatement(
                    "INSERT INTO credit_redemptions (uuid, skill, level_before, amount) VALUES (?, ?, ?, ?)")) {
                insert.setString(1, player.toString());
                insert.setString(2, name);
                insert.setInt(3, before);
                insert.setInt(4, amount);
                if (insert.executeUpdate() != 1) throw new SQLException("Could not reserve credits for " + player);
            }
            return true;
        });
    }

    /** Resolve only known outcomes. Uncertain operations stay visible to staff after restart. */
    public void finish(UUID player, boolean applied) throws SQLException {
        transaction(() -> {
            long amount = held(player);
            if (amount == 0) return false;
            if (!applied) {
                long current = balance(player);
                if (current > Long.MAX_VALUE - amount) throw new SQLException("Credit refund overflow for " + player);
                write(player, current + amount);
            }
            try (PreparedStatement clear = db.prepareStatement("DELETE FROM credit_redemptions WHERE uuid = ?")) {
                clear.setString(1, player.toString());
                if (clear.executeUpdate() != 1) throw new SQLException("Could not release credits for " + player);
            }
            return true;
        });
    }

    private long held(UUID player) throws SQLException {
        try (PreparedStatement read = db.prepareStatement(
                "SELECT amount, typeof(amount) FROM credit_redemptions WHERE uuid = ?")) {
            read.setString(1, player.toString());
            try (ResultSet rows = read.executeQuery()) {
                if (!rows.next()) return 0;
                long amount = rows.getLong(1);
                if (amount < 1 || amount > Integer.MAX_VALUE || !"integer".equals(rows.getString(2))) {
                    throw new SQLException("Invalid credit reservation for " + player);
                }
                return amount;
            }
        }
    }

    /** Purchased skills belong to this player regardless of their current rank. */
    public synchronized Set<String> unlocked(UUID player) throws SQLException {
        ensureOpen();
        Set<String> skills = new HashSet<>();
        try (PreparedStatement read = db.prepareStatement("SELECT skill FROM skill_purchases WHERE uuid = ? AND paid = 1")) {
            read.setString(1, player.toString());
            try (ResultSet rows = read.executeQuery()) {
                while (rows.next()) skills.add(skillName(rows.getString(1)));
            }
        }
        return skills;
    }

    /** Record the exact Vault price before withdrawing money. This never changes credits. */
    public void reserveUnlock(UUID player, String skill, long price) throws SQLException, Rejected {
        if (price <= 0) throw new Rejected(Reason.INVALID_AMOUNT);
        String name = skillName(skill);
        this.<Rejected>transaction(() -> {
            try (PreparedStatement query = db.prepareStatement("SELECT paid FROM skill_purchases WHERE uuid = ? AND skill = ?")) {
                query.setString(1, player.toString());
                query.setString(2, name);
                try (ResultSet rows = query.executeQuery()) {
                    if (rows.next()) throw new Rejected(rows.getInt(1) == 1 ? Reason.ALREADY_UNLOCKED : Reason.PENDING);
                }
            }
            try (PreparedStatement insert = db.prepareStatement(
                    "INSERT INTO skill_purchases (uuid, skill, price, paid) VALUES (?, ?, ?, 0)")) {
                insert.setString(1, player.toString());
                insert.setString(2, name);
                insert.setLong(3, price);
                if (insert.executeUpdate() != 1) throw new SQLException("Could not reserve " + name + " for " + player);
            }
            return true;
        });
    }

    /** Conflicting or repeated callbacks cannot remove a paid skill or create an unreserved one. */
    public void finishUnlock(UUID player, String skill, boolean paid) throws SQLException {
        String name = skillName(skill);
        transaction(() -> {
            String action = paid ? "UPDATE skill_purchases SET paid = 1" : "DELETE FROM skill_purchases";
            String pending = " WHERE uuid = ? AND skill = ? AND paid = 0";
            try (PreparedStatement settle = db.prepareStatement(action + pending)) {
                settle.setString(1, player.toString());
                settle.setString(2, name);
                if (settle.executeUpdate() == 1) return true;
            }
            // Distinguish an ignored write from an already settled callback.
            try (PreparedStatement verify = db.prepareStatement("SELECT 1 FROM skill_purchases" + pending)) {
                verify.setString(1, player.toString());
                verify.setString(2, name);
                try (ResultSet rows = verify.executeQuery()) {
                    if (rows.next()) throw new SQLException("Could not resolve " + name + " for " + player);
                }
            }
            return false;
        });
    }

    public synchronized List<String> pending() throws SQLException {
        ensureOpen();
        List<String> holds = new ArrayList<>();
        try (Statement sql = db.createStatement();
             ResultSet rows = sql.executeQuery("SELECT uuid, skill, level_before, amount FROM credit_redemptions ORDER BY uuid")) {
            while (rows.next()) {
                holds.add("uuid=" + rows.getString(1) + ", skill=" + rows.getString(2)
                        + ", level_before=" + rows.getInt(3) + ", amount=" + rows.getInt(4));
            }
        }
        try (Statement sql = db.createStatement();
             ResultSet rows = sql.executeQuery("SELECT uuid, skill, price FROM skill_purchases WHERE paid = 0 ORDER BY uuid, skill")) {
            while (rows.next()) {
                holds.add("Vault unlock uuid=" + rows.getString(1) + ", skill=" + rows.getString(2)
                        + ", price=" + rows.getLong(3));
            }
        }
        return holds;
    }

    private static String skillName(String skill) {
        if (skill == null || skill.trim().isEmpty()) throw new IllegalArgumentException("Missing skill");
        return skill.trim().toUpperCase(Locale.ROOT);
    }

    private interface Change<E extends Exception> {
        boolean run() throws SQLException, E;
    }

    // Reserve the write lock before reading balances. Never replay a failed transaction.
    private synchronized <E extends Exception> boolean transaction(Change<E> change) throws SQLException, E {
        ensureOpen();
        try (Statement sql = db.createStatement()) {
            sql.execute("BEGIN IMMEDIATE");
            boolean changed;
            try {
                changed = change.run();
                sql.execute("COMMIT");
            } catch (Exception | Error failure) {
                writes = null;
                try {
                    sql.execute("ROLLBACK");
                } catch (SQLException rollback) {
                    failure.addSuppressed(rollback);
                    discard(failure);
                }
                throw failure;
            }
            if (writes != null) {
                if (committed == null) committed = writes;
                else committed.putAll(writes);
                writes = null;
            }
            return changed;
        }
    }

    private void write(UUID account, long value) throws SQLException {
        // The SQLite bundled with legacy Spigot predates ON CONFLICT DO UPDATE.
        try (PreparedStatement update = db.prepareStatement(
                "INSERT OR REPLACE INTO credit_balances (uuid, balance) VALUES (?, ?)")) {
            update.setString(1, account.toString());
            update.setLong(2, value);
            if (update.executeUpdate() != 1) throw new SQLException("Could not save credits for " + account);
            if (writes == null) writes = new HashMap<>(4);
            writes.put(account, value);
        }
    }

    private void discard(Throwable failure) {
        try {
            close();
        } catch (SQLException closing) {
            failure.addSuppressed(closing);
        }
    }

    @Override public synchronized void close() throws SQLException {
        db.close();
    }
}
