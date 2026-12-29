package com.gmail.nossr50.util.upgrade;

import java.io.IOException;

import org.bukkit.command.CommandSender;

import com.gmail.nossr50.locale.Diagnostic;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.player.UserManager;
import net.shatteredlands.shatt.backup.ZipLibrary;

/** A manual conversion must never begin with unsaved profiles or a failed local backup. */
public final class ConversionBackup {
    private ConversionBackup() {}

    public static boolean prepare(CommandSender sender) {
        try {
            if (!UserManager.saveAllChecked()) throw new IOException("Some profiles are still loading or could not be saved.");
            ZipLibrary.mcMMOBackup();
            return true;
        } catch (IOException | RuntimeException e) {
            failed(sender, e);
            return false;
        }
    }

    public static void failed(CommandSender sender, Exception failure) {
        MCMMO.p.getLogger().log(java.util.logging.Level.SEVERE, Diagnostic.DATABASE_CONVERSION_STOPPED.text(), failure);
        sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Failed"));
    }
}
