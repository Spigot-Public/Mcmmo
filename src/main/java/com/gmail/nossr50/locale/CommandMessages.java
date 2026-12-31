package com.gmail.nossr50.locale;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;

/** The single source for player lookup failures, command denials and Bukkit usage strings. */
public final class CommandMessages {
    private static final Pattern ARGUMENT = Pattern.compile("\\[([^\\[\\]]+)\\]|<([^<>]+)>");
    private static final Pattern SEPARATOR = Pattern.compile("\\s*[,|]\\s*");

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
        return template.replace("%usage%", syntaxText(syntax.toString()));
    }

    // Only the command is lowercased. The message around %usage% keeps its colors and case.
    private static String syntaxText(String syntax) {
        String lower = syntax.toLowerCase(Locale.ROOT).replace('[', '<').replace(']', '>');
        return SEPARATOR.matcher(lower).replaceAll(",").replace("< ", "<").replace(" >", ">");
    }

    // Some translated help rows mix command arguments with ordinary prose.
    static String defaultSyntax(String key, String text) {
        if (key.startsWith("Commands.Usage.")) return syntaxText(text);
        switch (key) {
            case "Commands.Help.Reset":
            case "Commands.mmoedit":
            case "Commands.Scoreboard.Help.3":
            case "Guides.Available":
                Matcher arguments = ARGUMENT.matcher(text);
                StringBuffer formatted = new StringBuffer();
                while (arguments.find()) {
                    arguments.appendReplacement(formatted, Matcher.quoteReplacement(syntaxText(arguments.group())));
                }
                return arguments.appendTail(formatted).toString();
            default:
                return text;
        }
    }
}
