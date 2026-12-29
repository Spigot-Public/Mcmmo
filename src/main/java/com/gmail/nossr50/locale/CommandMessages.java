package com.gmail.nossr50.locale;

import org.bukkit.command.CommandSender;

/** The single source for player lookup failures, command denials and Bukkit usage strings. */
public final class CommandMessages {
    private CommandMessages() {}

    public static void inGameOnly(CommandSender sender) {
        send(sender, LocaleLoader.getString("MCMMO.InGameOnly"));
    }

    public static void playerNotFound(CommandSender sender) {
        send(sender, LocaleLoader.getString("MCMMO.PlayerNotFound"));
    }

    public static String permissionMessage() {
        return LocaleLoader.getString("MCMMO.NoPermission");
    }

    public static void noPermission(CommandSender sender) {
        send(sender, permissionMessage());
    }

    static void send(CommandSender sender, String text) {
        if (!text.trim().isEmpty()) sender.sendMessage(text);
    }

    /** Argument labels are localized separately. Never interpret command names as format strings. */
    public static String usage(String commandName, String... arguments) {
        return formatUsage(LocaleLoader.getString("MCMMO.IncorrectUsage"), commandName, arguments);
    }

    static String formatUsage(String template, String commandName, String... arguments) {
        if (template.trim().isEmpty()) return "";
        StringBuilder syntax = new StringBuilder("/");
        syntax.append(commandName.startsWith("/") ? commandName.substring(1) : commandName);
        for (String argument : arguments) {
            if (argument != null && !argument.trim().isEmpty()) syntax.append(' ').append(argument.trim());
        }
        return template.replace("%usage%", syntax.toString());
    }
}
