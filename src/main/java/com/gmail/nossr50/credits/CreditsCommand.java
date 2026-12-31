package com.gmail.nossr50.credits;

import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;
import com.gmail.nossr50.util.commands.CommandTarget;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.player.UserManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

final class CreditsCommand implements TabExecutor {
    // Classify rejected inputs only. Valid amounts always use the exact integer parser below.
    private static final Pattern NUMERIC_INPUT = Pattern.compile("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)");
    private final CreditSettings settings;
    private final CreditTasks tasks;

    CreditsCommand(CreditSettings settings, CreditTasks tasks) {
        this.settings = settings;
        this.tasks = tasks;
    }

    static boolean admin(CommandSender sender) {
        return sender.isOp() || sender instanceof ConsoleCommandSender || sender.hasPermission("mcmmo.admin");
    }

    static long amount(String text) {
        if (text.isEmpty() || text.length() > 19) return 0;
        for (int i = 0; i < text.length(); ++i) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') return 0;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String amountError(String rejected) {
        return NUMERIC_INPUT.matcher(rejected).matches() ? "NumberInteger" : "MustBeNumber";
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            CommandTarget self = CommandTarget.self(sender);
            if (self != null) request(sender, "self", self.player().getName(), self.player().getUniqueId(), 0);
            return true;
        }
        String verb = args[0].toLowerCase(Locale.ROOT);
        boolean staff = verb.equals("give") || verb.equals("take");
        boolean pay = verb.equals("pay");
        if (staff && !admin(sender)) {
            CommandMessages.noPermission(sender);
            return true;
        }
        if (!staff && !pay) {
            if (args.length != 1 || args[0].trim().isEmpty()) {
                usage(sender, "<player>");
                if (sender instanceof Player) {
                    usage(sender, admin(sender) ? "<pay,give,take>" : "pay", "<player>", "<amount>");
                } else if (admin(sender)) {
                    usage(sender, "<give,take>", "<player>", "<amount>");
                }
                return true;
            }
            verb = "view";
        } else if (args.length != 3 || args[1].trim().isEmpty() || args[2].trim().isEmpty()) {
            usage(sender, verb, "<player>", "<amount>");
            return true;
        }
        String name = args.length == 1 ? args[0] : args[1];
        long count = args.length == 3 ? amount(args[2]) : 0;
        // Reject an explicit self-payment before amount errors or a database lookup.
        // CreditStore still checks the account UUID when the transaction runs.
        if (pay && sender instanceof Player && sender.getName().equalsIgnoreCase(name)) {
            settings.send(sender, "CreditSelf", sender.getName(), count);
            return true;
        }
        if (pay && CommandTarget.self(sender) == null) return true;
        if (args.length == 3 && count <= 0) {
            settings.send(sender, amountError(args[2]), "", 0);
            return true;
        }
        if (DatabaseConversionTask.inProgress()) {
            String message = LocaleLoader.getUnprefixedString("Commands.Database.Processing");
            if (!message.isEmpty()) sender.sendMessage(message);
            return true;
        }
        Player target = MCMMO.p.getServer().getPlayerExact(name);
        if (target != null) {
            if (!visible(sender, target, name)) CommandMessages.playerNotFound(sender);
            else request(sender, verb, target.getName(), target.getUniqueId(), count);
        } else {
            offline(sender, verb, name, count);
        }
        return true;
    }

    private static boolean visible(CommandSender sender, Player target, String name) {
        return target.getName().equalsIgnoreCase(name) && !CommandUtils.hidden(sender, target, false)
                && UserManager.getPlayerIfLoaded(target) != null;
    }

    private void offline(CommandSender sender, String verb, String name, long count) {
        DatabaseManager profiles = MCMMO.getDatabaseManager();
        tasks.submit(sender, store -> {
            PlayerProfile profile = profiles.loadPlayerProfile(name, null, false);
            return () -> {
                if (sender instanceof Player && !((Player) sender).isOnline()) return;
                if (profiles != MCMMO.getDatabaseManager() || DatabaseConversionTask.inProgress()
                        || profile == null || !profile.isLoaded() || !name.equalsIgnoreCase(profile.getPlayerName())
                        || profile.getUniqueId() == null) {
                    CommandMessages.playerNotFound(sender);
                    return;
                }
                UUID id = profile.getUniqueId();
                Player now = MCMMO.p.getServer().getPlayerExact(name);
                Player owner = MCMMO.p.getServer().getPlayer(id);
                if (now != owner || (owner != null && !visible(sender, owner, name))) {
                    CommandMessages.playerNotFound(sender);
                    return;
                }
                if ((verb.equals("give") || verb.equals("take")) && !admin(sender)) {
                    CommandMessages.noPermission(sender);
                    return;
                }
                request(sender, verb, profile.getPlayerName(), id, count);
            };
        });
    }

    private void request(CommandSender sender, String verb, String name, UUID target, long count) {
        UUID payer = verb.equals("pay") ? ((Player) sender).getUniqueId() : null;
        tasks.submit(sender, store -> {
            String action;
            switch (verb) {
                case "pay": store.pay(payer, target, count); action = "Sent"; break;
                case "give": store.give(target, count); action = "Given"; break;
                case "take":
                    try {
                        store.take(target, count);
                    } catch (CreditStore.Rejected rejected) {
                        if (rejected.reason() != CreditStore.Reason.INSUFFICIENT) throw rejected;
                        return () -> reply(sender, "NoMoreCredits", name, count);
                    }
                    action = "Taken";
                    break;
                default:
                    long balance = store.balance(target);
                    return () -> reply(sender, verb.equals("self") ? "CreditsBalance" : "OthersBalance", name, balance);
            }
            return () -> {
                reply(sender, (count == 1 ? "Credit" : "Credits") + action, name, count);
                Player recipient = MCMMO.p.getServer().getPlayer(target);
                if (recipient != null) settings.send(recipient, verb.equals("take") ? "CreditsRemoved" : "CreditsAdded",
                        sender.getName(), count);
            };
        });
    }

    private void reply(CommandSender sender, String key, String player, long amount) {
        if (!(sender instanceof Player) || ((Player) sender).isOnline()) {
            settings.send(sender, key, player, amount);
        }
    }

    private static void usage(CommandSender sender, String... arguments) {
        String message = CommandMessages.usage("credits", arguments);
        if (!message.isEmpty()) sender.sendMessage(message);
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length < 1 || args.length > 2) return Collections.emptyList();
        List<String> options = CommandUtils.getOnlinePlayerNames(sender);
        if (args.length == 1) {
            if (sender instanceof Player) options.add("pay");
            if (admin(sender)) {
                options.add("give");
                options.add("take");
            }
        } else if (args[0].equalsIgnoreCase("pay")) {
            if (!(sender instanceof Player)) return Collections.emptyList();
            options.remove(sender.getName());
        } else if (!(admin(sender) && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("take")))) {
            return Collections.emptyList();
        }
        return StringUtil.copyPartialMatches(args[args.length - 1], options, new ArrayList<String>());
    }
}
