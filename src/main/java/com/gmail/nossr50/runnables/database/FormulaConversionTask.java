package com.gmail.nossr50.runnables.database;

import org.bukkit.command.CommandSender;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.database.FlatfileDatabaseManager;
import com.gmail.nossr50.util.upgrade.ConversionBackup;
import com.gmail.nossr50.datatypes.experience.FormulaType;
import com.gmail.nossr50.database.SQLDatabaseManager;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Misc;

public class FormulaConversionTask extends BukkitRunnable {
    private final CommandSender sender;
    private final FormulaType formulaType;

    public FormulaConversionTask(CommandSender sender, FormulaType formulaType) {
        this.sender = sender;
        this.formulaType = formulaType;
    }

    public boolean convertFlatFile(FlatfileDatabaseManager database) {
        return convert(database);
    }

    /** Return whether loaded profiles must be refreshed, including after a
     * successful data commit followed by a formula file write failure. */
    public boolean convert(DatabaseManager database) {
        boolean custom = !(database instanceof FlatfileDatabaseManager || database instanceof SQLDatabaseManager);
        try {
            MCMMO.getFormulaManager().verifyUnchanged();
            if (database instanceof FlatfileDatabaseManager) {
                ((FlatfileDatabaseManager) database).convertExperience(this::editValues);
            } else if (database instanceof SQLDatabaseManager) {
                ((SQLDatabaseManager) database).convertExperience(this::editValues);
            } else {
                convertCustom(database);
            }
        } catch (java.io.IOException | RuntimeException e) {
            ConversionBackup.failed(sender, e);
            return custom; // Third-party backends may already have committed individual rows.
        }
        MCMMO.getFormulaManager().setPreviousFormulaType(formulaType);
        if (MCMMO.getFormulaManager().saveChecked()) {
            sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Experience.Finish", formulaType.toString()));
        } else {
            sender.sendMessage(LocaleLoader.getString("Commands.mcconvert.Failed"));
        }
        return true;
    }

    @Override
    public void run() {
        convert(MCMMO.getDatabaseManager());
    }

    private void convertCustom(DatabaseManager database) {
        int convertedUsers = 0;
        long startMillis = System.currentTimeMillis();
        for (String playerName : database.getStoredUsers()) {
            PlayerProfile profile = database.loadPlayerProfile(playerName, null, false);
            if (profile == null || !profile.isLoaded()) {
                throw new IllegalStateException("Unable to load " + playerName);
            }
            editValues(profile);
            if (!database.saveUser(profile)) {
                throw new IllegalStateException("Unable to save " + playerName);
            }
            Misc.printProgress(++convertedUsers, DatabaseManager.progressInterval, startMillis);
        }
    }

    private void editValues(PlayerProfile profile) {
        for (SkillType skillType : SkillType.NON_CHILD_SKILLS) {
            int oldLevel = profile.getSkillLevel(skillType);
            int oldXPLevel = profile.getSkillXpLevel(skillType);
            int totalOldXP = MCMMO.getFormulaManager().calculateTotalExperience(oldLevel, oldXPLevel);

            if (totalOldXP == 0) {
                continue;
            }

            double adjusted = Math.floor(totalOldXP / ExperienceConfig.getInstance().getExpModifier());
            if (!Double.isFinite(adjusted) || adjusted < 0 || adjusted > Integer.MAX_VALUE) {
                throw new ArithmeticException("Converted XP outside the supported range for " + skillType);
            }
            int[] newExperienceValues = MCMMO.getFormulaManager().calculateNewLevel(skillType, (int) adjusted, formulaType);
            int newLevel = newExperienceValues[0];
            int newXPlevel = newExperienceValues[1];

            profile.modifySkill(skillType, newLevel);
            profile.setSkillXpLevel(skillType, newXPlevel);
        }
    }
}
