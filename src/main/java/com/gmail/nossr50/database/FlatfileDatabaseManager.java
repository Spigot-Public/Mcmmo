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
                String replacement = serializeProfile(profile);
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
                    return replacement;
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
            String row = serializeProfile(profile);
            if (rows.put(UserRecords.key(row), row) != null) throw new IOException("Duplicate account in SQL import");
        }
        synchronized (fileWritingLock) {
            users.importRows(rows);
            lastUpdate = 0;
        }
    }

    private String serializeProfile(PlayerProfile profile) {
        String playerName = profile.getPlayerName();
        UUID uuid = profile.getUniqueId();
        StringBuilder writer = new StringBuilder();
        writer.append(playerName).append(":");
        writer.append(profile.getSkillLevel(SkillType.MINING)).append(":");
        writer.append(":");
        writer.append(":");
        writer.append(profile.getSkillXpLevel(SkillType.MINING)).append(":");
        writer.append(profile.getSkillLevel(SkillType.WOODCUTTING)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.WOODCUTTING)).append(":");
        writer.append(profile.getSkillLevel(SkillType.REPAIR)).append(":");
        writer.append(profile.getSkillLevel(SkillType.UNARMED)).append(":");
        writer.append(profile.getSkillLevel(SkillType.HERBALISM)).append(":");
        writer.append(profile.getSkillLevel(SkillType.EXCAVATION)).append(":");
        writer.append(profile.getSkillLevel(SkillType.ARCHERY)).append(":");
        writer.append(profile.getSkillLevel(SkillType.SWORDS)).append(":");
        writer.append(profile.getSkillLevel(SkillType.AXES)).append(":");
        writer.append(profile.getSkillLevel(SkillType.ACROBATICS)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.REPAIR)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.UNARMED)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.HERBALISM)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.EXCAVATION)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.ARCHERY)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.SWORDS)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.AXES)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.ACROBATICS)).append(":");
        writer.append(":");
        writer.append(profile.getSkillLevel(SkillType.TAMING)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.TAMING)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.BERSERK)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.GIGA_DRILL_BREAKER)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.TREE_FELLER)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.GREEN_TERRA)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.SERRATED_STRIKES)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.SKULL_SPLITTER)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.SUPER_BREAKER)).append(":");
        writer.append(FlatfilePreferences.encode(profile.getNotificationPreference(), profile.getAbilityPreference())).append(":");
        writer.append(profile.getSkillLevel(SkillType.FISHING)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.FISHING)).append(":");
        writer.append((int) profile.getAbilityDATS(AbilityType.BLAST_MINING)).append(":");
        writer.append(System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR).append(":");
        MobHealthbarType mobHealthbarType = profile.getMobHealthbarType();
        writer.append(mobHealthbarType == null ? Config.getInstance().getMobHealthbarDefault().toString() : mobHealthbarType.toString()).append(":");
        writer.append(profile.getSkillLevel(SkillType.ALCHEMY)).append(":");
        writer.append(profile.getSkillXpLevel(SkillType.ALCHEMY)).append(":");
        writer.append(uuid != null ? uuid.toString() : "NULL").append(":");
        writer.append(profile.getScoreboardTipsShown()).append(":");
        return writer.toString();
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
            if (skill.isAvailable()) {
                skills.put(skill, getPlayerRank(playerName, playerStatHash.get(skill)));
            }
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
        String[] empty = new String[SCOREBOARD_TIPS + 1];
        Arrays.fill(empty, "0");
        empty[USERNAME] = name;
        empty[2] = empty[3] = empty[23] = empty[FlatfilePreferences.COLUMN] = "";
        empty[LAST_LOGIN] = Long.toString(System.currentTimeMillis() / Misc.TIME_CONVERSION_FACTOR);
        empty[HEALTHBAR] = Config.getInstance().getMobHealthbarDefault().toString();
        empty[UUID_INDEX] = uuid == null ? "NULL" : uuid.toString();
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
                String[] converted = serializeProfile(profile).split(":");
                for (int i = 1; i < fields.length; i++) {
                    if (i == 2 || i == 3 || i == 23 || i == FlatfilePreferences.COLUMN || i == 36 || i == LAST_LOGIN || i == HEALTHBAR
                            || i == UUID_INDEX || i == SCOREBOARD_TIPS || (i >= 26 && i <= 32)) continue;
                    fields[i] = converted[i];
                }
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

        // Filter once per refresh. Do not modify the stored level columns.
        Map<SkillType, List<PlayerStat>> rankings = new EnumMap<SkillType, List<PlayerStat>>(SkillType.class);
        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            if (skill.isAvailable()) {
                rankings.put(skill, new ArrayList<PlayerStat>());
            }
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
                for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
                    int index = getSkillIndex(skill);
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

    private PlayerProfile loadFromLine(String[] character) {
        Map<SkillType, Integer>   skills     = getSkillMapFromLine(character);      // Skill levels
        Map<SkillType, Float>     skillsXp   = new EnumMap<SkillType, Float>(SkillType.class);     // Skill & XP
        Map<AbilityType, Integer> skillsDATS = new EnumMap<AbilityType, Integer>(AbilityType.class); // Ability & Cooldown
        MobHealthbarType mobHealthbarType;
        int scoreboardTipsShown;

        // TODO on updates, put new values in a try{} ?

        skillsXp.put(SkillType.TAMING, (float) Integer.valueOf(character[EXP_TAMING]));
        skillsXp.put(SkillType.MINING, (float) Integer.valueOf(character[EXP_MINING]));
        skillsXp.put(SkillType.REPAIR, (float) Integer.valueOf(character[EXP_REPAIR]));
        skillsXp.put(SkillType.WOODCUTTING, (float) Integer.valueOf(character[EXP_WOODCUTTING]));
        skillsXp.put(SkillType.UNARMED, (float) Integer.valueOf(character[EXP_UNARMED]));
        skillsXp.put(SkillType.HERBALISM, (float) Integer.valueOf(character[EXP_HERBALISM]));
        skillsXp.put(SkillType.EXCAVATION, (float) Integer.valueOf(character[EXP_EXCAVATION]));
        skillsXp.put(SkillType.ARCHERY, (float) Integer.valueOf(character[EXP_ARCHERY]));
        skillsXp.put(SkillType.SWORDS, (float) Integer.valueOf(character[EXP_SWORDS]));
        skillsXp.put(SkillType.AXES, (float) Integer.valueOf(character[EXP_AXES]));
        skillsXp.put(SkillType.ACROBATICS, (float) Integer.valueOf(character[EXP_ACROBATICS]));
        skillsXp.put(SkillType.FISHING, (float) Integer.valueOf(character[EXP_FISHING]));
        skillsXp.put(SkillType.ALCHEMY, (float) Integer.valueOf(character[EXP_ALCHEMY]));

        // Taming - Unused
        skillsDATS.put(AbilityType.SUPER_BREAKER, Integer.valueOf(character[COOLDOWN_SUPER_BREAKER]));
        // Repair - Unused
        skillsDATS.put(AbilityType.TREE_FELLER, Integer.valueOf(character[COOLDOWN_TREE_FELLER]));
        skillsDATS.put(AbilityType.BERSERK, Integer.valueOf(character[COOLDOWN_BERSERK]));
        skillsDATS.put(AbilityType.GREEN_TERRA, Integer.valueOf(character[COOLDOWN_GREEN_TERRA]));
        skillsDATS.put(AbilityType.GIGA_DRILL_BREAKER, Integer.valueOf(character[COOLDOWN_GIGA_DRILL_BREAKER]));
        // Archery - Unused
        skillsDATS.put(AbilityType.SERRATED_STRIKES, Integer.valueOf(character[COOLDOWN_SERRATED_STRIKES]));
        skillsDATS.put(AbilityType.SKULL_SPLITTER, Integer.valueOf(character[COOLDOWN_SKULL_SPLITTER]));
        // Acrobatics - Unused
        skillsDATS.put(AbilityType.BLAST_MINING, Integer.valueOf(character[COOLDOWN_BLAST_MINING]));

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

    private Map<SkillType, Integer> getSkillMapFromLine(String[] character) {
        Map<SkillType, Integer> skills = new EnumMap<SkillType, Integer>(SkillType.class);   // Skill & Level

        skills.put(SkillType.TAMING, Integer.valueOf(character[SKILLS_TAMING]));
        skills.put(SkillType.MINING, Integer.valueOf(character[SKILLS_MINING]));
        skills.put(SkillType.REPAIR, Integer.valueOf(character[SKILLS_REPAIR]));
        skills.put(SkillType.WOODCUTTING, Integer.valueOf(character[SKILLS_WOODCUTTING]));
        skills.put(SkillType.UNARMED, Integer.valueOf(character[SKILLS_UNARMED]));
        skills.put(SkillType.HERBALISM, Integer.valueOf(character[SKILLS_HERBALISM]));
        skills.put(SkillType.EXCAVATION, Integer.valueOf(character[SKILLS_EXCAVATION]));
        skills.put(SkillType.ARCHERY, Integer.valueOf(character[SKILLS_ARCHERY]));
        skills.put(SkillType.SWORDS, Integer.valueOf(character[SKILLS_SWORDS]));
        skills.put(SkillType.AXES, Integer.valueOf(character[SKILLS_AXES]));
        skills.put(SkillType.ACROBATICS, Integer.valueOf(character[SKILLS_ACROBATICS]));
        skills.put(SkillType.FISHING, Integer.valueOf(character[SKILLS_FISHING]));
        skills.put(SkillType.ALCHEMY, Integer.valueOf(character[SKILLS_ALCHEMY]));

        return skills;
    }

    public DatabaseType getDatabaseType() {
        return DatabaseType.FLATFILE;
    }

    @Override
    public void onDisable() { }

    private int getSkillIndex(SkillType skill) {
        switch (skill) {
            case ACROBATICS:
                return SKILLS_ACROBATICS;
            case ALCHEMY:
                return SKILLS_ALCHEMY;
            case ARCHERY:
                return SKILLS_ARCHERY;
            case AXES:
                return SKILLS_AXES;
            case EXCAVATION:
                return SKILLS_EXCAVATION;
            case FISHING:
                return SKILLS_FISHING;
            case HERBALISM:
                return SKILLS_HERBALISM;
            case MINING:
                return SKILLS_MINING;
            case REPAIR:
                return SKILLS_REPAIR;
            case SWORDS:
                return SKILLS_SWORDS;
            case TAMING:
                return SKILLS_TAMING;
            case UNARMED:
                return SKILLS_UNARMED;
            case WOODCUTTING:
                return SKILLS_WOODCUTTING;
            default:
                throw new RuntimeException("Primary Skills only");
            
        }
    }
    
    public static int USERNAME = 0;
    public static int SKILLS_MINING = 1;
    public static int EXP_MINING = 4;
    public static int SKILLS_WOODCUTTING = 5;
    public static int EXP_WOODCUTTING = 6;
    public static int SKILLS_REPAIR = 7;
    public static int SKILLS_UNARMED = 8;
    public static int SKILLS_HERBALISM = 9;
    public static int SKILLS_EXCAVATION = 10;
    public static int SKILLS_ARCHERY = 11;
    public static int SKILLS_SWORDS = 12;
    public static int SKILLS_AXES = 13;
    public static int SKILLS_ACROBATICS = 14;
    public static int EXP_REPAIR = 15;
    public static int EXP_UNARMED = 16;
    public static int EXP_HERBALISM = 17;
    public static int EXP_EXCAVATION = 18;
    public static int EXP_ARCHERY = 19;
    public static int EXP_SWORDS = 20;
    public static int EXP_AXES = 21;
    public static int EXP_ACROBATICS = 22;
    public static int SKILLS_TAMING = 24;
    public static int EXP_TAMING = 25;
    public static int COOLDOWN_BERSERK = 26;
    public static int COOLDOWN_GIGA_DRILL_BREAKER = 27;
    public static int COOLDOWN_TREE_FELLER = 28;
    public static int COOLDOWN_GREEN_TERRA = 29;
    public static int COOLDOWN_SERRATED_STRIKES = 30;
    public static int COOLDOWN_SKULL_SPLITTER = 31;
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
}
