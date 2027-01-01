package com.gmail.nossr50.credits;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import com.google.common.io.ByteStreams;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.junit.Test;

import static org.junit.Assert.*;

public class RedeemLinkTest {
    private static final String LABEL = "[Click to cancel]";

    private static void verify(String message, String token) {
        BaseComponent[] parts = RedeemLink.components(message, token);
        StringBuilder plain = new StringBuilder();
        int links = 0;
        for (BaseComponent part : parts) {
            TextComponent text = (TextComponent) part;
            plain.append(text.getText());
            if (text.getClickEvent() == null) continue;
            links++;
            assertEquals(LABEL, text.getText());
            assertEquals(ChatColor.RED, text.getColor());
            assertEquals(ClickEvent.Action.RUN_COMMAND, text.getClickEvent().getAction());
            assertEquals("/mcmmo cancel " + token, text.getClickEvent().getValue());
            assertTrue(text.getClickEvent().getValue().length() <= 100);
        }
        assertEquals(ChatColor.stripColor(message), plain.toString());
        assertEquals(1, links);
    }

    @Test public void bundledPromptRetainsPrefixAndOnlyItsRedLabelIsClickable() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/Credits.yml")) {
            assertNotNull(stream);
            String defaults = new String(ByteStreams.toByteArray(stream), StandardCharsets.UTF_8);
            String rendered = new CreditSettings(defaults, defaults).message("Redeem", "Alex", 5);
            assertEquals("§8[§3MCMMO§8] §aSpecify an amount of credits you want to add §c" + LABEL, rendered);
            verify(rendered, UUID.randomUUID().toString());
        }
    }

    @Test public void sharedColorDoesNotExtendClickToNeighboringText() {
        verify("§cBefore " + LABEL + " After", "one");
        verify("§c" + LABEL + " trailing text", "two");
        verify("§c" + LABEL, "three");
    }

    @Test public void customizedPromptsAndMutedMessagesDoNotGainUnexpectedActions() throws Exception {
        String yaml = "messages:\n  Redeem: '&aChoose a number'\n";
        CreditSettings settings = new CreditSettings(yaml, yaml);
        String text = settings.message("Redeem", "Alex", 0);
        assertEquals("§aChoose a number", text);
        for (BaseComponent part : RedeemLink.components(text, "old")) assertNull(part.getClickEvent());
        assertEquals("", new CreditSettings("messages:\n  Redeem: ''\n", yaml).message("Redeem", "Alex", 0));
    }
}
