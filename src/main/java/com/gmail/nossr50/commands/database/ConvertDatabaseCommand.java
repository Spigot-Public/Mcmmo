package com.gmail.nossr50.commands.database;

import java.nio.file.Files;
import java.nio.file.Paths;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.upgrade.ConversionBackup;
import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.database.DatabaseManagerFactory;
import com.gmail.nossr50.datatypes.database.DatabaseType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;

public class ConvertDatabaseCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 2) return false;
        if (DatabaseConversionTask.inProgress()) {
            sender.sendMessage(LocaleLoader.getString("Commands.Database.Processing"));
            return true;
        }
        DatabaseType previousType = DatabaseType.getDatabaseType(args[1]);
        DatabaseManager destination = MCMMO.getDatabaseManager();
        DatabaseType newType = destination.getDatabaseType();
        if (previousType == newType || (newType == DatabaseType.CUSTOM
                && destination.getClass().getSimpleName().equalsIgnoreCase(args[1]))) {
            sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Database.Same", newType.toString()));
            return true;
        }

        Class<? extends DatabaseManager> custom = null;
        if (previousType == DatabaseType.CUSTOM) {
            try {
                // Validate the type without initializing an unrelated class or opening an unused pool.
                custom = Class.forName(args[1], false, MCMMO.class.getClassLoader()).asSubclass(DatabaseManager.class);
                custom.getConstructor();
                if (custom.equals(destination.getClass())) {
                    sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Database.Same", newType.toString()));
                    return true;
                }
            } catch (ReflectiveOperationException | ClassCastException | SecurityException | LinkageError e) {
                sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Database.InvalidType", args[1]));
                return true;
            }
        }

        if (previousType == DatabaseType.FLATFILE && !Files.isRegularFile(Paths.get(MCMMO.getUsersFilePath()))) {
            ConversionBackup.failed(sender, new java.io.FileNotFoundException(MCMMO.getUsersFilePath()));
            return true;
        }
        if (!ConversionBackup.prepare(sender)) return true;
        DatabaseManager opened = null;
        try {
            DatabaseManager source = custom == null ? DatabaseManagerFactory.createDatabaseManager(previousType)
                    : custom.getConstructor().newInstance();
            if (source == null || source == destination) throw new IllegalStateException("Invalid database conversion source");
            opened = source;
            sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Database.Start", previousType.toString(), newType.toString()));
            DatabaseConversionTask job = new DatabaseConversionTask(source, sender, previousType.toString(), newType.toString());
            opened = null; // The job now owns this source, including scheduler failures.
            job.start();
        } catch (ReflectiveOperationException | RuntimeException e) {
            ConversionBackup.failed(sender, e);
        } finally {
            if (opened != null) opened.onDisable();
        }
        return true;
    }
}
