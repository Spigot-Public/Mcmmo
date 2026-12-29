package com.gmail.nossr50.util.commands;

import static com.gmail.nossr50.locale.CommandMessages.usage;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.commands.McImportCommand;
import com.gmail.nossr50.commands.McabilityCommand;
import com.gmail.nossr50.commands.McconvertCommand;
import com.gmail.nossr50.commands.McgodCommand;
import com.gmail.nossr50.commands.McmmoCommand;
import com.gmail.nossr50.commands.McnotifyCommand;
import com.gmail.nossr50.commands.McrefreshCommand;
import com.gmail.nossr50.commands.McscoreboardCommand;
import com.gmail.nossr50.commands.MobhealthCommand;
import com.gmail.nossr50.commands.XprateCommand;
import com.gmail.nossr50.commands.chat.AdminChatCommand;
import com.gmail.nossr50.commands.database.McpurgeCommand;
import com.gmail.nossr50.commands.database.McremoveCommand;
import com.gmail.nossr50.commands.database.MmoshowdbCommand;
import com.gmail.nossr50.commands.experience.AddlevelsCommand;
import com.gmail.nossr50.commands.experience.AddxpCommand;
import com.gmail.nossr50.commands.experience.MmoeditCommand;
import com.gmail.nossr50.commands.experience.SkillresetCommand;
import com.gmail.nossr50.commands.hardcore.HardcoreCommand;
import com.gmail.nossr50.commands.hardcore.VampirismCommand;
import com.gmail.nossr50.commands.player.InspectCommand;
import com.gmail.nossr50.commands.player.MccooldownCommand;
import com.gmail.nossr50.commands.player.McrankCommand;
import com.gmail.nossr50.commands.player.McstatsCommand;
import com.gmail.nossr50.commands.player.MctopCommand;
import com.gmail.nossr50.commands.skills.AcrobaticsCommand;
import com.gmail.nossr50.commands.skills.AlchemyCommand;
import com.gmail.nossr50.commands.skills.ArcheryCommand;
import com.gmail.nossr50.commands.skills.AxesCommand;
import com.gmail.nossr50.commands.skills.ExcavationCommand;
import com.gmail.nossr50.commands.skills.FishingCommand;
import com.gmail.nossr50.commands.skills.HerbalismCommand;
import com.gmail.nossr50.commands.skills.MiningCommand;
import com.gmail.nossr50.commands.skills.RepairCommand;
import com.gmail.nossr50.commands.skills.SalvageCommand;
import com.gmail.nossr50.commands.skills.SmeltingCommand;
import com.gmail.nossr50.commands.skills.SwordsCommand;
import com.gmail.nossr50.commands.skills.TamingCommand;
import com.gmail.nossr50.commands.skills.UnarmedCommand;
import com.gmail.nossr50.commands.skills.WoodcuttingCommand;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.locale.LocaleLoader;

public final class CommandRegistrationManager {
    private CommandRegistrationManager() {}

    private static String argument(String name) {
        return LocaleLoader.getString("Commands.Usage." + name);
    }

    private static String optional(String name) {
        return LocaleLoader.getString("Commands.Usage.Optional", argument(name));
    }

    private static String required(String name) {
        return LocaleLoader.getString("Commands.Usage.Required", argument(name));
    }

    // Bukkit prints a separate chat line for every newline. A muted usage must stay empty.
    static String joinUsages(String... usages) {
        StringBuilder text = new StringBuilder();
        for (String usage : usages) {
            if (usage.isEmpty()) continue;
            if (text.length() != 0) text.append('\n');
            text.append(usage);
        }
        return text.toString();
    }

    private static PluginCommand register(String name, CommandExecutor executor, String permission, String... usages) {
        PluginCommand command = MCMMO.p.getCommand(name);
        if (command == null) throw new IllegalStateException("Missing command in plugin.yml: " + name);
        // Leave shared player permissions and aliases from plugin.yml intact.
        if (permission != null) command.setPermission(permission);
        command.setPermissionMessage(CommandMessages.permissionMessage());
        command.setUsage(usages.length == 0 ? usage(name) : joinUsages(usages));
        command.setExecutor(executor);
        return command;
    }

    private static void command(String name, CommandExecutor executor, String permission, String... usages) {
        String key = "Commands.Description." + name;
        String description = name.equals("mcpurge")
                ? LocaleLoader.getString(key, Config.getInstance().getOldUsersCutoff())
                : LocaleLoader.getString(key);
        register(name, executor, permission, usages).setDescription(description);
    }

