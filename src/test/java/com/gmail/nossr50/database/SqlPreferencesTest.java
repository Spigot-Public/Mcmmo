package com.gmail.nossr50.database;

import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetMetaDataImpl;
import javax.sql.rowset.RowSetProvider;
import org.junit.Test;

import static org.junit.Assert.*;

public class SqlPreferencesTest {
    private final List<String> changes = new ArrayList<>();

    private CachedRowSet rows(String... columns) throws SQLException {
        RowSetMetaDataImpl metadata = new RowSetMetaDataImpl();
        metadata.setColumnCount(columns.length);
        for (int i = 0; i < columns.length; i++) {
            metadata.setColumnName(i + 1, columns[i]);
            metadata.setColumnType(i + 1, Types.TINYINT);
        }
        CachedRowSet rows = RowSetProvider.newFactory().createCachedRowSet();
        rows.setMetaData(metadata);
        return rows;
    }

    private Statement schema(String... columns) {
        return (Statement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { Statement.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "executeQuery":
                            assertEquals("SELECT * FROM `custom_huds` LIMIT 0", args[0]);
                            return rows(columns);
                        case "executeUpdate":
                            changes.add((String) args[0]);
                            return 0;
                        default: throw new AssertionError(method);
                    }
                });
    }

    @Test public void upgradesMissingColumnsOnlyAndNeverRewritesExistingChoices() throws Exception {
        SQLDatabaseManager.ensurePreferenceColumns(schema("user_id", "scoreboardtips"), "custom_");
        SQLDatabaseManager.ensurePreferenceColumns(schema("user_id", "mcnotify"), "custom_");
        SQLDatabaseManager.ensurePreferenceColumns(schema("user_id", "mcability"), "custom_");
        SQLDatabaseManager.ensurePreferenceColumns(schema("user_id", "MCNOTIFY", "MCABILITY"), "custom_");

        String alter = "ALTER TABLE `custom_huds` ADD (";
        String notify = "`mcnotify` TINYINT NULL DEFAULT NULL";
        String ability = "`mcability` TINYINT NULL DEFAULT NULL";
        assertEquals(3, changes.size());
        assertEquals(alter + notify + ", " + ability + ")", changes.get(0));
        assertEquals(alter + ability + ")", changes.get(1));
        assertEquals(alter + notify + ")", changes.get(2));
    }

    @Test public void nullAndExplicitChoicesRemainIndependentOnRoundTrip() throws Exception {
        Boolean[] choices = {null, false, true};
        for (Boolean notifications : choices) {
            for (Boolean abilities : choices) {
                try (CachedRowSet values = rows("mcnotify", "mcability")) {
                    values.moveToInsertRow();
                    PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                            new Class<?>[] { PreparedStatement.class }, (proxy, method, args) -> {
                                int column = (Integer) args[0] - 2;
                                switch (method.getName()) {
                                    case "setNull":
                                        assertEquals(Types.TINYINT, args[1]);
                                        values.updateNull(column);
                                        return null;
                                    case "setInt":
                                        values.updateInt(column, (Integer) args[1]);
                                        return null;
                                    default: throw new AssertionError(method);
                                }
                            });
                    SQLDatabaseManager.bindPreference(statement, 3, notifications);
                    SQLDatabaseManager.bindPreference(statement, 4, abilities);
                    values.insertRow();
                    values.moveToCurrentRow();
                    values.beforeFirst();
                    assertTrue(values.next());
                    assertEquals(notifications, SQLDatabaseManager.readPreference(values, "mcnotify"));
                    assertEquals(abilities, SQLDatabaseManager.readPreference(values, "mcability"));
                }
            }
        }
    }
}
