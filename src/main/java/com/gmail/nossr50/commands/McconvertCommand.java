package com.gmail.nossr50.commands;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.commands.database.ConvertDatabaseCommand;
import com.gmail.nossr50.commands.experience.ConvertExperienceCommand;
import com.gmail.nossr50.database.DatabaseManagerFactory;
import com.gmail.nossr50.datatypes.database.DatabaseType;
import com.gmail.nossr50.datatypes.experience.FormulaType;
import com.gmail.nossr50.util.commands.CommandUtils;

import com.google.common.collect.ImmutableList;

public class McconvertCommand implements TabExecutor {
    private static final List<String> FORMULA_TYPES;
    private static final List<String> DATABASE_TYPES;
    private static final List<String> SUBCOMMANDS = ImmutableList.of("database", "experience");

    private CommandExecutor databaseConvertCommand = new ConvertDatabaseCommand();
    private CommandExecutor experienceConvertCommand = new ConvertExperienceCommand();

    static {
        ArrayList<String> formulaTypes = new ArrayList<String>();
        ArrayList<String> databaseTypes = new ArrayList<String>();

        for (FormulaType type : FormulaType.values()) {
            if (type != FormulaType.UNKNOWN) formulaTypes.add(type.toString());
        }

        for (DatabaseType type : DatabaseType.values()) {
            databaseTypes.add(type.toString());
        }

        // Custom stuff
        databaseTypes.remove(DatabaseType.CUSTOM.toString());

        if (MCMMO.getDatabaseManager().getDatabaseType() == DatabaseType.CUSTOM) {
            if (DatabaseManagerFactory.getCustomDatabaseManagerClass() != null) {
                databaseTypes.add(DatabaseManagerFactory.getCustomDatabaseManagerClass().getName());
            }
        }

        Collections.sort(formulaTypes);
        Collections.sort(databaseTypes);

        FORMULA_TYPES = ImmutableList.copyOf(formulaTypes);
        DATABASE_TYPES = ImmutableList.copyOf(databaseTypes);

    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return false;
        }

        if (args[0].equalsIgnoreCase("database") || args[0].equalsIgnoreCase("db")) {
            if (!canConvert(sender, "mcmmo.commands.mcconvert.database")) {
                CommandUtils.noPermission(sender);
                return true;
            }

            return databaseConvertCommand.onCommand(sender, command, label, args);
        }

        if (args[0].equalsIgnoreCase("experience") || args[0].equalsIgnoreCase("xp") || args[0].equalsIgnoreCase("exp")) {
            if (!canConvert(sender, "mcmmo.commands.mcconvert.experience")) {
                CommandUtils.noPermission(sender);
                return true;
            }

            return experienceConvertCommand.onCommand(sender, command, label, args);
        }

        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        switch (args.length) {
            case 1:
                return StringUtil.copyPartialMatches(args[0], SUBCOMMANDS, new ArrayList<String>(SUBCOMMANDS.size()));
            case 2:
                if (args[0].equalsIgnoreCase("database") || args[0].equalsIgnoreCase("db")) {
                    return StringUtil.copyPartialMatches(args[1], DATABASE_TYPES, new ArrayList<String>(DATABASE_TYPES.size()));
                }

                if (args[0].equalsIgnoreCase("experience") || args[0].equalsIgnoreCase("xp") || args[0].equalsIgnoreCase("exp")) {
                    return StringUtil.copyPartialMatches(args[1], FORMULA_TYPES, new ArrayList<String>(FORMULA_TYPES.size()));
                }

                return ImmutableList.of();
            default:
                return ImmutableList.of();
        }
    }

    private static boolean canConvert(CommandSender sender, String permission) {
        // Preserve the legacy base grant unless the requested conversion is explicitly denied.
        return sender.hasPermission(permission) || (!sender.isPermissionSet(permission) && sender.hasPermission("mcmmo.commands.mcconvert"));
    }
}
