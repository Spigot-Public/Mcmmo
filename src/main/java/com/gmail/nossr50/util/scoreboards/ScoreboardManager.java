package com.gmail.nossr50.util.scoreboards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.database.PlayerStat;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.player.UserManager;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;

public class ScoreboardManager {
    static final Map<String, ScoreboardWrapper> PLAYER_SCOREBOARDS = new HashMap<String, ScoreboardWrapper>();

    // do not localize; these are internal identifiers
    static final String SIDEBAR_OBJECTIVE = "mcmmo_sidebar";
    static final String POWER_OBJECTIVE = "mcmmo_pwrlvl";

    static final String HEADER_STATS = LocaleLoader.getString("Scoreboard.Header.PlayerStats");
    static final String HEADER_COOLDOWNS = LocaleLoader.getString("Scoreboard.Header.PlayerCooldowns");
    static final String HEADER_RANK = LocaleLoader.getString("Scoreboard.Header.PlayerRank");
    static final String TAG_POWER_LEVEL = limitText(LocaleLoader.getString("Scoreboard.Header.PowerLevel"), 32);

    static final String POWER_LEVEL = LocaleLoader.getString("Scoreboard.Misc.PowerLevel");

    static final String LABEL_POWER_LEVEL = limitText(POWER_LEVEL, 40);
    static final String LABEL_LEVEL = limitText(LocaleLoader.getString("Scoreboard.Misc.Level"), 40);
    static final String LABEL_CURRENT_XP = limitText(LocaleLoader.getString("Scoreboard.Misc.CurrentXP"), 40);
    static final String LABEL_REMAINING_XP = limitText(LocaleLoader.getString("Scoreboard.Misc.RemainingXP"), 40);
    static final String LABEL_ABILITY_COOLDOWN = limitText(LocaleLoader.getString("Scoreboard.Misc.Cooldown"), 40);
    static final String LABEL_OVERALL = limitText(LocaleLoader.getString("Scoreboard.Misc.Overall"), 40);
    static final String LABEL_SELF = limitText(LocaleLoader.getString("Scoreboard.Misc.Self"), 40);
    private static final String TRUNCATION_SUFFIX = limitText(LocaleLoader.getString("Scoreboard.Misc.TruncationSuffix"), 2);

    static final Map<SkillType, String>   skillLabels;
    static final Map<AbilityType, String> abilityLabelsColored;
    static final Map<AbilityType, String> abilityLabelsSkill;

    static {
        ImmutableMap.Builder<SkillType, String> skillLabelBuilder = ImmutableMap.builder();
        ImmutableMap.Builder<AbilityType, String> abilityLabelBuilder = ImmutableMap.builder();
        ImmutableMap.Builder<AbilityType, String> abilityLabelSkillBuilder = ImmutableMap.builder();

        if (Config.getInstance().getScoreboardRainbows()) {
            // Everything but black, gray, gold
            List<ChatColor> colors = Lists.newArrayList(
                    ChatColor.WHITE,
                    ChatColor.YELLOW,
                    ChatColor.LIGHT_PURPLE,
                    ChatColor.RED,
                    ChatColor.AQUA,
                    ChatColor.GREEN,
                    ChatColor.DARK_GRAY,
                    ChatColor.BLUE,
                    ChatColor.DARK_PURPLE,
                    ChatColor.DARK_RED,
                    ChatColor.DARK_AQUA,
                    ChatColor.DARK_GREEN,
                    ChatColor.DARK_BLUE);

            Collections.shuffle(colors, Misc.getRandom());

            int i = 0;
            for (SkillType type : SkillType.values()) {
                // Include child skills
                skillLabelBuilder.put(type, getShortenedName(colors.get(i) + type.getDisplayName(), false));

                if (type.getAbility() != null) {
                    abilityLabelBuilder.put(type.getAbility(), getShortenedName(colors.get(i) + type.getAbility().getDisplayName()));

                    if (type == SkillType.MINING) {
                        abilityLabelBuilder.put(AbilityType.BLAST_MINING, getShortenedName(colors.get(i) + AbilityType.BLAST_MINING.getDisplayName()));
                    }
                }

                if (++i == colors.size()) {
                    i = 0;
                }
            }
        }
        else {
            for (SkillType type : SkillType.values()) {
                // Include child skills
                skillLabelBuilder.put(type, getShortenedName(ChatColor.GREEN + type.getDisplayName()));

                if (type.getAbility() != null) {
                    abilityLabelBuilder.put(type.getAbility(), formatAbility(type.getAbility().getDisplayName()));

                    if (type == SkillType.MINING) {
                        abilityLabelBuilder.put(AbilityType.BLAST_MINING, formatAbility(AbilityType.BLAST_MINING.getDisplayName()));
                    }
                }
            }
        }

        for (AbilityType type : AbilityType.values()) {
            abilityLabelSkillBuilder.put(type, formatAbility((type == AbilityType.BLAST_MINING ? ChatColor.BLUE : ChatColor.AQUA), type.getDisplayName()));
        }

        skillLabels = skillLabelBuilder.build();
        abilityLabelsColored = abilityLabelBuilder.build();
        abilityLabelsSkill = abilityLabelSkillBuilder.build();
    }

