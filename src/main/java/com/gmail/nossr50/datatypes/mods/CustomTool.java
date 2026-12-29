package com.gmail.nossr50.datatypes.mods;

public class CustomTool {
    private final double xpMultiplier;
    private final boolean abilityEnabled;

    public CustomTool(boolean abilityEnabled, double xpMultiplier) {
        this.xpMultiplier = xpMultiplier;
        this.abilityEnabled = abilityEnabled;
    }

    public double getXpMultiplier() {
        return xpMultiplier;
    }

    public boolean isAbilityEnabled() {
        return abilityEnabled;
    }
}
