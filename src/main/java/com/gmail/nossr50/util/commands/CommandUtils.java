package com.gmail.nossr50.util.commands;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.StringUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillUtils;

import com.google.common.collect.ImmutableList;

public final class CommandUtils {
    public static final List<String> TRUE_FALSE_OPTIONS = ImmutableList.of("on", "off", "true", "false", "enabled", "disabled");
    public static final List<String> RESET_OPTIONS = ImmutableList.of("clear", "reset");

    private CommandUtils() {}

    /** Match Bukkit's command denial for permission checks inside an executor. */
    public static void noPermission(CommandSender sender) {
        CommandMessages.noPermission(sender);
    }

    public static boolean isChildSkill(CommandSender sender, SkillType skill) {
        if (skill == null || !skill.isChildSkill()) {
            return false;
        }

        sender.sendMessage(LocaleLoader.getString("Commands.ChildSkillUnsupported"));
        return true;
    }

    public static boolean inspectOffline(CommandSender sender, PlayerProfile profile, boolean hasPermission) {
        if (!hasPermission) {
            noPermission(sender);
            return true;
        }
        return unloadedProfile(sender, profile);
    }

    public static boolean tooFar(CommandSender sender, Player target, boolean hasPermission) {
        if (!hasPermission && sender instanceof Player && !Misc.isNear(((Player) sender).getLocation(), target.getLocation(), Config.getInstance().getInspectDistance())) {
            noPermission(sender);
            return true;
        }

        return false;
    }

    public static boolean hidden(CommandSender sender, Player target, boolean hasPermission) {
        return sender instanceof Player && !((Player) sender).canSee(target) && !hasPermission;
    }

    public static boolean noConsoleUsage(CommandSender sender) {
        if (sender instanceof Player) {
            return false;
        }

        CommandMessages.inGameOnly(sender);
        return true;
    }

    public static boolean isOffline(CommandSender sender, OfflinePlayer player) {
        if (player != null && player.isOnline()) return false;
        CommandMessages.playerNotFound(sender);
        return true;
    }

    /** Validate an online target without creating a temporary profile for missing users. */
    public static boolean checkPlayerExistence(CommandSender sender, String playerName, McMMOPlayer target) {
        if (target != null && target.getPlayer() != null && target.getPlayer().isOnline()
                && !hidden(sender, target.getPlayer(), false)
                && target.getProfile() != null && target.getProfile().isLoaded()) {
            return true;
        }
        CommandMessages.playerNotFound(sender);
        return false;
    }

    public static boolean unloadedProfile(CommandSender sender, PlayerProfile profile) {
        return !isLoaded(sender, profile);
    }

    public static boolean hasPlayerDataKey(CommandSender sender) {
        return sender instanceof Player && loadedPlayer(sender, (Player) sender) != null;
    }

    public static McMMOPlayer loadedPlayer(CommandSender sender, Player player) {
        McMMOPlayer user = player == null ? null : UserManager.getPlayerIfLoaded(player);
        return isLoaded(sender, user == null ? null : user.getProfile()) ? user : null;
    }

    public static boolean isLoaded(CommandSender sender, PlayerProfile profile) {
        if (profile != null && profile.isLoaded()) return true;
        CommandMessages.playerNotFound(sender);
        return false;
    }

    public static boolean isInvalidInteger(CommandSender sender, String value) {
        if (StringUtils.isInt(value)) {
            return false;
        }

        sender.sendMessage(LocaleLoader.getString("Commands.InvalidInteger"));
        return true;
    }

    public static boolean isInvalidDouble(CommandSender sender, String value) {
        if (StringUtils.isDouble(value) && Double.isFinite(Double.parseDouble(value))) {
            return false;
        }

        sender.sendMessage(LocaleLoader.getString("Commands.InvalidPercentage"));
        return true;
    }

    public static boolean isInvalidSkill(CommandSender sender, String skillName) {
        if (SkillUtils.isSkill(skillName)) {
            return false;
        }

        sender.sendMessage(LocaleLoader.getString("Commands.Skill.Invalid"));
        return true;
    }

    public static boolean shouldEnableToggle(String arg) {
        return arg.equalsIgnoreCase("on") || arg.equalsIgnoreCase("true") || arg.equalsIgnoreCase("enabled");
    }