    private static CommandExecutor skillExecutor(SkillType skill) {
        switch (skill) {
            case ACROBATICS: return new AcrobaticsCommand();
            case ALCHEMY: return new AlchemyCommand();
            case ARCHERY: return new ArcheryCommand();
            case AXES: return new AxesCommand();
            case EXCAVATION: return new ExcavationCommand();
            case FISHING: return new FishingCommand();
            case HERBALISM: return new HerbalismCommand();
            case MINING: return new MiningCommand();
            case REPAIR: return new RepairCommand();
            case SALVAGE: return new SalvageCommand();
            case SMELTING: return new SmeltingCommand();
            case SWORDS: return new SwordsCommand();
            case TAMING: return new TamingCommand();
            case UNARMED: return new UnarmedCommand();
            case WOODCUTTING: return new WoodcuttingCommand();
            default: throw new IllegalArgumentException("Unregistered skill: " + skill);
        }
    }

    private static void registerSkillCommands() {
        for (SkillType skill : SkillType.values()) {
            String name = skill.name().toLowerCase(java.util.Locale.ROOT);
            String localized = skill.getName().toLowerCase(java.util.Locale.ROOT);
            register(name, skillExecutor(skill), "mcmmo.commands." + name, usage(localized),
                    usage(localized, argument("Guide"), optional("Page")))
                    .setDescription(LocaleLoader.getString("Commands.Description.Skill", skill.getDisplayName()));
        }
    }

    public static void registerCommands() {
        command("mcimport", new McImportCommand(), "mcmmo.commands.mcimport");
        command("mcability", new McabilityCommand(), null,
                usage("mcability", optional("Player")));
        command("mcgod", new McgodCommand(), "mcmmo.commands.mcgod;mcmmo.commands.mcgod.others",
                usage("mcgod", optional("Player")));
        command("mcmmo", new McmmoCommand(), null,
                usage("mcmmo"),
                usage("mcmmo", argument("Help")));
        command("mcnotify", new McnotifyCommand(), null);
        command("mcrefresh", new McrefreshCommand(), "mcmmo.commands.mcrefresh;mcmmo.commands.mcrefresh.others",
                usage("mcrefresh", optional("Player")));
        command("mcscoreboard", new McscoreboardCommand(), null,
                usage("mcscoreboard", argument("Scoreboard")),
                usage("mcscoreboard", argument("Time"), argument("Duration")));
        command("mobhealth", new MobhealthCommand(), null,
                usage("mobhealth", argument("MobHealth")));
        command("xprate", new XprateCommand(), "mcmmo.commands.xprate;mcmmo.commands.xprate.reset;mcmmo.commands.xprate.set",
                usage("xprate", required("Rate"), argument("Boolean")),
                usage("xprate", argument("Reset")));
        command("adminchat", new AdminChatCommand(), "mcmmo.chat.adminchat",
                usage("adminchat"),
                usage("adminchat", argument("Toggle")),
                usage("adminchat", required("Message")));

        command("mcpurge", new McpurgeCommand(), "mcmmo.commands.mcpurge");
        command("mcremove", new McremoveCommand(), "mcmmo.commands.mcremove",
                usage("mcremove", required("Player")));
        command("mmoshowdb", new MmoshowdbCommand(), "mcmmo.commands.mmoshowdb");
        command("mcconvert", new McconvertCommand(), "mcmmo.commands.mcconvert;mcmmo.commands.mcconvert.experience;mcmmo.commands.mcconvert.database",
                usage("mcconvert", argument("ConvertDatabase"), argument("Database")),
                usage("mcconvert", argument("ConvertExperience"), argument("Formula")));

        command("addlevels", new AddlevelsCommand(), "mcmmo.commands.addlevels;mcmmo.commands.addlevels.others",
                usage("addlevels", optional("Player"), required("Skill"), required("Level")));
        command("addxp", new AddxpCommand(), "mcmmo.commands.addxp;mcmmo.commands.addxp.others",
                usage("addxp", optional("Player"), required("Skill"), required("XP")));
        command("mmoedit", new MmoeditCommand(), "mcmmo.commands.mmoedit;mcmmo.commands.mmoedit.others",
                usage("mmoedit", optional("Player"), required("Skill"), required("Level")));
        command("skillreset", new SkillresetCommand(), "mcmmo.commands.skillreset;mcmmo.commands.skillreset.others",
                usage("skillreset", optional("Player"), required("Skill")));

        command("hardcore", new HardcoreCommand(), "mcmmo.commands.hardcore;mcmmo.commands.hardcore.toggle;mcmmo.commands.hardcore.modify",
                usage("hardcore", argument("OptionalToggle")),
                usage("hardcore", required("Rate")));
        command("vampirism", new VampirismCommand(), "mcmmo.commands.vampirism;mcmmo.commands.vampirism.toggle;mcmmo.commands.vampirism.modify",
                usage("vampirism", argument("OptionalToggle")),
                usage("vampirism", required("Rate")));

        command("inspect", new InspectCommand(), null,
                usage("inspect", required("Player")));
        command("mccooldown", new MccooldownCommand(), null,
                usage("mccooldowns"));
        command("mcrank", new McrankCommand(), null,
                usage("mcrank", optional("Player")));
        command("mcstats", new McstatsCommand(), null);
        command("mctop", new MctopCommand(), null,
                usage("mctop", optional("Skill"), optional("Page")));
        registerSkillCommands();
    }
}
