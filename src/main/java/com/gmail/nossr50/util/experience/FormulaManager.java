package com.gmail.nossr50.util.experience;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import com.gmail.nossr50.util.InternalYaml;
import com.gmail.nossr50.util.SafeFiles;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.configuration.file.YamlConfiguration;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.experience.FormulaType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;

public class FormulaManager {
    private final Path formulaFile;
    private byte[] original;
    private FormulaType saved;

    // Experience needed to reach a level, cached values to improve conversion speed
    private final Map<Integer, Integer> experienceNeededLinear = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> experienceNeededExponential = new HashMap<Integer, Integer>();

    private FormulaType previousFormula;

    public FormulaManager() {
        this(Paths.get(MCMMO.getMainDirectory(), "formula.yml"));
    }

    FormulaManager(Path file) {
        formulaFile = file;
        loadFormula();
    }

    /**
     * Get the formula type that was used before converting
     *
     * @return previously used formula type
     */
    public FormulaType getPreviousFormulaType() {
        return previousFormula;
    }

    /**
     * Set the formula type that was used before converting
     *
     * @param previousFormulaType The {@link FormulaType} previously used
     */
    public void setPreviousFormulaType(FormulaType previousFormulaType) {
        this.previousFormula = previousFormulaType;
    }

    /**
     * Calculate the total amount of experience earned based on
     * the amount of levels and experience, using the previously
     * used formula type.
     *
     * @param skillLevel Amount of levels
     * @param skillXPLevel Amount of experience
     * @return The total amount of experience
     */
    public int calculateTotalExperience(int skillLevel, int skillXPLevel) {
        int totalXP = 0;

        for (int level = 0; level < skillLevel; level++) {
            int cost = getCachedXpToLevel(level, previousFormula);
            if (cost <= 0) throw new ArithmeticException("Invalid cost for level " + level);
            totalXP = Math.addExact(totalXP, cost);
        }

        return Math.addExact(totalXP, skillXPLevel);
    }

    /**
     * Calculate how many levels a player should have using
     * the new formula type.
     *
     * @param skillType skill where new levels and experience are calculated for
     * @param experience total amount of experience
     * @param formulaType The new {@link FormulaType}
     * @return the amount of levels and experience
     */
    public int[] calculateNewLevel(SkillType skillType, int experience, FormulaType formulaType) {
        int newLevel = 0;
        int remainder = 0;
        int maxLevel = Config.getInstance().getLevelCap(skillType);

        while (experience > 0 && newLevel < maxLevel) {
            int experienceToNextLevel = getCachedXpToLevel(newLevel, formulaType);

            if (experienceToNextLevel <= 0) throw new ArithmeticException("Invalid cost for level " + newLevel);
            if (experience < experienceToNextLevel) {
                remainder = experience;
                break;
            }

            newLevel++;
            experience -= experienceToNextLevel;
        }

        return new int[]{ newLevel, remainder };
    }

    /**
     * Get the cached amount of experience needed to reach the next level,
     * if cache doesn't contain the given value it is calculated and added
     * to the cached data.
     *
     * @param level level to check
     * @param formulaType The {@link FormulaType} used
     * @return amount of experience needed to reach next level
     */
    public int getCachedXpToLevel(int level, FormulaType formulaType) {
        int experience;

        if (formulaType == FormulaType.UNKNOWN) {
            formulaType = FormulaType.LINEAR;
        }

        int base = ExperienceConfig.getInstance().getBase(formulaType);
        double multiplier = ExperienceConfig.getInstance().getMultiplier(formulaType);
        double exponent = ExperienceConfig.getInstance().getExponent(formulaType);

        switch (formulaType) {
            case LINEAR:
                if (!experienceNeededLinear.containsKey(level)) {
                    experience = (int) Math.floor(base + level * multiplier);
                    experienceNeededLinear.put(level, experience);
                }

                return experienceNeededLinear.get(level);

            case EXPONENTIAL:
                if (!experienceNeededExponential.containsKey(level)) {
                    experience = (int) Math.floor(multiplier * Math.pow(level, exponent) + base);
                    experienceNeededExponential.put(level, experience);
                }

                return experienceNeededExponential.get(level);

            default:
                return 0;
        }
    }

    /**
     * Load formula file.
     */
    public void loadFormula() {
        try {
            original = SafeFiles.readIfExists(formulaFile);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + formulaFile, e);
        }
        previousFormula = FormulaType.UNKNOWN;
        if (original != null) {
            YamlConfiguration yaml = InternalYaml.load(formulaFile, original);
            try {
                previousFormula = FormulaType.valueOf(yaml.getString("Previous_Formula", ""));
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Invalid " + formulaFile
                        + " at Previous_Formula. Expected LINEAR, EXPONENTIAL or UNKNOWN. Original file preserved.", e);
            }
        }
        saved = previousFormula;
    }

    public void verifyUnchanged() throws IOException {
        if (!Arrays.equals(original, SafeFiles.readIfExists(formulaFile))) {
            throw new IOException(formulaFile + " changed on disk. Refusing to overwrite it.");
        }
    }

    public void saveFormula() {
        saveChecked();
    }

    public boolean saveChecked() {
        try {
            verifyUnchanged();
            if (original != null && saved == previousFormula) return true;
            byte[] next = ("# DO NOT MODIFY. Managed by MCMMO for XP conversions.\nPrevious_Formula: "
                    + previousFormula + "\n").getBytes(StandardCharsets.UTF_8);
            SafeFiles.writeIfUnchanged(formulaFile, original, next);
            original = next;
            saved = previousFormula;
            return true;
        } catch (IOException e) {
            MCMMO.p.getLogger().severe(LocaleLoader.getString("Console.Formula.SaveFailed", formulaFile, e.getMessage()));
            return false;
        }
    }
}
