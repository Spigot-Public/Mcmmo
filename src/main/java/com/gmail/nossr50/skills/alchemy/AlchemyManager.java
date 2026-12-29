package com.gmail.nossr50.skills.alchemy;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.datatypes.skills.XPGainReason;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.skills.SkillManager;
import com.gmail.nossr50.util.StringUtils;

public class AlchemyManager extends SkillManager {
    private static final double LUCKY_MODIFIER = 4.0 / 3.0;

    public AlchemyManager(McMMOPlayer mcMMOPlayer) {
        super(mcMMOPlayer, SkillType.ALCHEMY);
    }

    public int getTier() {
        for (Alchemy.Tier tier : Alchemy.Tier.values()) {
            if (getSkillLevel() >= tier.getLevel()) {
                return tier.toNumerical();
            }
        }

        return 0;
    }

    public List<ItemStack> getIngredients() {
        return PotionConfig.getInstance().getIngredients(getTier());
    }

    public String getIngredientList() {
        StringBuilder list = new StringBuilder();

        for (ItemStack ingredient : getIngredients()) {
            Material material = ingredient.getType();
            short durability = ingredient.getDurability();
            String name;

            if (material == Material.LONG_GRASS && durability == 2) {
                name = LocaleLoader.getString("Alchemy.Ingredient.Fern");
            }
            else if (material == Material.RAW_FISH && durability == 3) {
                name = LocaleLoader.getString("Alchemy.Ingredient.Pufferfish");
            }
            else {
                name = StringUtils.getPrettyItemString(material);
                if (durability != 0) {
                    name = LocaleLoader.getString("Alchemy.Ingredient.WithData", name, Short.toString(durability));
                }
            }

            if (list.length() > 0) {
                list.append(LocaleLoader.getString("Alchemy.Ingredient.Separator"));
            }
            list.append(name);
        }

        return list.toString();
    }

    public double calculateBrewSpeed(boolean isLucky) {
        return brewSpeed(getSkillLevel(), isLucky, Alchemy.catalysisUnlockLevel,
                Alchemy.catalysisMaxBonusLevel, Alchemy.catalysisMinSpeed, Alchemy.catalysisMaxSpeed);
    }

    static double brewSpeed(int level, boolean lucky, int unlock, int cap, double minimum, double maximum) {
        if (level < unlock) return minimum;
        double speed = cap <= unlock ? maximum
                : Math.min(maximum, minimum + (maximum - minimum) * (level - unlock) / (cap - unlock));
        return speed * (lucky ? LUCKY_MODIFIER : 1.0);
    }

    public void handlePotionBrewSuccesses(PotionStage potionStage, int amount) {
        applyXpGain((float) (ExperienceConfig.getInstance().getPotionXP(potionStage) * amount), XPGainReason.PVE);
    }
}
