package com.gmail.nossr50.locale;

import org.junit.Test;
import static org.junit.Assert.*;

public class DiagnosticTest {
    @Test public void allTemplatesFormatWithoutMissingArguments() {
        assertEquals(139, Diagnostic.values().length);
        for (Diagnostic message : Diagnostic.values()) {
            String expanded = message.format("Alpha", "Bravo", "Charlie");
            assertFalse(message.name(), expanded.trim().isEmpty());
            assertFalse(message.name(), expanded.contains("{") || expanded.contains("}"));
            assertFalse(message.name(), expanded.startsWith("!Console."));
        }
    }

    @Test public void keepFileNamesAndErrorTextLiteral() {
        assertEquals("Could not save O'Neil.yml. Missing {0}",
                Diagnostic.FORMULA_SAVE_FAILED.format("O'Neil.yml", "Missing {0}"));
        assertEquals("Skill.Enabled must be true or false.",
                Diagnostic.VALIDATION_BOOLEAN.format("Skill.Enabled"));
        assertEquals("General.Save_Interval should be greater than 0!",
                Diagnostic.VALIDATION_GREATER_THAN.format("General.Save_Interval", "0"));
    }

    @Test public void staffAlertKeepsPrefixPlayerNameAndBuiltInTranslations() {
        String english = "§4[A]§c MCMMO was unable to load the player data for §eTestQA§c. §dPlease inspect your database setup.";
        assertEquals("§6[QA] " + english, MessageStyle.adminProfileFailure("§6[QA]  ", "en", "TestQA"));
        assertEquals(english, MessageStyle.adminProfileFailure("", "de", "TestQA"));
        assertTrue(MessageStyle.adminProfileFailure("", "fr", "TestQA").contains("données du joueur §eTestQA"));
        assertTrue(MessageStyle.adminProfileFailure("", "ko", "TestQA").contains("§eTestQA§c 플레이어"));
    }
}
