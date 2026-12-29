package com.gmail.nossr50.database;

import java.util.Map;
import java.util.UUID;

import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import org.junit.Test;

import static org.junit.Assert.*;

public class SkillStorageTest {
    private static final int[] RESERVED = {8, 11, 12, 13, 16, 19, 20, 21, 26, 30, 31};

    private String[] account() throws Exception {
        String[] fields = new String[43];
        for (int i = 0; i < fields.length; i++) fields[i] = String.valueOf(i + 100);
        fields[0] = "Alice";
        fields[33] = "prefs=10";
        fields[37] = "1699999999";
        fields[38] = "HEARTS";
        fields[41] = UUID.randomUUID().toString();
        return new UserRecords("BAR").parse(UserRecords.serialize(fields), 1);
    }

    @Test public void legacyColumnsNeverContributeToProgression() throws Exception {
        String[] original = account();
        Map<SkillType, Integer> levels = FlatfileDatabaseManager.getSkillMapFromLine(original);
        assertEquals(9, levels.size());
        assertTrue(levels.keySet().containsAll(SkillType.NON_CHILD_SKILLS));
        assertEquals(1043, levels.values().stream().mapToInt(Integer::intValue).sum());
        String[] changed = original.clone();
        for (int column : RESERVED) changed[column] = "50000";
        assertEquals(levels, FlatfileDatabaseManager.getSkillMapFromLine(changed));

        PlayerProfile profile = FlatfileDatabaseManager.loadFromLine(changed);
        verify(profile, SkillType.MINING, 1, 4);
        verify(profile, SkillType.WOODCUTTING, 5, 6);
        verify(profile, SkillType.REPAIR, 7, 15);
        verify(profile, SkillType.HERBALISM, 9, 17);
        verify(profile, SkillType.EXCAVATION, 10, 18);
        verify(profile, SkillType.ACROBATICS, 14, 22);
        verify(profile, SkillType.TAMING, 24, 25);
        verify(profile, SkillType.FISHING, 34, 35);
        verify(profile, SkillType.ALCHEMY, 39, 40);
        assertEquals(127, profile.getAbilityDATS(AbilityType.GIGA_DRILL_BREAKER));
        assertEquals(128, profile.getAbilityDATS(AbilityType.TREE_FELLER));
        assertEquals(129, profile.getAbilityDATS(AbilityType.GREEN_TERRA));
        assertEquals(132, profile.getAbilityDATS(AbilityType.SUPER_BREAKER));
        assertEquals(136, profile.getAbilityDATS(AbilityType.BLAST_MINING));
    }

    private void verify(PlayerProfile profile, SkillType skill, int levelColumn, int xpColumn) {
        assertEquals(100 + levelColumn, profile.getSkillLevel(skill));
        assertEquals(100 + xpColumn, profile.getSkillXpLevel(skill));
    }

    @Test public void saveKeepsOriginalColumnsAndPreferencesButFreshAccountsStartEmpty() throws Exception {
        String[] original = account();
        PlayerProfile profile = FlatfileDatabaseManager.loadFromLine(original);
        assertEquals(Boolean.TRUE, profile.getNotificationPreference());
        assertEquals(Boolean.FALSE, profile.getAbilityPreference());
        assertEquals(142, profile.getScoreboardTipsShown());
        String[] fields = FlatfileDatabaseManager.profileFields(profile);
        assertEquals(43, fields.length);
        for (int column : RESERVED) assertEquals("0", fields[column]);
        String row = UserRecords.merge(original, fields);
        original[37] = fields[37]; // A save refreshes last login.
        assertArrayEquals(original, new UserRecords("BAR").parse(row, 1));
    }

    @Test public void experienceConversionOnlyChangesMappedFields() throws Exception {
        String[] original = account();
        PlayerProfile profile = FlatfileDatabaseManager.loadFromLine(original);
        profile.setSkillXpLevel(SkillType.ALCHEMY, 555.75f);
        String[] result = original.clone();
        FlatfileDatabaseManager.writeSkillValues(profile, result);
        original[40] = "555";
        assertArrayEquals(original, result);
    }
}
