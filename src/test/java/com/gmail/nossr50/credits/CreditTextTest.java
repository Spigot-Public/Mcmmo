package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.skills.SkillType;
import org.junit.Test;
import static org.junit.Assert.*;

public class CreditTextTest {
    private static final CreditText mining =
            new CreditText(null, "Alex", 8, 2, SkillType.MINING, 125, 2000, 25000);

    private String render(String text) {
        return mining.render(CreditText.normalize(text));
    }

    @Test public void acceptExistingLevelCapTypoWithoutChangingNormalText() {
        assertEquals("&7Level: &f125/2000", render("&7Level: &f%level%/cap%"));
        assertEquals("125 / 2000", render("%Level% / Cap%"));
        assertEquals("125/2000", render("%level%/%cap%"));
        assertEquals("125/2000", render(CreditText.normalize("%level%/cap%")));
        assertEquals("cap% and /stats and 100% and %other%", render("cap% and /stats and 100% and %other%"));
    }

    @Test public void supportRepeatedAdjacentAndMixedCaseTokensIncludingMoney() {
        assertEquals("Alex Mining 125/2000 2000 $25,000 8/2",
                render("%Player% %SKILL% %level%/%cAp% %cap% %Price% %credits%/%amount%"));
        assertEquals("2000125", render("%cap%%level%"));
        assertEquals("A $25,000 B $25,000", render("A %price% B %price%"));
        assertEquals("8/2", render("%Credits%/%Amount%"));
    }

    @Test public void followTheSelectedSkillEvenWhenLimitsDiffer() {
        CreditText fishing = new CreditText(null, "Sam", 18, 1, SkillType.FISHING, 9, 750, 0);
        assertEquals("Fishing 9/750", fishing.render("%skill% %level%/%cap%"));
        assertEquals("Mining 125/2000", mining.render("%skill% %level%/%cap%"));
    }

    @Test public void renderTheSameContextInThePrefixAndBodyAndPreserveExclusions() throws Exception {
        String yaml = "messages:\n  Prefix: '&6[%skill% %cap%]  '\n"
                + "  Redeem: '&a%Player% %level%/cap% %credits%'\n"
                + "  InsufficientFunds: '&c%skill% %price% %amount% %level%/%cap%'\n"
                + "  Locked: ''\n";
        CreditSettings settings = new CreditSettings(yaml, yaml);
        assertEquals("§6[Mining 2000] §aAlex 125/2000 8", settings.message("Redeem", mining));
        assertEquals("§cMining $25,000 2 125/2000", settings.message("InsufficientFunds", mining));
        assertEquals("", settings.message("Locked", mining));
    }
}
