package com.gmail.nossr50.database;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.OfflinePlayer;

import com.gmail.nossr50.locale.Diagnostic;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.MobHealthbarType;
import com.gmail.nossr50.datatypes.database.DatabaseType;
import com.gmail.nossr50.datatypes.database.PlayerStat;
import com.gmail.nossr50.datatypes.database.UpgradeType;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.player.PendingProfileSaves;
import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.runnables.database.UUIDUpdateAsyncTask;
import com.gmail.nossr50.util.Misc;


public final class FlatfileDatabaseManager implements DatabaseManager {
    private final HashMap<SkillType, List<PlayerStat>> playerStatHash = new HashMap<SkillType, List<PlayerStat>>();
    private final List<PlayerStat> powerLevels = new ArrayList<PlayerStat>();
    private volatile long lastUpdate = 0;

    private final long UPDATE_WAIT_TIME = 600000L; // 10 minutes
    private final UserFile users;
    private static final Object fileWritingLock = new Object();

    protected FlatfileDatabaseManager() {
        synchronized (fileWritingLock) {
            try {
                users = new UserFile(new File(MCMMO.getUsersFilePath()).toPath());
                checkStructure();
            } catch (IOException e) {
                throw new IllegalStateException("Cannot safely load " + MCMMO.getUsersFilePath()
                        + ". " + e.getMessage() + ". Original data preserved. Check the file before restarting.", e);
            }
        }
        updateLeaderboards();

        if (MCMMO.getUpgradeManager().shouldUpgrade(UpgradeType.ADD_UUIDS)) {
            new UUIDUpdateAsyncTask(MCMMO.p, getStoredUsers()).runTaskAsynchronously(MCMMO.p);
        }
    }

    public void purgePowerlessUsers() {
        purge(false);
    }

    public void purgeOldUsers() {
        purge(true);
    }

    private void purge(boolean byAge) {
        MCMMO.p.getLogger().info(byAge ? Diagnostic.DATABASE_PURGE_OLD.text() : Diagnostic.DATABASE_PURGE_POWERLESS.text());
        long now = System.currentTimeMillis();
        int[] removed = {0};
        PurgeProtection protectedUsers = PurgeProtection.snapshot();
        synchronized (fileWritingLock) {
            try {
                users.rewrite((line, number) -> {
                    String[] fields = line.split(":");
                    if (protectedUsers.contains(fields[USERNAME], fields[UUID_INDEX])) return line;
                    if (byAge) {
                        long last = Long.parseLong(fields[LAST_LOGIN]);
                        // Older purge jobs sometimes wrote milliseconds instead of seconds.
                        if (last > 0 && last < 100000000000L) last *= Misc.TIME_CONVERSION_FACTOR;
                        if (last == 0) {
                            OfflinePlayer player = MCMMO.p.getServer().getOfflinePlayer(fields[USERNAME]);
                            last = player.getLastPlayed();
                            fields[LAST_LOGIN] = String.valueOf(last / Misc.TIME_CONVERSION_FACTOR);
                            line = UserRecords.serialize(fields);
                        }
                        if (last <= 0 || now - last <= PURGE_TIME) return line;
                    } else {
                        for (int level : getSkillMapFromLine(fields).values()) {
                            if (level != 0) return line;
                        }
                    }
                    removed[0]++;
                    return null;
                }, null, true);
            } catch (IOException e) {
                reportFailure(e);
                return;
            }
        }
        if (removed[0] > 0) lastUpdate = 0;
        MCMMO.p.getLogger().info(Diagnostic.DATABASE_PURGED.format(String.valueOf(removed[0])));
    }

    private void reportFailure(Exception e) {
        MCMMO.p.getLogger().severe(Diagnostic.DATABASE_READ_FAILED.format(MCMMO.getUsersFilePath(), e.toString()));
    }