    private static final Set<String> dirtyPowerLevels = new HashSet<>();

    public enum SidebarType {
        NONE,
        SKILL_BOARD,
        STATS_BOARD,
        COOLDOWNS_BOARD,
        RANK_BOARD,
        TOP_BOARD;
    }

    private static String formatAbility(String abilityName) {
        return formatAbility(ChatColor.AQUA, abilityName);
    }

    private static String formatAbility(ChatColor color, String abilityName) {
        if (Config.getInstance().getShowAbilityNames()) {
            return getShortenedName(color + abilityName);
        }
        else {
            return limitText(color + LocaleLoader.getString("Scoreboard.Misc.Ability"), 40);
        }
    }

    private static String getShortenedName(String name) {
        return getShortenedName(name, true);
    }

    private static String getShortenedName(String name, boolean showSuffix) {
        if (name.length() > 16) {
            String suffix = showSuffix ? TRUNCATION_SUFFIX : "";
            name = limitText(name, 16 - suffix.length()) + suffix;
        }

        return name;
    }

    // 1.8.8 enforces 32 characters per title and 40 per entry, including color codes.
    static String limitText(String text, int limit) {
        if (text.length() <= limit) {
            return text;
        }
        char last = text.charAt(limit - 1);
        if (last == ChatColor.COLOR_CHAR || Character.isHighSurrogate(last)) {
            limit--;
        }
        return text.substring(0, limit);
    }

    // **** Listener call-ins **** //

    // Called by PlayerJoinEvent listener
    public static void setupPlayer(Player player) {
        ScoreboardWrapper previous = PLAYER_SCOREBOARDS.put(player.getName(), ScoreboardWrapper.create(player));
        if (previous != null) previous.dispose(player);
        if (Config.getInstance().getPowerLevelTagsEnabled()) dirtyPowerLevels.add(player.getName());
    }

    public static void teardownPlayer(Player player) {
        String name = player.getName();
        dirtyPowerLevels.remove(name);
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.remove(name);
        if (wrapper != null) wrapper.dispose(player);
    }

    public static void teardownAll() {
        for (ScoreboardWrapper wrapper : new ArrayList<>(PLAYER_SCOREBOARDS.values())) {
            wrapper.dispose(MCMMO.p.getServer().getPlayerExact(wrapper.playerName));
        }
        PLAYER_SCOREBOARDS.clear();
        dirtyPowerLevels.clear();
    }

    public static void cleanup(ScoreboardWrapper wrapper) {
        // A delayed update for the previous connection cannot remove a newer player's board.
        if (PLAYER_SCOREBOARDS.remove(wrapper.playerName, wrapper)) dirtyPowerLevels.remove(wrapper.playerName);
        wrapper.dispose(null);
    }

    public static void handleLevelUp(Player player, SkillType skill) {
        String name = player.getName();
        ScoreboardWrapper self = PLAYER_SCOREBOARDS.get(name);
        if (self != null && (self.isSkillScoreboard() && self.targetSkill == skill
                || self.isStatsScoreboard() && self.targetPlayer == null) && self.isBoardShown()) {
            self.doSidebarUpdateSoon();
        }

        // Refresh the viewer inspecting the player who levelled up. Avoid mutating
        // the wrapper map during iteration when a viewer is already disconnecting.
        for (ScoreboardWrapper viewer : PLAYER_SCOREBOARDS.values()) {
            if (viewer.isStatsScoreboard() && name.equalsIgnoreCase(viewer.targetPlayer) && viewer.visible()) {
                viewer.doSidebarUpdateSoon();
            }
        }
        if (Config.getInstance().getPowerLevelTagsEnabled()) dirtyPowerLevels.add(name);
        if (self != null && Config.getInstance().getSkillLevelUpBoard()) enablePlayerSkillLevelUpScoreboard(player, skill);
    }

    // Called by internal xp event listener
    public static void handleXp(Player player, SkillType skill) {
        // Selfboards
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());

