package com.gmail.nossr50.database;

/**
 * Reuse the retired HUD field to keep the 43-column account format.
 * Only tagged values are preferences. The two positions are /mcnotify and
 * /mcability, respectively, with '-' for players who still follow the default.
 */
final class FlatfilePreferences {
    static final int COLUMN = 33;
    private static final String PREFIX = "prefs=";
    private static final FlatfilePreferences DEFAULTS = new FlatfilePreferences(null, null);

    final Boolean notifications;
    final Boolean abilities;

    private FlatfilePreferences(Boolean notifications, Boolean abilities) {
        this.notifications = notifications;
        this.abilities = abilities;
    }

    static String encode(Boolean notifications, Boolean abilities) {
        if (notifications == null && abilities == null) return "";
        return PREFIX + encodeFlag(notifications) + encodeFlag(abilities);
    }

    private static char encodeFlag(Boolean value) {
        return value == null ? '-' : value ? '1' : '0';
    }

    static FlatfilePreferences decode(String value) {
        if (!value.startsWith(PREFIX)) return DEFAULTS;
        if (value.length() != PREFIX.length() + 2) throw new IllegalArgumentException("Invalid preference length");
        return new FlatfilePreferences(decodeFlag(value.charAt(PREFIX.length())), decodeFlag(value.charAt(PREFIX.length() + 1)));
    }

    private static Boolean decodeFlag(char flag) {
        switch (flag) {
            case '-': return null;
            case '0': return false;
            case '1': return true;
            default: throw new IllegalArgumentException("Invalid preference value");
        }
    }
}
