package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.util.StringUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import com.google.common.io.ByteStreams;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;
import static org.junit.Assert.*;

public class SkillPurchasesTest {
    private String menu() throws Exception {
        try (InputStream source = getClass().getResourceAsStream("/Credits.yml")) {
            assertNotNull(source);
            return new String(ByteStreams.toByteArray(source), StandardCharsets.UTF_8);
        }
    }

    @Test public void pricesOnlyComeFromCreditsFile() throws Exception {
        YamlConfiguration data = new YamlConfiguration();
        try (InputStream source = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(source);
            data.load(new InputStreamReader(source, StandardCharsets.UTF_8));
        }
        assertTrue(data.getBoolean("Skill_Unlocks.Enabled"));
        assertFalse(data.contains("Skill_Unlocks.Purchases_Enabled"));
        assertFalse(data.contains("Skill_Unlocks.Prices"));
        String text = menu();
        CreditSettings settings = new CreditSettings(text, text);
        Map<SkillType, Long> prices = SkillPurchases.readPrices(settings.values(), warning -> fail(warning));
        assertEquals(9, prices.size());
        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            String name = StringUtils.getCapitalized(skill.name());
            assertEquals(Long.valueOf(25000), prices.get(skill));
            assertEquals(2000, data.getInt("Skills." + name + ".Level_Cap"));
        }
        assertEquals("§8[§3MCMMO§8] §cThat skill is currently locked", settings.message("Locked", "", 0));
        assertEquals("§8[§3MCMMO§8] §cYou have cancelled credit redeeming", settings.message("Cancelled", "", 0));
        assertEquals("", settings.message("Pending", "", 0));
        assertEquals("", settings.message("BalanceLimit", "", 0));
        assertEquals(15.0, data.getDouble("Head_Rewards.Percentage"), 0.0);
    }

    @Test public void missingZeroAndInvalidPricesCannotEnableAnUnintendedCharge() throws Exception {
        String defaults = menu();
        String minimal = "messages: {}\n";
        List<String> warnings = new ArrayList<>();
        CreditSettings legacy = new CreditSettings(minimal, defaults);
        assertTrue(SkillPurchases.readPrices(legacy.values(), warnings::add).isEmpty());
        assertTrue(warnings.isEmpty());
        CreditSettings some = new CreditSettings(minimal + "Prices:\n  Mining: 0\n  Repair: -1\n  Alchemy: 2.75\n"
                + "  OTHER: 4\n  Fishing: 22\n  fishing: 100\n  WoodCutting: 777\n  Smelting: 100\n", defaults);
        Map<SkillType, Long> prices = SkillPurchases.readPrices(some.values(), warnings::add);
        assertEquals(5, warnings.size());
        assertEquals(1, prices.size());
        assertEquals(Long.valueOf(777), prices.get(SkillType.WOODCUTTING));
    }

    @Test public void priceIsAWholeAmountAndDisplayedWithUsGrouping() {
        assertEquals("$25,000", SkillPurchases.format(SkillPurchases.parse(25000)));
        assertEquals("$125,670", SkillPurchases.format(SkillPurchases.parse(125670L)));
        assertEquals("", SkillPurchases.format(SkillPurchases.parse(0)));
        for (Object bad : new Object[] { null, "25000", 123.5, -1, true, Long.MAX_VALUE, 9007199254740992L }) {
            assertEquals(-1, SkillPurchases.parse(bad));
            assertEquals("", SkillPurchases.format(SkillPurchases.parse(bad)));
        }
    }
}
