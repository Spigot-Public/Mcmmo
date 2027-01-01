package com.gmail.nossr50.credits;

import com.google.common.io.ByteStreams;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.Test;

import static org.junit.Assert.*;

public class CreditSettingsTest {
    private String defaults() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/Credits.yml")) {
            assertNotNull(stream);
            return new String(ByteStreams.toByteArray(stream), StandardCharsets.UTF_8);
        }
    }

    @Test public void exactAmountsAndNoFloatingPointConversions() {
        for (String value : new String[] {"", "0", "000", "-2", "+2", "3.0", "1e6", "1 2", " 8",
                "１２", "9223372036854775808", "99999999999999999999999999"}) {
            assertEquals(value, 0, CreditsCommand.amount(value));
        }
        assertEquals(1, CreditsCommand.amount("01"));
        assertEquals(23, CreditsCommand.amount("23"));
        assertEquals(Long.MAX_VALUE, CreditsCommand.amount(Long.toString(Long.MAX_VALUE)));
    }

    @Test public void mixedOrNonNumericInputUsesMustBeNumber() throws Exception {
        String source = defaults();
        CreditSettings settings = new CreditSettings(source, source);
        for (String input : new String[] {"", "abc", "12abc", "a7", "6z9", "2!", "4 5", "100 credits",
                "1,000", "3.4.5", "1e3", "1_0", "3/4", "+", "-", ".", "--5", "NaN", "１２", "9223372036854775808z"}) {
            assertEquals(input, 0L, CreditsCommand.amount(input));
            String key = CreditsCommand.amountError(input);
            assertEquals(input, "MustBeNumber", key);
            assertEquals(input, "§c§l[!] §cThe amount must be a number", settings.message(key, "", 0));
        }
    }

    @Test public void invalidNumericAmountsStillUseThePositiveIntegerMessage() throws Exception {
        String source = defaults();
        CreditSettings settings = new CreditSettings(source, source);
        for (String input : new String[] {"0", "000", "-1", "+2", "1.5", "-0.5", ".5", "3.", "9223372036854775808",
                "99999999999999999999"}) {
            assertEquals(input, 0L, CreditsCommand.amount(input));
            String key = CreditsCommand.amountError(input);
            assertEquals(input, "NumberInteger", key);
            assertEquals(input, "§c§l[!] §cThat amount must be a positive integer", settings.message(key, "", 0));
        }
    }

    @Test public void invalidTextCanBeCustomizedMutedOrOmittedInOlderFiles() throws Exception {
        String source = defaults();
        String key = CreditsCommand.amountError("4a");
        CreditSettings custom = new CreditSettings("messages:\n  Prefix: '&d[Shop]'\n  MustBeNumber: '&cDigits only'\n", source);
        assertEquals("§cDigits only", custom.message(key, "", 0));
        CreditSettings muted = new CreditSettings("messages:\n  MustBeNumber: ''\n", source);
        assertEquals("", muted.message(key, "", 0));
        CreditSettings older = new CreditSettings("messages:\n  NumberInteger: '&aInteger only'\n", source);
        assertEquals("§c§l[!] §cThe amount must be a number", older.message(key, "", 0));
        assertEquals("§aInteger only", older.message("NumberInteger", "", 0));
        reject("messages:\n  MustBeNumber: false\n", "messages.MustBeNumber");
    }

    @Test public void cancellationConfirmationWorksWithOlderCustomAndMutedMessages() throws Exception {
        String text = defaults();
        CreditSettings older = new CreditSettings("messages:\n  Prefix: '&d[Shop]'\n", text);
        assertEquals("§d[Shop] §cYou have cancelled credit redeeming", older.message("Cancelled", "Alex", 0));
        CreditSettings custom = new CreditSettings("messages:\n  Cancelled: '&eCancelled for %player%'\n", text);
        assertEquals("§eCancelled for Alex", custom.message("Cancelled", "Alex", 0));
        CreditSettings muted = new CreditSettings("messages:\n  Prefix: '&d[Shop]'\n  Cancelled: ''\n", text);
        assertEquals("", muted.message("Cancelled", "Alex", 0));
        reject("messages:\n  Cancelled: false\n", "messages.Cancelled");
    }

    @Test public void bundledConfigKeepsTheTwoDifferentDeductionMessages() throws Exception {
        String text = defaults();
        CreditSettings settings = new CreditSettings(text, text);
        assertEquals("§8[§3MCMMO§8] §cYou took 2 credits from Alex", settings.message("CreditsTaken", "Alex", 2));
        assertEquals("§8§l- §c2 MCMMO Credits", settings.message("CreditsRemoved", "Alex", 2));
        assertEquals("§8[§3MCMMO§8] §aAlex §fhas 11 credits", settings.message("OthersBalance", "Alex", 11));
        assertEquals("§8[§3MCMMO§8] §aSpecify an amount of credits you want to add §c[Click to cancel]",
                settings.message("Redeem", "Alex", 1));
    }

    @Test public void insufficientTargetCreditsHaveASeparateUnprefixedMessage() throws Exception {
        String text = defaults();
        CreditSettings settings = new CreditSettings(text, text);
        String target = "§c§l[!] §cThe target has insufficient funds";
        assertEquals(target, settings.message("NoMoreCredits", "Alex", 5));
        assertEquals("§c§l[!] §cYou do not have sufficient funds", settings.message("InsufficientFunds", "Alex", 5));

        CreditSettings older = new CreditSettings(text.replaceFirst("(?m)^  NoMoreCredits: .*\\n", ""), text);
        assertEquals(target, older.message("NoMoreCredits", "Alex", 5));
    }

    @Test public void insufficientTargetMessageSupportsCustomTextOrSilence() throws Exception {
        String text = defaults();
        CreditSettings custom = new CreditSettings("messages:\n  Prefix: '&3[Server]'\n"
                + "  NoMoreCredits: '&e%player% has fewer than %amount% credits'\n", text);
        assertEquals("§eAlex has fewer than 5 credits", custom.message("NoMoreCredits", "Alex", 5));
        CreditSettings muted = new CreditSettings("messages:\n  NoMoreCredits: ''\n", text);
        assertEquals("", muted.message("NoMoreCredits", "Alex", 5));
        reject("messages:\n  NoMoreCredits: false\n", "messages.NoMoreCredits");
    }

    @Test public void onlySelectedCreditMessagesGetTheIndependentPrefix() throws Exception {
        String text = defaults();
        CreditSettings styled = new CreditSettings("messages:\n  Prefix: '  &5[Credits]   '\n", text);
        CreditSettings bare = new CreditSettings("messages:\n  Prefix: ''\n", text);
        java.util.Set<String> selected = new java.util.HashSet<>(java.util.Arrays.asList(
                "MaxLevel", "Redeem", "Cancelled", "CreditTaken", "CreditsTaken", "CreditsBalance", "OthersBalance", "Locked"));
        for (String key : new CreditSettings(text, text).values().getConfigurationSection("messages").getKeys(false)) {
            if (key.equals("Prefix")) continue;
            String body = bare.message(key, "Alex", 37);
            assertFalse(key, body.isEmpty());
            String expected = selected.remove(key) ? "§5[Credits] " + body : body;
            assertEquals(key, expected, styled.message(key, "Alex", 37));
        }
        assertTrue(selected.toString(), selected.isEmpty());
        assertEquals("§cCredits are currently unavailable", styled.message("Unavailable", "", 0));
    }

    @Test public void cancellationKeepsOneCopyOfTheConfiguredPrefix() throws Exception {
        CreditSettings settings = new CreditSettings("messages:\n  Prefix: ' &d[Shop]  '\n"
                + "  Cancelled: '&d[Shop]   &cCancelled for %player%'\n", defaults());
        assertEquals("§d[Shop] §cCancelled for Alex", settings.message("Cancelled", "Alex", 0));
    }

    @Test public void spacingColorsAndMutedMessagesAreHandledBeforeSending() throws Exception {
        CreditSettings settings = new CreditSettings("messages:\n  Prefix: '  &b[Shop]   '\n"
                + "  MaxLevel: '   &cReached cap'\n  Locked: '    '\n  Redeem: '  Enter a number'\n"
                + "  CreditTaken: '&b[Shop]   &c%amount% from %Player%'\n", defaults());
        assertEquals("§b[Shop] §cReached cap", settings.message("MaxLevel", "", 0));
        assertEquals("", settings.message("Locked", "", 0));
        assertEquals("§b[Shop] §fEnter a number", settings.message("Redeem", "", 0));
        assertEquals("§b[Shop] §c1 from Alex", settings.message("CreditTaken", "Alex", 1));
        for (String prefix : new String[]{"''", "'   '", "'&c'"}) {
            CreditSettings quiet = new CreditSettings("messages:\n  Prefix: " + prefix + "\n", defaults());
            assertEquals("§f7 Credits", quiet.message("CreditsBalance", "", 7));
        }
        reject("messages:\n  Prefix: false\n", "messages.Prefix");
    }

    @Test public void creditCommandCanUseLocalizedDatabaseTextWithoutGlobalPrefix() {
        String key = "Commands.Database.Processing";
        String plain = com.gmail.nossr50.locale.LocaleLoader.getUnprefixedString(key);
        assertEquals("§cYour previous command is still being processed. Please wait.", plain);
        assertEquals("§8[§3MCMMO§8] " + plain, com.gmail.nossr50.locale.LocaleLoader.getString(key));
    }

    @Test public void customTextPreservesIntentionallyBlankMessagesAndProvidesDefaults() throws Exception {
        CreditSettings settings = new CreditSettings("messages:\n  CreditsAdded: ''\n"
                + "  OthersBalance: '&b%Player% %player% %credits% %Amount% %amount%'\n", defaults());
        assertEquals("", settings.message("CreditsAdded", "Alex", 1));
        assertEquals("§bAlex Alex 20 20 20", settings.message("OthersBalance", "Alex", 20));
        assertEquals("§f123 Credits", settings.message("CreditsBalance", "", 123));
    }

    @Test public void menuLoadsWithoutPurchaseMessagesAndLegacyFilesInheritNoPrices() throws Exception {
        String text = defaults();
        String legacy = text.substring(0, text.indexOf("\nPrices:"))
                + text.substring(text.indexOf("\nSkills:"), text.indexOf("\n  Locked:"))
                + "\n  Locked: '&cNo access'\n";
        CreditSettings oldFile = new CreditSettings(legacy.replaceFirst("(?m)^  Prefix: .*\\n", ""), text);
        new CreditMenu(null, oldFile.values(), null);
        CreditSettings bundled = new CreditSettings(text, text);
        new CreditMenu(null, bundled.values(), null);
        for (String key : new String[] {"Unlock", "ConfirmUnlock", "Unlocked", "EconomyUnavailable", "PaymentReview"}) {
            assertFalse(key, bundled.values().contains("messages." + key));
            assertFalse(key, oldFile.values().contains("messages." + key));
        }
        assertEquals("§cNo access", oldFile.message("Locked", "Alex", 0));
        assertFalse(oldFile.values().contains("Prices"));
    }

    @Test public void duplicateKeysAndWrongMessageTypesAreRejected() throws Exception {
        reject("messages:\n  CreditsTaken: 'A'\n  CreditsTaken: 'B'\n", "messages.CreditsTaken");
        reject("messages:\n  Redeem: false\n", "messages.Redeem");
        reject("messages: 'no'\n", "messages");
        reject("messages: {}\nSkills:\n  Mining: {}\n  Mining: {}\n", "Skills.Mining");
    }

    private void reject(String yaml, String key) throws Exception {
        try {
            new CreditSettings(yaml, defaults());
            fail("Accepted invalid " + key);
        } catch (InvalidConfigurationException error) {
            assertTrue(error.getMessage(), error.getMessage().contains(key));
        }
    }
}
