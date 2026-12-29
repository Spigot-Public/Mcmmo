package com.gmail.nossr50.database;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import com.gmail.nossr50.datatypes.player.PendingProfileSaves;

/** One snapshot per purge, including profiles with XP changes not yet committed. */
final class PurgeProtection {
    private final Set<String> names = new LinkedHashSet<>();
    private final Set<String> ids = new LinkedHashSet<>();

    static PurgeProtection snapshot() {
        PurgeProtection protectedUsers = new PurgeProtection();
        PendingProfileSaves.visitProtected(protectedUsers::add);
        return protectedUsers;
    }

    void add(String name, UUID uuid) {
        if (name != null && !name.isEmpty()) names.add(name.toLowerCase(Locale.ROOT));
        if (uuid != null) ids.add(uuid.toString());
    }

    boolean contains(String name, String id) {
        return names.contains(name.toLowerCase(Locale.ROOT)) || ids.contains(id.toLowerCase(Locale.ROOT));
    }

    String sqlExclusion() {
        StringBuilder condition = new StringBuilder();
        if (!names.isEmpty()) condition.append(" AND LOWER(u.user) NOT IN (").append(parameters(names.size())).append(')');
        if (!ids.isEmpty()) condition.append(" AND (u.uuid IS NULL OR LOWER(u.uuid) NOT IN (")
                .append(parameters(ids.size())).append("))");
        return condition.toString();
    }

    private static String parameters(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    void bind(PreparedStatement statement) throws SQLException {
        int index = 1;
        for (String name : names) statement.setString(index++, name);
        for (String id : ids) statement.setString(index++, id);
    }
}
