package com.gmail.nossr50.config;

import com.gmail.nossr50.locale.LocaleLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.gmail.nossr50.datatypes.skills.SecondaryAbility;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.skills.alchemy.Alchemy;
import com.gmail.nossr50.skills.fishing.Fishing;
import com.gmail.nossr50.skills.mining.BlastMining;
import com.gmail.nossr50.skills.repair.ArcaneForging;
import com.gmail.nossr50.skills.salvage.Salvage;
import com.gmail.nossr50.skills.smelting.Smelting;
import com.gmail.nossr50.util.StringUtils;

public class AdvancedConfig extends AutoUpdateConfigLoader {
    private static AdvancedConfig instance;

    private AdvancedConfig() {
        super("advanced.yml");
        validate();
    }

    public static AdvancedConfig getInstance() {
        if (instance == null) {
            instance = new AdvancedConfig();
        }

        return instance;
    }

    @Override
    protected boolean validateKeys() {
        // Validate all the settings!
        List<String> reason = new ArrayList<String>();

        /* GENERAL */
        if (getAbilityLength() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.General.Ability.IncreaseLevel", "1"));
        }

        if (getEnchantBuff() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.General.Ability.EnchantBuff", "1"));
        }

        /* ACROBATICS */
        if (getMaxChance(SecondaryAbility.DODGE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Dodge.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.DODGE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Dodge.MaxBonusLevel", "1"));
        }

        if (getDodgeDamageModifier() <= 1) {
            reason.add(LocaleLoader.getString("Validation.GreaterThan", "Skills.Acrobatics.Dodge.DamageModifier", "1"));
        }

        if (getMaxChance(SecondaryAbility.ROLL) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Roll.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.ROLL) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Roll.MaxBonusLevel", "1"));
        }

        if (getRollDamageThreshold() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Roll.DamageThreshold", "0"));
        }

        if (getMaxChance(SecondaryAbility.GRACEFUL_ROLL) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.GracefulRoll.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.GRACEFUL_ROLL) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.GracefulRoll.MaxBonusLevel", "1"));
        }

        if (getGracefulRollDamageThreshold() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.GracefulRoll.DamageThreshold", "0"));
        }

        /* ALCHEMY */
        if (getCatalysisUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Alchemy.Catalysis.UnlockLevel", "0"));
        }

        if (getCatalysisMaxBonusLevel() <= getCatalysisUnlockLevel()) {
            reason.add(LocaleLoader.getString("Validation.GreaterThan", "Skills.Alchemy.Catalysis.MaxBonusLevel", "Skills.Alchemy.Catalysis.UnlockLevel"));
        }

        if (getCatalysisMinSpeed() <= 0) {
            reason.add(LocaleLoader.getString("Validation.Positive", "Skills.Alchemy.Catalysis.MinSpeed"));
        }