    public boolean removeUser(String playerName) {
        if (!PendingProfileSaves.flush(playerName, null)) return false;
        boolean[] found = {false};
        synchronized (fileWritingLock) {
            try {
                users.rewrite((line, number) -> {
                    if (!line.split(":", 2)[USERNAME].equalsIgnoreCase(playerName)) return line;
                    if (found[0]) throw UserRecords.invalid(number, "ambiguous player name");
                    found[0] = true;
                    return null;
                }, null, false);
            } catch (IOException e) {
                reportFailure(e);
                return false;
            }
        }
        if (found[0]) {
            lastUpdate = 0;
            Misc.profileCleanup(playerName);
        }
        return found[0];
    }

    public boolean saveUser(PlayerProfile profile) {
        String playerName = profile.getPlayerName();
        UUID uuid = profile.getUniqueId();
        if (!UserRecords.validName(playerName)) return false;
        synchronized (fileWritingLock) {
            try {
                boolean[] found = {false};
                String[] replacement = profileFields(profile);
                users.rewrite((line, number) -> {
                    String[] fields = line.split(":");
                    String id = fields[UUID_INDEX];
                    boolean legacy = id.equals("NULL");
                    boolean sameName = fields[USERNAME].equalsIgnoreCase(playerName);
                    if (uuid == null && !legacy && sameName) {
                        throw UserRecords.invalid(number, "cannot save an unidentified player over a UUID account");
                    }
                    if (!(legacy ? sameName : uuid != null && id.equalsIgnoreCase(uuid.toString()))) return line;
                    if (found[0]) throw UserRecords.invalid(number, "multiple matching accounts for " + playerName);
                    found[0] = true;
                    return UserRecords.merge(fields, replacement);
                }, null, false);
                if (!found[0]) MCMMO.p.getLogger().warning(Diagnostic.DATABASE_USER_MISSING.format(playerName));
                return found[0];
            } catch (Exception e) {
                MCMMO.p.getLogger().log(java.util.logging.Level.SEVERE, Diagnostic.DATABASE_SAVE_FAILED.format(playerName), e);
                return false;
            }
        }
    }

    /** SQL imports are one validated, atomic rewrite, not one rewrite per account. */
    void importProfiles(Iterable<PlayerProfile> profiles) throws IOException {
        Map<String, String> rows = new LinkedHashMap<>();
        for (PlayerProfile profile : profiles) {
            if (!UserRecords.validName(profile.getPlayerName())) throw new IOException("Invalid account name");
            String row = UserRecords.serialize(profileFields(profile));
            if (rows.put(UserRecords.key(row), row) != null) throw new IOException("Duplicate account in SQL import");
        }
        synchronized (fileWritingLock) {
            users.importRows(rows);
            lastUpdate = 0;
        }
    }

    // mcmmo.users has a stable 43-column layout. Only write mapped columns.
    // A new account starts with zeros in the reserved numeric slots.
    private static String[] newFields(String name, UUID uuid, MobHealthbarType healthbar) {
        String[] fields = new String[SCOREBOARD_TIPS + 1];
        Arrays.fill(fields, "0");
        fields[USERNAME] = name;
        fields[2] = fields[3] = fields[23] = fields[FlatfilePreferences.COLUMN] = "";
        fields[LAST_LOGIN] = Long.toString(System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR);
        fields[HEALTHBAR] = (healthbar == null ? Config.getInstance().getMobHealthbarDefault() : healthbar).name();
        fields[UUID_INDEX] = uuid == null ? "NULL" : uuid.toString();
        return fields;
    }

    static String[] profileFields(PlayerProfile profile) {
        String[] fields = newFields(profile.getPlayerName(), profile.getUniqueId(), profile.getMobHealthbarType());
        writeSkillValues(profile, fields);
        for (Map.Entry<AbilityType, Integer> column : COOLDOWNS.entrySet()) {
            fields[column.getValue()] = Long.toString(profile.getAbilityDATS(column.getKey()));
        }
        fields[FlatfilePreferences.COLUMN] = FlatfilePreferences.encode(profile.getNotificationPreference(), profile.getAbilityPreference());
        fields[SCOREBOARD_TIPS] = Integer.toString(profile.getScoreboardTipsShown());
        return fields;
    }

    static void writeSkillValues(PlayerProfile profile, String[] fields) {
        for (SkillColumns columns : SKILLS) {
            fields[columns.level] = Integer.toString(profile.getSkillLevel(columns.skill));
            fields[columns.xp] = Integer.toString(profile.getSkillXpLevel(columns.skill));
        }
    }

