package com.gmail.nossr50.listeners;

import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class SkillAliasTest {
    private final Map<String, String> aliases = Collections.singletonMap("bergbau", "mining");

    @Test public void translatedCommandNamesCannotRewriteArguments() {
        assertEquals("/mining", PlayerListener.translateSkillCommand("/Bergbau", aliases));
        assertEquals("/mining  Bergbau BergbauPlayer", PlayerListener.translateSkillCommand("/Bergbau  Bergbau BergbauPlayer", aliases));
    }

    @Test public void malformedOrUnrelatedCommandsAreUnchanged() {
        for (String other : new String[]{"", "/", "/ ", "Bergbau", "/other Bergbau", "/BergbauPlayer"}) {
            assertEquals(other, PlayerListener.translateSkillCommand(other, aliases));
        }
    }
}
