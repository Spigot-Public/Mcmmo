package com.gmail.nossr50.locale;

import java.util.regex.Pattern;
import org.bukkit.ChatColor;

/** Prefix complete chat notifications once, never reusable labels, list entries, item data or logs. */
final class MessageStyle {
    private static final Pattern OLD_PREFIX = Pattern.compile("^(?:§[0-9A-FK-OR])*\\[MCMMO\\]\\s*", Pattern.CASE_INSENSITIVE);
    private final String prefix;
    private final String visiblePrefix;

    MessageStyle(String configured) {
        prefix = configured == null ? "" : configured.trim();
        visiblePrefix = ChatColor.stripColor(prefix).trim();
    }

    String display(String key, String value) {
        if (!notification(key) || value.isEmpty()) return value;
        String body = OLD_PREFIX.matcher(value.trim()).replaceFirst("");
        if (body.isEmpty() || visiblePrefix.isEmpty()) return body;
        if (body.startsWith(prefix + " ")) body = body.substring(prefix.length()).trim();
        else if (ChatColor.stripColor(body).startsWith(visiblePrefix + " ")) return body;
        if (body.isEmpty()) return "";
        return prefix + " " + (body.charAt(0) == ChatColor.COLOR_CHAR ? "" : ChatColor.WHITE.toString()) + body;
    }

    // Prefer explicit message families. Adding a label to lang.yml cannot change an item's identity.
    static boolean notification(String key) {
        if (key.startsWith("Commands.")) {
            return key.startsWith("Commands.Ability.") || key.startsWith("Commands.AdminChat.")
                    || key.equals("Commands.ChildSkillUnsupported") || key.equals("Commands.Disabled")
                    || key.equals("Commands.Database.Cooldown") || key.equals("Commands.Database.Processing")
                    || key.startsWith("Commands.GodMode.") || key.startsWith("Commands.Healthbars.")
                    || key.startsWith("Commands.Invalid") || key.startsWith("Commands.Notifications.")
                    || key.startsWith("Commands.Reset.") || key.equals("Commands.Skill.Invalid")
                    || key.startsWith("Commands.Scoreboard.") && !key.startsWith("Commands.Scoreboard.Help.")
                    || key.startsWith("Commands.addlevels.") || key.startsWith("Commands.addxp.")
                    || key.startsWith("Commands.mcconvert.") || key.startsWith("Commands.mcpurge.")
                    || key.startsWith("Commands.mcrefresh.") || key.startsWith("Commands.mcremove.")
                    || key.startsWith("Commands.mmoedit.") || key.equals("Commands.mmoshowdb")
                    || key.startsWith("Commands.xprate.") || key.equals("Commands.mctop.Tip");
        }
        if (key.startsWith("Item.")) {
            return key.equals("Item.Generic.Wait") || key.equals("Item.Injured.Wait")
                    || key.equals("Item.ChimaeraWing.Fail") || key.equals("Item.ChimaeraWing.Pass");
        }
        if (key.startsWith("Repair.Arcane.")) {
            return key.equals("Repair.Arcane.Perfect") || key.equals("Repair.Arcane.Lost")
                    || key.equals("Repair.Arcane.Fail") || key.equals("Repair.Arcane.Downgrade");
        }
        if (key.startsWith("Hardcore.")) return !key.endsWith(".Name");
        if (key.startsWith("Combat.")) return !key.startsWith("Combat.BeastLore") && !key.equals("Combat.UnknownMob");
        if (key.startsWith("MOTD.")) return key.equals("MOTD.Website")
                || key.startsWith("MOTD.Hardcore.") && !key.endsWith(".Separator");
        if (key.startsWith("Skills.")) return key.equals("Skills.Cancelled") || key.equals("Skills.Disarmed")
                || key.equals("Skills.ConfirmOrCancel") || key.equals("Skills.NeedMore") || key.equals("Skills.TooTired");
        return key.startsWith("Head_Rewards.Messages.") || key.startsWith("Teleport.")
                || key.startsWith("Profile.Loading.") || key.startsWith("Guides.Page.")
                || key.equals("XPRate.Event") || key.equals("Ability.Generic.Refresh")
                || key.endsWith(".Skillup") || key.endsWith(".Ability.Lower") || key.endsWith(".Ability.Ready")
                || key.equals("Axes.Combat.CritStruck") || key.equals("Axes.Combat.CriticalHit")
                || key.equals("Axes.Combat.GI.Proc") || key.equals("Axes.Combat.GI.Struck")
                || key.endsWith(".Combat.SS.Struck") || key.startsWith("Swords.Combat.Bleeding")
                || key.equals("Swords.Combat.Counter.Hit") || key.equals("Swords.Combat.Countered")
                || key.equals("Taming.Combat.Pummel") || key.startsWith("Salvage.Skills.")
                || key.startsWith("Repair.Skills.") && !key.endsWith(".NeedMoreWithData")
                    && !key.endsWith(".Mastery") && !key.endsWith(".Super.Chance")
                || key.contains(".Skills.") && (key.endsWith(".On") || key.endsWith(".Off") || key.endsWith(".Refresh"))
                || key.startsWith("Woodcutting.Skills.TreeFeller.")
                || key.startsWith("Acrobatics.Roll.") || key.equals("Acrobatics.Ability.Proc")
                || key.equals("Fishing.Ability.TH.Boom") || key.equals("Fishing.Ability.TH.MagicFound")
                || key.equals("Fishing.Ability.TH.Poison") || key.equals("Mining.Blast.Boom")
                || key.equals("Mining.Blast.Other.On") || key.equals("Mining.Blast.Refresh")
                || key.startsWith("Herbalism.Ability.") && (key.endsWith(".Fail") || key.endsWith(".NeedMore"))
                || key.equals("Herbalism.HylianLuck")
                || key.endsWith(".Listener.Anvil") || key.equals("Taming.Listener.Wolf")
                || key.startsWith("Taming.Summon.Fail.") || key.equals("Taming.Summon.Result")
                || key.startsWith("Unarmed.Ability.IronGrip.");
    }
}