    public synchronized List<PlayerStat> readLeaderboard(SkillType skill, int pageNumber, int statsPerPage) {
        updateLeaderboards();
        List<PlayerStat> statsList = skill == null ? powerLevels : playerStatHash.get(skill);
        if (statsList == null) {
            return Collections.emptyList();
        }
        if (statsPerPage <= 0) return Collections.emptyList();
        long start = (long) (Math.max(pageNumber, 1) - 1) * statsPerPage;
        if (start >= statsList.size()) return Collections.emptyList();
        return new ArrayList<>(statsList.subList((int) start, (int) Math.min(start + statsPerPage, statsList.size())));
    }

    public synchronized Map<SkillType, Integer> readRank(String playerName) {
        updateLeaderboards();

        Map<SkillType, Integer> skills = new HashMap<SkillType, Integer>();

        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            skills.put(skill, getPlayerRank(playerName, playerStatHash.get(skill)));
        }

        skills.put(null, getPlayerRank(playerName, powerLevels));

        return skills;
    }

    public void newUser(String playerName, UUID uuid) {
        synchronized (fileWritingLock) {
            try {
                insertUser(playerName, uuid);
            } catch (IOException e) {
                reportFailure(e);
            }
        }
    }

    private void insertUser(String name, UUID uuid) throws IOException {
        if (!UserRecords.validName(name)) throw new IOException("Invalid MCMMO username");
        String[] empty = newFields(name, uuid, null);
        users.rewrite((line, number) -> {
            String[] row = line.split(":");
            boolean sameName = name.equalsIgnoreCase(row[USERNAME]);
            if ((sameName && (uuid == null || row[UUID_INDEX].equals("NULL")))
                    || (uuid != null && row[UUID_INDEX].equalsIgnoreCase(uuid.toString()))) {
                throw UserRecords.invalid(number, "player already exists");
            }
            return line;
        }, UserRecords.serialize(empty), false);
    }

    @Deprecated
    public PlayerProfile loadPlayerProfile(String playerName, boolean create) {
        return loadPlayerProfile(playerName, null, create);
    }

    public PlayerProfile loadPlayerProfile(UUID uuid) {
        return loadPlayerProfile("", uuid, false);
    }

    public PlayerProfile loadPlayerProfile(String playerName, UUID uuid, boolean create) {
        if (!PendingProfileSaves.flush(playerName, uuid)) return new PlayerProfile(playerName, uuid);
        synchronized (fileWritingLock) {
            try {
                String[] match = null;
                try (BufferedReader in = this.users.open()) {
                    String line;
                    while ((line = in.readLine()) != null) {
                        String[] row = line.split(":");
                        boolean legacy = row[UUID_INDEX].equals("NULL");
                        boolean matches = (legacy || uuid == null) ? row[USERNAME].equalsIgnoreCase(playerName)
                                : row[UUID_INDEX].equalsIgnoreCase(uuid.toString());
                        if (!matches) continue;
                        if (match != null) throw new IOException("Ambiguous account for " + playerName);
                        match = row;
                        if (uuid != null && !legacy && (playerName.isEmpty() || row[USERNAME].equalsIgnoreCase(playerName))) break;
                    }
                }
                if (match != null) {
                    if (create && uuid != null && UserRecords.validName(playerName)) match[USERNAME] = playerName;
                    return loadFromLine(match);
                }
                if (create) {
                    insertUser(playerName, uuid);
                    return uuid == null ? new PlayerProfile(playerName, true) : new PlayerProfile(playerName, uuid, true);
                }
            } catch (Exception e) {
                reportFailure(e);
            }
        }
        return uuid == null ? new PlayerProfile(playerName) : new PlayerProfile(playerName, uuid);
    }

    public void convertUsers(DatabaseManager destination) {
        int converted = 0;
        long start = System.currentTimeMillis();
        synchronized (fileWritingLock) {
            try (BufferedReader in = users.open()) {
                String line;
                while ((line = in.readLine()) != null) {
                    if (!destination.saveUser(loadFromLine(line.split(":")))) {
                        throw new IOException("The destination rejected record " + (converted + 1));
                    }
                    Misc.printProgress(++converted, progressInterval, start);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Unable to convert mcmmo.users", e);
            }
        }
    }

    /** Convert the whole flat file in a single commit, preserving identity and last login. */
    public void convertExperience(java.util.function.Consumer<PlayerProfile> change) throws IOException {
        synchronized (fileWritingLock) {
            users.rewrite((line, number) -> {
                String[] fields = line.split(":");
                PlayerProfile profile = loadFromLine(fields);
                change.accept(profile);
                writeSkillValues(profile, fields);
                return UserRecords.serialize(fields);
            }, null, true);
        }
    }

    public boolean saveUserUUID(String userName, UUID uuid) {
        if (uuid == null || !UserRecords.validName(userName)) return false;
        Map<String, UUID> single = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        single.put(userName, uuid);
        return updateIds(single, true);
    }

    public boolean saveUserUUIDs(Map<String, UUID> fetchedUUIDs) {
        return updateIds(fetchedUUIDs, false);
    }

    private boolean updateIds(Map<String, UUID> ids, boolean single) {
        synchronized (fileWritingLock) {
            try {
                UserRecords records = new UserRecords(Config.getInstance().getMobHealthbarDefault().name());
                int[] count = {0};
                users.rewrite((line, number) -> {
                    String[] fields = line.split(":");
                    UUID id = ids.get(fields[USERNAME]);
                    if (id != null && fields[UUID_INDEX].equals("NULL")) {
                        fields[UUID_INDEX] = id.toString();
                        line = UserRecords.serialize(fields);
                        count[0]++;
                    } else if (single && id != null && fields[UUID_INDEX].equalsIgnoreCase(id.toString())) {
                        count[0]++;
                    }
                    records.identity(fields, number);
                    return line;
                }, null, true);
                if (!single) MCMMO.p.getLogger().info(Diagnostic.DATABASE_BATCH_SAVED.format(String.valueOf(count[0])));
                return !single || count[0] == 1;
            } catch (IOException e) {
                reportFailure(e);
                return false;
            }
        }
    }

    public List<String> getStoredUsers() {
        List<String> names = new ArrayList<>();
        synchronized (fileWritingLock) {
            try (BufferedReader in = users.open()) {
                String line;
                while ((line = in.readLine()) != null) names.add(line.split(":", 2)[USERNAME]);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + MCMMO.getUsersFilePath(), e);
            }
        }
        return names;
    }

    /**
     * Update the leader boards.
     */
    private void updateLeaderboards() {
        // Only update FFS leaderboards every 10 minutes.. this puts a lot of strain on the server (depending on the size of the database) and should not be done frequently
        if (System.currentTimeMillis() < lastUpdate + UPDATE_WAIT_TIME) {
            return;
        }

        String usersFilePath = MCMMO.getUsersFilePath();
        long started = System.currentTimeMillis();
        List<PlayerStat> totals = new ArrayList<>();

        // Build rankings only for the current primary skills.
        Map<SkillType, List<PlayerStat>> rankings = new EnumMap<SkillType, List<PlayerStat>>(SkillType.class);
        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            rankings.put(skill, new ArrayList<PlayerStat>());
        }

        BufferedReader in = null;
        String playerName = null;
        // Read from the FlatFile database and fill our arrays with information
        synchronized (fileWritingLock) {
            try {
                in = this.users.open();
                String line;

                while ((line = in.readLine()) != null) {
                    String[] data = line.split(":");
                    playerName = data[USERNAME];
                    int powerLevel = 0;

                    Map<SkillType, Integer> skills = getSkillMapFromLine(data);

                    for (Map.Entry<SkillType, List<PlayerStat>> entry : rankings.entrySet()) {
                        powerLevel += putStat(entry.getValue(), playerName, skills.get(entry.getKey()));
                    }

                    putStat(totals, playerName, powerLevel);
                }
            }
            catch (Exception e) {
                MCMMO.p.getLogger().severe(Diagnostic.DATABASE_USER_READ_FAILED.format(usersFilePath, playerName, e.toString()));
                return;
            }
            finally {
                if (in != null) {
                    try {
                        in.close();
                    }
                    catch (IOException e) {
                        // Ignore
                    }
                }
            }
        }

        SkillComparator c = new SkillComparator();

        for (List<PlayerStat> ranking : rankings.values()) {
            Collections.sort(ranking, c);
        }
        Collections.sort(totals, c);
        powerLevels.clear();
        powerLevels.addAll(totals);
        playerStatHash.clear();
        playerStatHash.putAll(rankings);
        lastUpdate = started;
    }

    /**
     * Checks that the file is present and valid
     */
    private void checkStructure() throws IOException {
        Config config = Config.getInstance();
        UserRecords records = new UserRecords(config.getMobHealthbarDefault().name());
        boolean truncate = config.getTruncateSkills();
        users.rewrite((line, number) -> {
            if (line.isEmpty()) return null;
            String[] fields = records.parse(line, number);
            if (truncate) {
                for (SkillColumns columns : SKILLS) {
                    SkillType skill = columns.skill;
                    int index = columns.level;
                    int cap = config.getLevelCap(skill);
                    if (Integer.parseInt(fields[index]) > cap) {
                        MCMMO.p.getLogger().warning(Diagnostic.DATABASE_LIMIT_SKILL.format(skill.getName(), fields[USERNAME]));
                        fields[index] = Integer.toString(cap);
                    }
                }
            }
            return UserRecords.serialize(fields);
        }, null, true);

        for (UpgradeType upgrade : new UpgradeType[]{UpgradeType.ADD_FISHING, UpgradeType.ADD_BLAST_MINING_COOLDOWN,
                UpgradeType.ADD_SQL_INDEXES, UpgradeType.ADD_MOB_HEALTHBARS,
                UpgradeType.DROP_SPOUT, UpgradeType.ADD_ALCHEMY}) {
            MCMMO.getUpgradeManager().setUpgradeCompleted(upgrade);
        }
    }

    private Integer getPlayerRank(String playerName, List<PlayerStat> statsList) {
        if (statsList == null) {
            return null;
        }

        int currentPos = 1;

        for (PlayerStat stat : statsList) {
            if (stat.name.equalsIgnoreCase(playerName)) {
                return currentPos;
            }

            currentPos++;
        }

        return null;
    }

    private int putStat(List<PlayerStat> statList, String playerName, int statValue) {
        statList.add(new PlayerStat(playerName, statValue));
        return statValue;
    }

    private class SkillComparator implements Comparator<PlayerStat> {
        @Override
        public int compare(PlayerStat o1, PlayerStat o2) {
            return Integer.compare(o2.statVal, o1.statVal);
        }
    }

    static PlayerProfile loadFromLine(String[] character) {
        Map<SkillType, Integer>   skills     = getSkillMapFromLine(character);      // Skill levels
        Map<SkillType, Float>     skillsXp   = new EnumMap<SkillType, Float>(SkillType.class);     // Skill & XP
        Map<AbilityType, Integer> skillsDATS = new EnumMap<AbilityType, Integer>(AbilityType.class); // Ability & Cooldown
        MobHealthbarType mobHealthbarType;
        int scoreboardTipsShown;

        for (SkillColumns columns : SKILLS) {
            skillsXp.put(columns.skill, (float) Integer.parseInt(character[columns.xp]));
        }
        for (Map.Entry<AbilityType, Integer> column : COOLDOWNS.entrySet()) {
            skillsDATS.put(column.getKey(), Integer.valueOf(character[column.getValue()]));
        }

        try {
            mobHealthbarType = MobHealthbarType.valueOf(character[HEALTHBAR]);
        }
        catch (Exception e) {
            mobHealthbarType = Config.getInstance().getMobHealthbarDefault();
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(character[UUID_INDEX]);
        }
        catch (Exception e) {
            uuid = null;
        }

        try {
            scoreboardTipsShown = Integer.valueOf(character[SCOREBOARD_TIPS]);
        }
        catch (Exception e) {
            scoreboardTipsShown = 0;
        }

        FlatfilePreferences preferences = FlatfilePreferences.decode(character[FlatfilePreferences.COLUMN]);
        return new PlayerProfile(character[USERNAME], uuid, skills, skillsXp, skillsDATS, mobHealthbarType,
                scoreboardTipsShown, preferences.notifications, preferences.abilities);
    }

    static Map<SkillType, Integer> getSkillMapFromLine(String[] character) {
        Map<SkillType, Integer> skills = new EnumMap<SkillType, Integer>(SkillType.class);   // Skill & Level

        for (SkillColumns columns : SKILLS) {
            skills.put(columns.skill, Integer.valueOf(character[columns.level]));
        }
        return skills;
    }

    public DatabaseType getDatabaseType() {
        return DatabaseType.FLATFILE;
    }

    @Override
    public void onDisable() { }

    public static int USERNAME = 0;
    public static int SKILLS_MINING = 1;
    public static int EXP_MINING = 4;
    public static int SKILLS_WOODCUTTING = 5;
    public static int EXP_WOODCUTTING = 6;
    public static int SKILLS_REPAIR = 7;
    public static int SKILLS_HERBALISM = 9;
    public static int SKILLS_EXCAVATION = 10;
    public static int SKILLS_ACROBATICS = 14;
    public static int EXP_REPAIR = 15;
    public static int EXP_HERBALISM = 17;
    public static int EXP_EXCAVATION = 18;
    public static int EXP_ACROBATICS = 22;
    public static int SKILLS_TAMING = 24;
    public static int EXP_TAMING = 25;
    public static int COOLDOWN_GIGA_DRILL_BREAKER = 27;
    public static int COOLDOWN_TREE_FELLER = 28;
    public static int COOLDOWN_GREEN_TERRA = 29;
    public static int COOLDOWN_SUPER_BREAKER = 32;
    public static int SKILLS_FISHING = 34;
    public static int EXP_FISHING = 35;
    public static int COOLDOWN_BLAST_MINING = 36;
    public static int LAST_LOGIN = 37;
    public static int HEALTHBAR = 38;
    public static int SKILLS_ALCHEMY = 39;
    public static int EXP_ALCHEMY = 40;
    public static int UUID_INDEX = 41;
    public static int SCOREBOARD_TIPS = 42;

    private static final class SkillColumns {
        final SkillType skill;
        final int level;
        final int xp;

        SkillColumns(SkillType skill, int level, int xp) {
            this.skill = skill;
            this.level = level;
            this.xp = xp;
        }
    }

    private static final SkillColumns[] SKILLS = {
        new SkillColumns(SkillType.MINING, SKILLS_MINING, EXP_MINING),
        new SkillColumns(SkillType.WOODCUTTING, SKILLS_WOODCUTTING, EXP_WOODCUTTING),
        new SkillColumns(SkillType.REPAIR, SKILLS_REPAIR, EXP_REPAIR),
        new SkillColumns(SkillType.HERBALISM, SKILLS_HERBALISM, EXP_HERBALISM),
        new SkillColumns(SkillType.EXCAVATION, SKILLS_EXCAVATION, EXP_EXCAVATION),
        new SkillColumns(SkillType.ACROBATICS, SKILLS_ACROBATICS, EXP_ACROBATICS),
        new SkillColumns(SkillType.TAMING, SKILLS_TAMING, EXP_TAMING),
        new SkillColumns(SkillType.FISHING, SKILLS_FISHING, EXP_FISHING),
        new SkillColumns(SkillType.ALCHEMY, SKILLS_ALCHEMY, EXP_ALCHEMY),
    };

    private static final Map<AbilityType, Integer> COOLDOWNS = new EnumMap<>(AbilityType.class);

    static {
        COOLDOWNS.put(AbilityType.GIGA_DRILL_BREAKER, COOLDOWN_GIGA_DRILL_BREAKER);
        COOLDOWNS.put(AbilityType.TREE_FELLER, COOLDOWN_TREE_FELLER);
        COOLDOWNS.put(AbilityType.GREEN_TERRA, COOLDOWN_GREEN_TERRA);
        COOLDOWNS.put(AbilityType.SUPER_BREAKER, COOLDOWN_SUPER_BREAKER);
        COOLDOWNS.put(AbilityType.BLAST_MINING, COOLDOWN_BLAST_MINING);
    }
}