    public static boolean shouldDisableToggle(String arg) {
        return arg.equalsIgnoreCase("off") || arg.equalsIgnoreCase("false") || arg.equalsIgnoreCase("disabled");
    }

    /**
     * Print out details on Gathering skills. Only for online players.
     *
     * @param inspect The player to retrieve stats for
     * @param display The sender to display stats to
     */
    public static void printGatheringSkills(Player inspect, CommandSender display) {
        printGroupedSkillData(inspect, display, LocaleLoader.getString("Stats.Header.Gathering"), SkillType.GATHERING_SKILLS);
    }

    public static void printGatheringSkills(Player player) {
        printGatheringSkills(player, player);
    }

    /**
     * Print out details on Combat skills. Only for online players.
     *
     * @param inspect The player to retrieve stats for
     * @param display The sender to display stats to
     */
    public static void printCombatSkills(Player inspect, CommandSender display) {
        printGroupedSkillData(inspect, display, LocaleLoader.getString("Stats.Header.Combat"), SkillType.COMBAT_SKILLS);
    }

    public static void printCombatSkills(Player player) {
        printCombatSkills(player, player);
    }

    /**
     * Print out details on Misc skills. Only for online players.
     *
     * @param inspect The player to retrieve stats for
     * @param display The sender to display stats to
     */
    public static void printMiscSkills(Player inspect, CommandSender display) {
        printGroupedSkillData(inspect, display, LocaleLoader.getString("Stats.Header.Misc"), SkillType.MISC_SKILLS);
    }

    public static void printMiscSkills(Player player) {
        printMiscSkills(player, player);
    }

    public static String displaySkill(PlayerProfile profile, SkillType skill) {
        if (skill.isChildSkill()) {
            return LocaleLoader.getString("Skills.ChildStats", LocaleLoader.getString(StringUtils.getCapitalized(skill.toString()) + ".Listener") + " ", profile.getSkillLevel(skill));
        }

        return LocaleLoader.getString("Skills.Stats", LocaleLoader.getString(StringUtils.getCapitalized(skill.toString()) + ".Listener") + " ", profile.getSkillLevel(skill), profile.getSkillXpLevel(skill), profile.getXpToLevel(skill));
    }

    private static void printGroupedSkillData(Player inspect, CommandSender display, String header, List<SkillType> skillGroup) {
        PlayerProfile profile = UserManager.getPlayer(inspect).getProfile();

        List<String> displayData = new ArrayList<String>();
        displayData.add(header);

        for (SkillType skill : skillGroup) {
            if (skill.getPermissions(inspect)) {
                displayData.add(displaySkill(profile, skill));
            }
        }

        int size = displayData.size();

        if (size > 1) {
            display.sendMessage(displayData.toArray(new String[size]));
        }
    }

    public static List<String> getOnlinePlayerNames(CommandSender sender) {
        Player player = sender instanceof Player ? (Player) sender : null;
        List<String> onlinePlayerNames = new ArrayList<String>();

        for (Player onlinePlayer : MCMMO.p.getServer().getOnlinePlayers()) {
            if (player == null || player.canSee(onlinePlayer)) {
                onlinePlayerNames.add(onlinePlayer.getName());
            }
        }

        return onlinePlayerNames;
    }

    public static String getMatchedPlayerName(String partialName) {
        if (Config.getInstance().getMatchOfflinePlayers()) {
            return matchPlayer(partialName, MCMMO.p.getServer().getOfflinePlayers());
        }
        Player player = MCMMO.p.getServer().getPlayer(partialName);
        return player == null ? partialName : player.getName();
    }

    /** One pass, no list of matches. An exact match always wins over a unique substring. */
    static String matchPlayer(String partialName, OfflinePlayer[] players) {
        String needle = partialName.toLowerCase(java.util.Locale.ROOT);
        String match = null;
        boolean ambiguous = false;
        for (OfflinePlayer player : players) {
            String name = player.getName();
            if (name == null) continue; // UUID-only records have no last-known name.
            if (name.equalsIgnoreCase(partialName)) return name;
            if (!ambiguous && name.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                if (match != null) ambiguous = true;
                else match = name;
            }
        }
        return ambiguous || match == null ? partialName : match;
    }
}