        if (wrapper != null && wrapper.isSkillScoreboard() && wrapper.targetSkill == skill && wrapper.isBoardShown()) {
            wrapper.doSidebarUpdateSoon();
        }
    }

    // Called by internal ability event listeners
    public static void cooldownUpdate(Player player, SkillType skill) {
        // Selfboards
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());

        if (wrapper != null && (wrapper.isCooldownScoreboard() || wrapper.isSkillScoreboard() && wrapper.targetSkill == skill) && wrapper.isBoardShown()) {
            wrapper.doSidebarUpdateSoon();
        }
    }

    // **** Setup methods **** //

    public static void enablePlayerSkillScoreboard(Player player, SkillType skill) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeSkill(skill);

        changeScoreboard(wrapper, Config.getInstance().getSkillScoreboardTime());
    }

    public static void enablePlayerSkillLevelUpScoreboard(Player player, SkillType skill) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        // Do NOT run if already shown
        if (wrapper.isBoardShown()) {
            return;
        }

        wrapper.setOldScoreboard();
        wrapper.setTypeSkill(skill);

        changeScoreboard(wrapper, Config.getInstance().getSkillLevelUpTime());
    }

    public static void enablePlayerStatsScoreboard(Player player) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeSelfStats();

        changeScoreboard(wrapper, Config.getInstance().getStatsScoreboardTime());
    }

    public static void enablePlayerInspectScoreboard(Player player, PlayerProfile targetProfile) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeInspectStats(targetProfile);

        changeScoreboard(wrapper, Config.getInstance().getInspectScoreboardTime());
    }

    public static void enablePlayerCooldownScoreboard(Player player) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeCooldowns();

        changeScoreboard(wrapper, Config.getInstance().getCooldownScoreboardTime());
    }

    public static void showPlayerRankScoreboard(Player player, Map<SkillType, Integer> rank) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeSelfRank();
        wrapper.acceptRankData(rank);

        changeScoreboard(wrapper, Config.getInstance().getRankScoreboardTime());
    }

    public static void showPlayerRankScoreboardOthers(Player player, String targetName, Map<SkillType, Integer> rank) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeInspectRank(targetName);
        wrapper.acceptRankData(rank);

        changeScoreboard(wrapper, Config.getInstance().getRankScoreboardTime());
    }

    public static void showTopScoreboard(Player player, SkillType skill, int pageNumber, List<PlayerStat> stats) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeTop(skill, pageNumber);
        wrapper.acceptLeaderboardData(stats);

        changeScoreboard(wrapper, Config.getInstance().getTopScoreboardTime());
    }

    public static void showTopPowerScoreboard(Player player, int pageNumber, List<PlayerStat> stats) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(player.getName());
        if (wrapper == null) return;

        wrapper.setOldScoreboard();
        wrapper.setTypeTopPower(pageNumber);
        wrapper.acceptLeaderboardData(stats);

        changeScoreboard(wrapper, Config.getInstance().getTopScoreboardTime());
    }

    // **** Helper methods **** //

    /**
     * @return false if power levels are disabled
     */
    public static boolean powerLevelHeartbeat() {
        Objective mainObjective = getPowerLevelObjective();

        if (mainObjective == null) {
            dirtyPowerLevels.clear();
            return false;
        }

        for (String playerName : dirtyPowerLevels) {
            McMMOPlayer skillPlayer = UserManager.getPlayer(playerName);

            if (skillPlayer == null) {
                continue;
            }

            Player player = skillPlayer.getPlayer();
            int power = skillPlayer.getPowerLevel();

            mainObjective.getScore(playerName).setScore(power);

            for (ScoreboardWrapper wrapper : PLAYER_SCOREBOARDS.values()) {
                wrapper.updatePowerLevel(player, power);
            }
        }

        dirtyPowerLevels.clear();
        return true;
    }

    /**
     * Gets or creates the power level objective on the main scoreboard.
     * <p/>
     * If power levels are disabled, the objective is deleted and null is
     * returned.
     *
     * @return the main scoreboard objective, or null if disabled
     */
    public static Objective getPowerLevelObjective() {
        if (!Config.getInstance().getPowerLevelTagsEnabled()) {
            Objective objective = MCMMO.p.getServer().getScoreboardManager().getMainScoreboard().getObjective(POWER_OBJECTIVE);

            if (objective != null) {
                objective.unregister();
                MCMMO.p.debug("Removed leftover scoreboard objects from Power Level Tags.");
            }

            return null;
        }

        Objective powerObjective = MCMMO.p.getServer().getScoreboardManager().getMainScoreboard().getObjective(POWER_OBJECTIVE);

        if (powerObjective == null) {
            powerObjective = MCMMO.p.getServer().getScoreboardManager().getMainScoreboard().registerNewObjective(POWER_OBJECTIVE, "dummy");
            powerObjective.setDisplayName(TAG_POWER_LEVEL);
            powerObjective.setDisplaySlot(DisplaySlot.BELOW_NAME);
        }

        return powerObjective;
    }

    private static void changeScoreboard(ScoreboardWrapper wrapper, int displayTime) {
        if (displayTime == -1) {
            wrapper.showBoardWithNoRevert();
        }
        else {
            wrapper.showBoardAndScheduleRevert(displayTime * (long) Misc.TICK_CONVERSION_FACTOR);
        }
    }

    public static boolean isBoardShown(String playerName) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(playerName);
        return wrapper != null && wrapper.isBoardShown();
    }

    public static void clearBoard(String playerName) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(playerName);
        if (wrapper != null) wrapper.tryRevertBoard();
    }

    public static void keepBoard(String playerName) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(playerName);
        if (wrapper != null) wrapper.cancelRevert();
    }

    public static void setRevertTimer(String playerName, int seconds) {
        ScoreboardWrapper wrapper = PLAYER_SCOREBOARDS.get(playerName);
        if (wrapper != null) wrapper.showBoardAndScheduleRevert(seconds * (long) Misc.TICK_CONVERSION_FACTOR);
    }
}
