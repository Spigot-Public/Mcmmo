package com.gmail.nossr50.database;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.Test;

import static org.junit.Assert.*;

public class SqlAccountsTest {
    private final SqlAccounts accounts = new SqlAccounts("mc_");
    private final List<String> events = new ArrayList<>();
    private final Map<Integer, Object> bindings = new HashMap<>();
    private String sql;
    private int updates = 1;

    private Connection connection(int... ids) {
        int[] cursor = {-1};
        ResultSet rows = (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "next": return ++cursor[0] < ids.length;
                        case "getInt": return ids[cursor[0]];
                        case "close": return null;
                        default: throw new AssertionError(method);
                    }
                });
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setInt":
                        case "setString": bindings.put((Integer) args[0], args[1]); return null;
                        case "executeQuery": return rows;
                        case "executeUpdate": return updates;
                        case "close": return null;
                        default: throw new AssertionError(method);
                    }
                });
        return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getAutoCommit": return true;
                        case "setAutoCommit": events.add("auto " + args[0]); return null;
                        case "commit":
                        case "rollback": events.add(method.getName()); return null;
                        case "prepareStatement": sql = (String) args[0]; bindings.clear(); return statement;
                        default: throw new AssertionError(method);
                    }
                });
    }

    @Test public void lookupByNameIncludesUuidAccountsAndDoesNotRebindThem() throws Exception {
        assertEquals(15, accounts.find(connection(15), "Example", null));
        assertEquals("SELECT id FROM mc_users WHERE user = ? LIMIT 2", sql);
        assertEquals("Example", bindings.get(1));
        assertEquals(-1, accounts.find(connection(), "Missing", null));
    }

    @Test public void uuidLookupCannotMatchAnotherUuidAndNeverReusesADeletedId() throws Exception {
        UUID uuid = UUID.randomUUID();
        assertEquals(3, accounts.find(connection(3), "Example", uuid));
        assertTrue(sql.contains("uuid = ? OR (uuid IS NULL AND user = ?)"));
        assertEquals(uuid.toString(), bindings.get(1));
        assertEquals("Example", bindings.get(2));
        assertEquals(-1, accounts.find(connection(), "Example", uuid));
        assertEquals(7, accounts.find(connection(7), "Example", uuid));
    }

    @Test public void ambiguousOrMissingRankTargetIsUnrankedWithoutMutation() throws Exception {
        assertEquals(-1, accounts.rankTarget(connection(3, 4), "Reused"));
        assertEquals("SELECT id FROM mc_users WHERE user = ? LIMIT 2", sql);
        assertEquals("Reused", bindings.get(1));
        assertEquals(-1, accounts.rankTarget(connection(), "Missing"));
        assertEquals(0, accounts.rank(connection(), -1, "mining"));
    }

    @Test public void skillAndOverallTiesUseOnlyTheResolvedAccountId() throws Exception {
        String name = "Example'Name";
        int id = accounts.rankTarget(connection(7), name);
        assertEquals(7, id);
        assertEquals(name, bindings.get(1));
        assertFalse(sql.contains(name));
        for (String expression : Arrays.asList("mining", "mining+excavation")) {
            assertEquals(3, accounts.rank(connection(3), id, expression));
            assertTrue(sql.contains("WHERE u.id = ?"));
            assertTrue(sql.contains(expression + " = target.target_score AND u.user <= target.target_name"));
            assertTrue(sql.contains("target.target_score > 0"));
            assertFalse(sql.contains(name));
            assertEquals(7, bindings.get(1));
            assertEquals(0, accounts.rank(connection(0), id, expression));
        }
    }

    @Test(expected = SQLException.class) public void ambiguousRecycledNameCannotBeDeletedOrModified() throws Exception {
        accounts.find(connection(1, 2), "Example", null);
    }

    @Test(expected = SQLException.class) public void rejectConcurrentAccountReassignment() throws Exception {
        updates = 0;
        accounts.bindLogin(connection(), 3, "Example", UUID.randomUUID());
    }

    @Test public void allProfileComponentsMustSucceedForCommit() throws Exception {
        assertTrue(SqlAccounts.transaction(connection(), () -> true));
        assertEquals(Arrays.asList("auto false", "commit", "auto true"), events);
        events.clear();
        assertFalse(SqlAccounts.transaction(connection(), () -> false));
        assertEquals(Arrays.asList("auto false", "rollback", "auto true"), events);
        events.clear();
        try {
            SqlAccounts.transaction(connection(), () -> { throw new SQLException("simulated failure"); });
            fail("Expected failure");
        } catch (SQLException error) {
            assertEquals("simulated failure", error.getMessage());
        }
        assertEquals(Arrays.asList("auto false", "rollback", "auto true"), events);
    }
}
