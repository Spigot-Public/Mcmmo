package com.gmail.nossr50.datatypes.skills.alchemy;

import java.util.List;

import org.bukkit.potion.PotionEffect;

public enum PotionStage {
    FIVE(5),
    FOUR(4),
    THREE(3),
    TWO(2),
    ONE(1);

    int numerical;

    private PotionStage(int numerical) {
        this.numerical = numerical;
    }

    public int toNumerical() {
        return numerical;
    }

    private static PotionStage getPotionStageNumerical(int numerical) {
        for (PotionStage potionStage : values()) {
            if (numerical >= potionStage.toNumerical()) {
                return potionStage;
            }
        }

        return ONE;
    }

    public static PotionStage getPotionStage(AlchemyPotion input, AlchemyPotion output) {
        PotionStage potionStage = getPotionStage(output);
        if (!isWaterBottle(input) && getPotionStage(input) == potionStage) {
            potionStage = PotionStage.FIVE;
        }

        return potionStage;
    }

    private static boolean isWaterBottle(AlchemyPotion input) {
        return input.getDataValue() == 0;
    }

    public static PotionStage getPotionStage(AlchemyPotion alchemyPotion) {
        // Spigot 1.8 represents non-effect bases and custom potions using the
        // same low nibble. Reading the flags avoids losing custom variants.
        int data = alchemyPotion.getDataValue();
        List<PotionEffect> effects = alchemyPotion.getEffects();
        int stage = 1;
        boolean hasEffect = (data & 0x0F) != 0 || !effects.isEmpty();
        if (hasEffect) {
            stage++;
            if ((data & 0x20) != 0) {
                stage++;
            }
            else {
                for (PotionEffect effect : effects) {
                    if (effect.getAmplifier() > 0) {
                        stage++;
                        break;
                    }
                }
            }
            if ((data & 0x40) != 0) {
                stage++;
            }
        }

        if ((data & 0x4000) != 0) {
            stage++;
        }

        return PotionStage.getPotionStageNumerical(stage);
    }
}