        if (getCatalysisMaxSpeed() < getCatalysisMinSpeed()) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Alchemy.Catalysis.MaxSpeed", "Skills.Alchemy.Catalysis.MinSpeed"));
        }

        List<Alchemy.Tier> alchemyTierList = Arrays.asList(Alchemy.Tier.values());
        for (Alchemy.Tier tier : alchemyTierList) {
            if (getConcoctionsTierLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Alchemy.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (tier != Alchemy.Tier.fromNumerical(Alchemy.Tier.values().length)) {
                Alchemy.Tier nextTier = alchemyTierList.get(alchemyTierList.indexOf(tier) - 1);

                if (getConcoctionsTierLevel(tier) > getConcoctionsTierLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Alchemy.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Alchemy.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        /* ARCHERY */
        if (getSkillShotIncreaseLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Archery.SkillShot.IncreaseLevel", "1"));
        }

        if (getSkillShotIncreasePercentage() <= 0) {
            reason.add(LocaleLoader.getString("Validation.GreaterThan", "Skills.Archery.SkillShot.IncreasePercentage", "0"));
        }

        if (getSkillShotBonusMax() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Archery.SkillShot.MaxBonus", "0"));
        }

        if (getMaxChance(SecondaryAbility.DAZE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Daze.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.DAZE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Daze.MaxBonusLevel", "1"));
        }

        if (getDazeBonusDamage() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Daze.BonusDamage", "0"));
        }

        if (getMaxChance(SecondaryAbility.RETRIEVE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Retrieve.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.RETRIEVE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.Retrieve.MaxBonusLevel", "1"));
        }

        if (getForceMultiplier() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Acrobatics.ForceMultiplier", "0"));
        }

        /* AXES */
        if (getAxeMasteryBonusMax() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.AxeMastery.MaxBonus", "1"));
        }

        if (getAxeMasteryMaxBonusLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.AxeMastery.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.CRITICAL_HIT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.CriticalHit.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.CRITICAL_HIT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.CriticalHit.MaxBonusLevel", "1"));
        }

        if (getCriticalHitPVPModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.CriticalHit.PVP_Modifier", "1"));
        }

        if (getCriticalHitPVEModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.CriticalHit.PVE_Modifier", "1"));
        }

        if (getGreaterImpactChance() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.GreaterImpact.Chance", "1"));
        }

        if (getGreaterImpactModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.GreaterImpact.KnockbackModifier", "1"));
        }

        if (getGreaterImpactBonusDamage() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.GreaterImpact.BonusDamage", "1"));
        }

        if (getArmorImpactIncreaseLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.ArmorImpact.IncreaseLevel", "1"));
        }

        if (getImpactChance() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.ArmorImpact.Chance", "1"));
        }

        if (getArmorImpactMaxDurabilityDamage() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.ArmorImpact.MaxPercentageDurabilityDamage", "1"));
        }

        if (getSkullSplitterModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Axes.SkullSplitter.DamageModifier", "1"));
        }

        /* FISHING */
        List<Fishing.Tier> fishingTierList = Arrays.asList(Fishing.Tier.values());

        for (Fishing.Tier tier : fishingTierList) {
            if (getFishingTierLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (getShakeChance(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.Shake_Chance.Rank_" + tier.toNumerical(), "0"));
            }

            if (getFishingVanillaXPModifier(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.VanillaXPMultiplier.Rank_" + tier.toNumerical(), "0"));
            }

            if (tier != Fishing.Tier.EIGHT) {
                Fishing.Tier nextTier = fishingTierList.get(fishingTierList.indexOf(tier) - 1);

                if (getFishingTierLevel(tier) > getFishingTierLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Fishing.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Fishing.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }

                if (getShakeChance(tier) > getShakeChance(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Fishing.Shake_Chance.Rank_" + tier.toNumerical(), "Skills.Fishing.Shake_Chance.Rank_" + nextTier.toNumerical()));
                }

                if (getFishingVanillaXPModifier(tier) > getFishingVanillaXPModifier(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Fishing.VanillaXPMultiplier.Rank_" + tier.toNumerical(), "Skills.Fishing.VanillaXPMultiplier.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        if (getFishermanDietRankChange() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.FishermansDiet.RankChange", "1"));
        }

        if (getIceFishingUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.IceFishing.UnlockLevel", "0"));
        }

        if (getMasterAnglerUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.MasterAngler.UnlockLevel", "0"));
        }

        if (getMasterAnglerBoatModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.MasterAngler.BoatModifier", "1"));
        }

        if (getMasterAnglerBiomeModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Fishing.MasterAngler.BiomeModifier", "1"));
        }

        /* HERBALISM */
        if (getFarmerDietRankChange() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.FarmersDiet.RankChange", "1"));
        }

        if (getGreenThumbStageChange() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.GreenThumb.StageChange", "1"));
        }

        if (getMaxChance(SecondaryAbility.GREEN_THUMB_PLANT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.GreenThumb.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.GREEN_THUMB_PLANT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.GreenThumb.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.HERBALISM_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.DoubleDrops.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.HERBALISM_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.DoubleDrops.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.HYLIAN_LUCK) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.HylianLuck.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.HYLIAN_LUCK) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.HylianLuck.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.SHROOM_THUMB) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.ShroomThumb.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.SHROOM_THUMB) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Herbalism.ShroomThumb.MaxBonusLevel", "1"));
        }

        /* MINING */
        if (getMaxChance(SecondaryAbility.MINING_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.DoubleDrops.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.MINING_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.DoubleDrops.MaxBonusLevel", "1"));
        }

        List<BlastMining.Tier> blastMiningTierList = Arrays.asList(BlastMining.Tier.values());

        for (BlastMining.Tier tier : blastMiningTierList) {
            if (getBlastMiningRankLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (getBlastDamageDecrease(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.BlastDamageDecrease.Rank_" + tier.toNumerical(), "0"));
            }

            if (getOreBonus(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.OreBonus.Rank_" + tier.toNumerical(), "0"));
            }

            if (getDebrisReduction(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.DebrisReduction.Rank_" + tier.toNumerical(), "0"));
            }

            if (getDropMultiplier(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.DropMultiplier.Rank_" + tier.toNumerical(), "0"));
            }

            if (getBlastRadiusModifier(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Mining.BlastMining.BlastRadiusModifier.Rank_" + tier.toNumerical(), "0"));
            }

            if (tier != BlastMining.Tier.EIGHT) {
                BlastMining.Tier nextTier = blastMiningTierList.get(blastMiningTierList.indexOf(tier) - 1);

                if (getBlastMiningRankLevel(tier) > getBlastMiningRankLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }

                if (getBlastDamageDecrease(tier) > getBlastDamageDecrease(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.BlastDamageDecrease.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.BlastDamageDecrease.Rank_" + nextTier.toNumerical()));
                }

                if (getOreBonus(tier) > getOreBonus(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.OreBonus.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.OreBonus.Rank_" + nextTier.toNumerical()));
                }

                if (getDebrisReduction(tier) > getDebrisReduction(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.DebrisReduction.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.DebrisReduction.Rank_" + nextTier.toNumerical()));
                }

                if (getDropMultiplier(tier) > getDropMultiplier(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.DropMultiplier.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.DropMultiplier.Rank_" + nextTier.toNumerical()));
                }

                if (getBlastRadiusModifier(tier) > getBlastRadiusModifier(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Mining.BlastMining.BlastRadiusModifier.Rank_" + tier.toNumerical(), "Skills.Mining.BlastMining.BlastRadiusModifier.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        /* REPAIR */
        if (getRepairMasteryMaxBonus() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Repair.RepairMastery.MaxBonusPercentage", "1"));
        }

        if (getRepairMasteryMaxLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Repair.RepairMastery.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.SUPER_REPAIR) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Repair.SuperRepair.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.SUPER_REPAIR) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Repair.SuperRepair.MaxBonusLevel", "1"));
        }

        List<ArcaneForging.Tier> arcaneForgingTierList = Arrays.asList(ArcaneForging.Tier.values());

        for (ArcaneForging.Tier tier : arcaneForgingTierList) {
            if (getArcaneForgingRankLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Repair.ArcaneForging.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (getArcaneForgingDowngradeChance(tier) < 0 || getArcaneForgingDowngradeChance(tier) > 100) {
                reason.add(LocaleLoader.getString("Validation.Range", "Skills.Repair.ArcaneForging.Downgrades.Chance.Rank_" + tier.toNumerical(), "0", "100"));
            }

            if (getArcaneForgingKeepEnchantsChance(tier) < 0 || getArcaneForgingKeepEnchantsChance(tier) > 100) {
                reason.add(LocaleLoader.getString("Validation.Range", "Skills.Repair.ArcaneForging.Keep_Enchants.Chance.Rank_" + tier.toNumerical(), "0", "100"));
            }

            if (tier != ArcaneForging.Tier.EIGHT) {
                ArcaneForging.Tier nextTier = arcaneForgingTierList.get(arcaneForgingTierList.indexOf(tier) - 1);

                if (getArcaneForgingRankLevel(tier) > getArcaneForgingRankLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Repair.ArcaneForging.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Repair.ArcaneForging.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }

                if (getArcaneForgingDowngradeChance(nextTier) > getArcaneForgingDowngradeChance(tier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Repair.ArcaneForging.Downgrades.Chance.Rank_" + nextTier.toNumerical(), "Skills.Repair.ArcaneForging.Downgrades.Chance.Rank_" + tier.toNumerical()));
                }

                if (getArcaneForgingKeepEnchantsChance(tier) > getArcaneForgingKeepEnchantsChance(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Repair.ArcaneForging.Keep_Enchants.Chance.Rank_" + tier.toNumerical(), "Skills.Repair.ArcaneForging.Keep_Enchants.Chance.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        /* SALVAGE */
        if (getSalvageMaxPercentage() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Salvage.MaxPercentage", "1"));
        }

        if (getSalvageMaxPercentageLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Salvage.MaxPercentageLevel", "1"));
        }

        if (getAdvancedSalvageUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Salvage.AdvancedSalvage.UnlockLevel", "0"));
        }

        List<Salvage.Tier> salvageTierList = Arrays.asList(Salvage.Tier.values());

        for (Salvage.Tier tier : salvageTierList) {
            if (getArcaneSalvageRankLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Salvage.ArcaneSalvage.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (getArcaneSalvageExtractFullEnchantsChance(tier) < 0 || getArcaneSalvageExtractFullEnchantsChance(tier) > 100) {
                reason.add(LocaleLoader.getString("Validation.Range", "Skills.Salvage.ArcaneSalvage.ExtractFullEnchant.Rank_" + tier.toNumerical(), "0", "100"));
            }

            if (getArcaneSalvageExtractPartialEnchantsChance(tier) < 0 || getArcaneSalvageExtractPartialEnchantsChance(tier) > 100) {
                reason.add(LocaleLoader.getString("Validation.Range", "Skills.Salvage.ArcaneSalvage.ExtractPartialEnchant.Rank_" + tier.toNumerical(), "0", "100"));
            }

            if (tier != Salvage.Tier.EIGHT) {
                Salvage.Tier nextTier = salvageTierList.get(salvageTierList.indexOf(tier) - 1);

                if (getArcaneSalvageRankLevel(tier) > getArcaneSalvageRankLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Salvage.ArcaneSalvage.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Salvage.ArcaneSalvage.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }

                if (getArcaneSalvageExtractFullEnchantsChance(tier) > getArcaneSalvageExtractFullEnchantsChance(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Salvage.ArcaneSalvage.ExtractFullEnchant.Rank_" + tier.toNumerical(), "Skills.Salvage.ArcaneSalvage.ExtractFullEnchant.Rank_" + nextTier.toNumerical()));
                }

                if (getArcaneSalvageExtractPartialEnchantsChance(tier) > getArcaneSalvageExtractPartialEnchantsChance(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Salvage.ArcaneSalvage.ExtractPartialEnchant.Rank_" + tier.toNumerical(), "Skills.Salvage.ArcaneSalvage.ExtractPartialEnchant.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        /* SMELTING */
        if (getBurnModifierMaxLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.FuelEfficiency.MaxBonusLevel", "1"));
        }

        if (getBurnTimeMultiplier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.FuelEfficiency.Multiplier", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.SECOND_SMELT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.SecondSmelt.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.SECOND_SMELT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.SecondSmelt.ChanceMax", "1"));
        }

        if (getFluxMiningUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.FluxMining.UnlockLevel", "0"));
        }

        if (getFluxMiningChance() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.FluxMining.Chance", "1"));
        }

        List<Smelting.Tier> smeltingTierList = Arrays.asList(Smelting.Tier.values());

        for (Smelting.Tier tier : smeltingTierList) {
            if (getSmeltingRankLevel(tier) < 0) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.Rank_Levels.Rank_" + tier.toNumerical(), "0"));
            }

            if (getSmeltingVanillaXPBoostMultiplier(tier) < 1) {
                reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Smelting.VanillaXPMultiplier.Rank_" + tier.toNumerical(), "1"));
            }

            if (tier != Smelting.Tier.EIGHT) {
                Smelting.Tier nextTier = smeltingTierList.get(smeltingTierList.indexOf(tier) - 1);

                if (getSmeltingRankLevel(tier) > getSmeltingRankLevel(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Smelting.Rank_Levels.Rank_" + tier.toNumerical(), "Skills.Smelting.Rank_Levels.Rank_" + nextTier.toNumerical()));
                }

                if (getSmeltingVanillaXPBoostMultiplier(tier) > getSmeltingVanillaXPBoostMultiplier(nextTier)) {
                    reason.add(LocaleLoader.getString("Validation.AtMost", "Skills.Smelting.VanillaXPMultiplier.Rank_" + tier.toNumerical(), "Skills.Smelting.VanillaXPMultiplier.Rank_" + nextTier.toNumerical()));
                }
            }
        }

        /* SWORDS */
        if (getMaxChance(SecondaryAbility.BLEED) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Bleed.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.BLEED) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Bleed.MaxBonusLevel", "1"));
        }

        if (getBleedMaxTicks() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Bleed.MaxTicks", "1"));
        }

        if (getBleedMaxTicks() < getBleedBaseTicks()) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Bleed.MaxTicks", "Skills.Swords.Bleed.BaseTicks"));
        }

        if (getBleedBaseTicks() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Bleed.BaseTicks", "1"));
        }

        if (getMaxChance(SecondaryAbility.COUNTER) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Counter.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.COUNTER) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Counter.MaxBonusLevel", "1"));
        }

        if (getCounterModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.Counter.DamageModifier", "1"));
        }

        if (getSerratedStrikesModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.SerratedStrikes.DamageModifier", "1"));
        }

        if (getSerratedStrikesTicks() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Swords.SerratedStrikes.BleedTicks", "1"));
        }

        /* TAMING */

        if (getMaxChance(SecondaryAbility.GORE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.Gore.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.GORE) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.Gore.MaxBonusLevel", "1"));
        }

        if (getGoreBleedTicks() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.Gore.BleedTicks", "1"));
        }

        if (getGoreModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.Gore.Modifier", "1"));
        }

        if (getFastFoodUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.FastFood.UnlockLevel", "0"));
        }

        if (getFastFoodChance() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.FastFood.Chance", "1"));
        }

        if (getEnviromentallyAwareUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.EnvironmentallyAware.UnlockLevel", "0"));
        }

        if (getThickFurUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.ThickFur.UnlockLevel", "0"));
        }

        if (getThickFurModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.ThickFur.Modifier", "1"));
        }

        if (getHolyHoundUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.HolyHound.UnlockLevel", "0"));
        }

        if (getShockProofUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.ShockProof.UnlockLevel", "0"));
        }

        if (getShockProofModifier() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.ShockProof.Modifier", "1"));
        }

        if (getSharpenedClawsUnlock() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.SharpenedClaws.UnlockLevel", "0"));
        }

        if (getSharpenedClawsBonus() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Taming.SharpenedClaws.Bonus", "1"));
        }

        if (getMaxHorseJumpStrength() < 0 || getMaxHorseJumpStrength() > 2) {
            reason.add(LocaleLoader.getString("Validation.Between", "Skills.Taming.CallOfTheWild.MaxHorseJumpStrength", "0", "2"));
        }

        /* UNARMED */
        if (getMaxChance(SecondaryAbility.DISARM) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.Disarm.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.DISARM) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.Disarm.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.DEFLECT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.Deflect.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.DEFLECT) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.Deflect.MaxBonusLevel", "1"));
        }

        if (getMaxChance(SecondaryAbility.IRON_GRIP) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.IronGrip.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.IRON_GRIP) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.IronGrip.MaxBonusLevel", "1"));
        }

        if (getIronArmMinBonus() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.IronArm.BonusMin", "0"));
        }

        if (getIronArmMaxBonus() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.IronArm.BonusMax", "0"));
        }

        if (getIronArmMaxBonus() < getIronArmMinBonus()) {
            reason.add(LocaleLoader.getString("Validation.GreaterOrEqual", "Skills.Unarmed.IronArm.BonusMax", "Skills.Unarmed.IronArm.BonusMin"));
        }

        if (getIronArmIncreaseLevel() < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Unarmed.IronArm.IncreaseLevel", "1"));
        }

        /* WOODCUTTING */
        if (getLeafBlowUnlockLevel() < 0) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Woodcutting.LeafBlower.UnlockLevel", "0"));
        }

        if (getMaxChance(SecondaryAbility.WOODCUTTING_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Woodcutting.DoubleDrops.ChanceMax", "1"));
        }

        if (getMaxBonusLevel(SecondaryAbility.WOODCUTTING_DOUBLE_DROPS) < 1) {
            reason.add(LocaleLoader.getString("Validation.AtLeast", "Skills.Woodcutting.DoubleDrops.MaxBonusLevel", "1"));
        }

        return noErrorsInConfig(reason);
    }

    @Override
    protected void loadKeys() {}

    /* GENERAL */
    public int getAbilityLength() { return config.getInt("Skills.General.Ability.IncreaseLevel", 50); }
    public int getEnchantBuff() { return config.getInt("Skills.General.Ability.EnchantBuff", 5); }

    public int getMaxBonusLevel(SecondaryAbility skillAbility) { return config.getInt("Skills." + StringUtils.getCapitalized(SkillType.bySecondaryAbility(skillAbility).toString()) + "." + StringUtils.getPrettySecondaryAbilityString(skillAbility).replace(" ", "") + ".MaxBonusLevel"); }
    public double getMaxChance(SecondaryAbility skillAbility) { return config.getDouble("Skills." + StringUtils.getCapitalized(SkillType.bySecondaryAbility(skillAbility).toString()) + "." + StringUtils.getPrettySecondaryAbilityString(skillAbility).replace(" ", "") + ".ChanceMax", 100.0D); }

    /* ACROBATICS */
    public double getDodgeDamageModifier() { return config.getDouble("Skills.Acrobatics.Dodge.DamageModifier", 2.0D); }

    public double getRollDamageThreshold() { return config.getDouble("Skills.Acrobatics.Roll.DamageThreshold", 7.0D); }

    public double getGracefulRollDamageThreshold() { return config.getDouble("Skills.Acrobatics.GracefulRoll.DamageThreshold", 14.0D); }

    /* ALCHEMY */
    public int getCatalysisUnlockLevel() { return config.getInt("Skills.Alchemy.Catalysis.UnlockLevel", 100); }
    public int getCatalysisMaxBonusLevel() { return config.getInt("Skills.Alchemy.Catalysis.MaxBonusLevel", 1000); }

    public double getCatalysisMinSpeed() { return config.getDouble("Skills.Alchemy.Catalysis.MinSpeed", 1.0D); }
    public double getCatalysisMaxSpeed() { return config.getDouble("Skills.Alchemy.Catalysis.MaxSpeed", 4.0D); }

    public int getConcoctionsTierLevel(Alchemy.Tier tier) { return config.getInt("Skills.Alchemy.Rank_Levels.Rank_" + tier.toNumerical()); }

    /* ARCHERY */
    public int getSkillShotIncreaseLevel() { return config.getInt("Skills.Archery.SkillShot.IncreaseLevel", 50); }
    public double getSkillShotIncreasePercentage() { return config.getDouble("Skills.Archery.SkillShot.IncreasePercentage", 0.1D); }
    public double getSkillShotBonusMax() { return config.getDouble("Skills.Archery.SkillShot.MaxBonus", 2.0D); }
    public double getSkillShotDamageMax() { return config.getDouble("Skills.Archery.SkillShot.MaxDamage", 9.0D); }

    public double getDazeBonusDamage() { return config.getDouble("Skills.Archery.Daze.BonusDamage", 4.0D); }

    public double getForceMultiplier() { return config.getDouble("Skills.Archery.ForceMultiplier", 2.0D); }

    /* AXES */
    public double getAxeMasteryBonusMax() { return config.getDouble("Skills.Axes.AxeMastery.MaxBonus", 4.0D); }
    public int getAxeMasteryMaxBonusLevel() { return config.getInt("Skills.Axes.AxeMastery.MaxBonusLevel", 200); }

    public double getCriticalHitPVPModifier() { return config.getDouble("Skills.Axes.CriticalHit.PVP_Modifier", 1.5D); }
    public double getCriticalHitPVEModifier() { return config.getDouble("Skills.Axes.CriticalHit.PVE_Modifier", 2.0D); }

    public double getGreaterImpactChance() { return config.getDouble("Skills.Axes.GreaterImpact.Chance", 25.0D); }
    public double getGreaterImpactModifier() { return config.getDouble("Skills.Axes.GreaterImpact.KnockbackModifier", 1.5D); }
    public double getGreaterImpactBonusDamage() { return config.getDouble("Skills.Axes.GreaterImpact.BonusDamage", 2.0D); }

    public int getArmorImpactIncreaseLevel() { return config.getInt("Skills.Axes.ArmorImpact.IncreaseLevel", 50); }
    public double getImpactChance() { return config.getDouble("Skills.Axes.ArmorImpact.Chance", 25.0D); }
    public double getArmorImpactMaxDurabilityDamage() { return config.getDouble("Skills.Axes.ArmorImpact.MaxPercentageDurabilityDamage", 20.0D); }

    public double getSkullSplitterModifier() { return config.getDouble("Skills.Axes.SkullSplitter.DamageModifier", 2.0D); }

    /* EXCAVATION */
    //Nothing to configure, everything is already configurable in config.yml

    /* FISHING */
    public int getFishingTierLevel(Fishing.Tier tier) { return config.getInt("Skills.Fishing.Rank_Levels.Rank_" + tier.toNumerical()); }
    public double getShakeChance(Fishing.Tier tier) { return config.getDouble("Skills.Fishing.ShakeChance.Rank_" + tier.toNumerical()); }
    public int getFishingVanillaXPModifier(Fishing.Tier tier) { return config.getInt("Skills.Fishing.VanillaXPMultiplier.Rank_" + tier.toNumerical()); }

    public int getFishermanDietRankChange() { return config.getInt("Skills.Fishing.FishermansDiet.RankChange", 200); }

    public int getIceFishingUnlockLevel() { return config.getInt("Skills.Fishing.IceFishing.UnlockLevel", 50); }

    public int getMasterAnglerUnlockLevel() {return config.getInt("Skills.Fishing.MasterAngler.UnlockLevel", 125); }
    public double getMasterAnglerBoatModifier() {return config.getDouble("Skills.Fishing.MasterAngler.BoatModifier", 2.0); }
    public double getMasterAnglerBiomeModifier() {return config.getDouble("Skills.Fishing.MasterAngler.BiomeModifier", 2.0); }

    /* HERBALISM */
    public int getFarmerDietRankChange() { return config.getInt("Skills.Herbalism.FarmersDiet.RankChange", 200); }

    public int getGreenThumbStageChange() { return config.getInt("Skills.Herbalism.GreenThumb.StageChange", 200); }

    /* MINING */
    public int getBlastMiningRankLevel(BlastMining.Tier tier) { return config.getInt("Skills.Mining.BlastMining.Rank_Levels.Rank_" + tier.toNumerical()); }
    public double getBlastDamageDecrease(BlastMining.Tier tier) { return config.getDouble("Skills.Mining.BlastMining.BlastDamageDecrease.Rank_" + tier.toNumerical()); }
    public double getOreBonus(BlastMining.Tier tier) { return config.getDouble("Skills.Mining.BlastMining.OreBonus.Rank_" + tier.toNumerical()); }
    public double getDebrisReduction(BlastMining.Tier tier) { return config.getDouble("Skills.Mining.BlastMining.DebrisReduction.Rank_" + tier.toNumerical()); }
    public int getDropMultiplier(BlastMining.Tier tier) { return config.getInt("Skills.Mining.BlastMining.DropMultiplier.Rank_" + tier.toNumerical()); }
    public double getBlastRadiusModifier(BlastMining.Tier tier) { return config.getDouble("Skills.Mining.BlastMining.BlastRadiusModifier.Rank_" + tier.toNumerical()); }

    /* REPAIR */
    public double getRepairMasteryMaxBonus() { return config.getDouble("Skills.Repair.RepairMastery.MaxBonusPercentage", 200.0D); }
    public int getRepairMasteryMaxLevel() { return config.getInt("Skills.Repair.RepairMastery.MaxBonusLevel", 1000); }

    /* Arcane Forging */
    public int getArcaneForgingRankLevel(ArcaneForging.Tier tier) { return config.getInt("Skills.Repair.ArcaneForging.Rank_Levels.Rank_" + tier.toNumerical()); }

    public boolean getArcaneForgingEnchantLossEnabled() { return config.getBoolean("Skills.Repair.ArcaneForging.May_Lose_Enchants", true); }
    public double getArcaneForgingKeepEnchantsChance(ArcaneForging.Tier tier) { return config.getDouble("Skills.Repair.ArcaneForging.Keep_Enchants_Chance.Rank_" + tier.toNumerical()); }

    public boolean getArcaneForgingDowngradeEnabled() { return config.getBoolean("Skills.Repair.ArcaneForging.Downgrades_Enabled", true); }
    public double getArcaneForgingDowngradeChance(ArcaneForging.Tier tier) { return config.getDouble("Skills.Repair.ArcaneForging.Downgrades_Chance.Rank_" + tier.toNumerical()); }

    /* SALVAGE */
    public double getSalvageMaxPercentage() { return config.getDouble("Skills.Salvage.MaxPercentage", 100.0D); }
    public int getSalvageMaxPercentageLevel() { return config.getInt("Skills.Salvage.MaxPercentageLevel", 1000); }

    public int getAdvancedSalvageUnlockLevel() { return config.getInt("Skills.Salvage.AdvancedSalvage.UnlockLevel", 350); }

    public boolean getArcaneSalvageEnchantDowngradeEnabled() { return config.getBoolean("Skills.Salvage.ArcaneSalvage.EnchantDowngradeEnabled", true); }
    public boolean getArcaneSalvageEnchantLossEnabled() { return config.getBoolean("Skills.Salvage.ArcaneSalvage.EnchantLossEnabled", true); }

    public int getArcaneSalvageRankLevel(Salvage.Tier tier) { return config.getInt("Skills.Salvage.ArcaneSalvage.Rank_Levels.Rank_" + tier.toNumerical()); }
    public double getArcaneSalvageExtractFullEnchantsChance(Salvage.Tier tier) { return config.getDouble("Skills.Salvage.ArcaneSalvage.ExtractFullEnchant.Rank_" + tier.toNumerical()); }
    public double getArcaneSalvageExtractPartialEnchantsChance(Salvage.Tier tier) { return config.getDouble("Skills.Salvage.ArcaneSalvage.ExtractPartialEnchant.Rank_" + tier.toNumerical()); }

    /* SMELTING */
    public int getBurnModifierMaxLevel() { return config.getInt("Skills.Smelting.FuelEfficiency.MaxBonusLevel", 1000); }
    public double getBurnTimeMultiplier() { return config.getDouble("Skills.Smelting.FuelEfficiency.Multiplier", 3.0D); }

    public int getFluxMiningUnlockLevel() { return config.getInt("Skills.Smelting.FluxMining.UnlockLevel", 250); }
    public double getFluxMiningChance() { return config.getDouble("Skills.Smelting.FluxMining.Chance", 33.0D); }

    public int getSmeltingRankLevel(Smelting.Tier tier) { return config.getInt("Skills.Smelting.Rank_Levels.Rank_" + tier.toNumerical()); }

    public int getSmeltingVanillaXPBoostMultiplier(Smelting.Tier tier) { return config.getInt("Skills.Smelting.VanillaXPMultiplier.Rank_" + tier.toNumerical()); }

    /* SWORDS */
    public double getBleedDamagePlayer() { return config.getDouble("Skills.Swords.Bleed.DamagePlayer", 1.0); }
    public double getBleedDamageMobs() { return config.getDouble("Skills.Swords.Bleed.DamageMobs", 2.0); }

    public int getBleedMaxTicks() { return config.getInt("Skills.Swords.Bleed.MaxTicks", 3); }
    public int getBleedBaseTicks() { return config.getInt("Skills.Swords.Bleed.BaseTicks", 2); }

    public boolean getCounterRequiresBlock() { return config.getBoolean("Skills.Swords.Counter.RequiresBlock"); }
    public double getCounterModifier() { return config.getDouble("Skills.Swords.Counter.DamageModifier", 2.0D); }

    public double getSerratedStrikesModifier() { return config.getDouble("Skills.Swords.SerratedStrikes.DamageModifier", 4.0D); }
    public int getSerratedStrikesTicks() { return config.getInt("Skills.Swords.SerratedStrikes.BleedTicks", 5); }

    /* TAMING */
    public int getGoreBleedTicks() { return config.getInt("Skills.Taming.Gore.BleedTicks", 2); }
    public double getGoreModifier() { return config.getDouble("Skills.Taming.Gore.Modifier", 2.0D); }

    public int getFastFoodUnlock() { return config.getInt("Skills.Taming.FastFood.UnlockLevel", 50); }
    public double getFastFoodChance() { return config.getDouble("Skills.Taming.FastFood.Chance", 50.0D); }

    public int getEnviromentallyAwareUnlock() { return config.getInt("Skills.Taming.EnvironmentallyAware.UnlockLevel", 100); }

    public int getThickFurUnlock() { return config.getInt("Skills.Taming.ThickFur.UnlockLevel", 250); }
    public double getThickFurModifier() { return config.getDouble("Skills.Taming.ThickFur.Modifier", 2.0D); }

    public int getHolyHoundUnlock() {return config.getInt("Skills.Taming.HolyHound.UnlockLevel", 375); }

    public int getShockProofUnlock() { return config.getInt("Skills.Taming.ShockProof.UnlockLevel", 500); }
    public double getShockProofModifier() { return config.getDouble("Skills.Taming.ShockProof.Modifier", 6.0D); }

    public int getSharpenedClawsUnlock() { return config.getInt("Skills.Taming.SharpenedClaws.UnlockLevel", 750); }
    public double getSharpenedClawsBonus() { return config.getDouble("Skills.Taming.SharpenedClaws.Bonus", 2.0D); }

    public double getMinHorseJumpStrength() { return config.getDouble("Skills.Taming.CallOfTheWild.MinHorseJumpStrength", 0.7D); }
    public double getMaxHorseJumpStrength() { return config.getDouble("Skills.Taming.CallOfTheWild.MaxHorseJumpStrength", 2.0D); }

    /* UNARMED */
    public double getIronArmMinBonus() { return config.getDouble("Skills.Unarmed.IronArm.BonusMin", 3.0D); }
    public double getIronArmMaxBonus() { return config.getDouble("Skills.Unarmed.IronArm.BonusMax", 8.0D); }
    public int getIronArmIncreaseLevel() { return config.getInt("Skills.Unarmed.IronArm.IncreaseLevel", 50); }
    public boolean getDisarmProtected() { return config.getBoolean("Skills.Unarmed.Disarm.AntiTheft", false); }

    /* WOODCUTTING */
    public int getLeafBlowUnlockLevel() { return config.getInt("Skills.Woodcutting.LeafBlower.UnlockLevel", 100); }
}
