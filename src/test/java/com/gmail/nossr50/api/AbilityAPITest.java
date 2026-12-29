package com.gmail.nossr50.api;

import com.gmail.nossr50.api.exceptions.McMMOPlayerNotFoundException;
import org.junit.Test;
import static org.junit.Assert.assertFalse;

public class AbilityAPITest {
    @Test public void missingProfileHasNoActiveAbilities() {
        assertFalse(AbilityAPI.superBreakerEnabled(null));
        assertFalse(AbilityAPI.isAnyAbilityEnabled(null));
    }

    @Test(expected = McMMOPlayerNotFoundException.class)
    public void missingProfileCannotSilentlyAcceptChanges() {
        AbilityAPI.resetCooldowns(null);
    }
}
