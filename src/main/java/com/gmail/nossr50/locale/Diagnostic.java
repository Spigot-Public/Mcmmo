package com.gmail.nossr50.locale;

/**
 * Built-in server diagnostics. These have to work before configuration and
 * translations load, during a failed startup, and while the server shuts down.
 */
public enum Diagnostic {
    // Alchemy
    ALCHEMY_DEFINITIONS("Expected a section of potion definitions"),
    ALCHEMY_INGREDIENT_LIST("Expected a list of ingredients"),
    ALCHEMY_INVALID_INGREDIENT("Skipping {0} ({1})"),
    ALCHEMY_INVALID_POTION("Skipping potion ({0})"),
    ALCHEMY_INVALID_RECIPE("Skipping recipe ({0})"),
    ALCHEMY_NON_TEXT_INGREDIENT("Skipping non-text ingredient {0}"),

    // Backup
    BACKUP_CLEANED("Cleaned backup files. Deleted {0} of {1} files."),

    // BlockStorage
    BLOCK_STORAGE_CONVERTED("Finished converting the storage for {0}."),
    BLOCK_STORAGE_CONVERTING("Converting block storage for {0} to a new format."),

    // Config
    CONFIG_BACKED_UP("Your old file has been renamed to {0}.old and has been replaced by an updated version."),
    CONFIG_DISABLED("Errors were found in {0}! MCMMO was disabled!"),
    CONFIG_ERRORS("Errors have been found in: {0}"),
    CONFIG_INVALID_ENCHANTMENT("Skipping invalid enchantment in treasures.yml: {0}"),
    CONFIG_INVALID_PARENT("{0} is not a valid skill type, or is a child skill!"),
    CONFIG_ISSUE("{0}"),
    CONFIG_ISSUES("The following issues were found:"),
    CONFIG_LEGACY_TREASURES("Ignoring obsolete Treasures section in treasures.yml. Existing treasure settings have been preserved."),
    CONFIG_OUTDATED("You are using an old version of the {0} file."),
    CONFIG_POTION_WARNING("{0} {1} - {2}"),
    CONFIG_RELOADING("Reloading {0} with new values..."),
    CONFIG_RENAME_FAILED("Failed to rename {0} to {1}!"),
    CONFIG_UPDATE_FAILED("Could not update {0}. Original file preserved."),

    // Database
    DATABASE_BATCH_SAVED("{0} entries written while saving UUID batch"),
    DATABASE_CONVERSION_PROGRESS("Conversion progress: {0} users at {1} users/second"),
    DATABASE_CONVERSION_STOPPED("MCMMO conversion stopped"),
    DATABASE_LIMIT_SKILL("Truncating {0} to configured max level for player {1}"),
    DATABASE_MIGRATED("Migrated {0}. Original files preserved in {1}"),
    DATABASE_PURGE_INACTIVE("Purging inactive users older than {0} months..."),
    DATABASE_PURGE_OLD("Purging old users..."),
    DATABASE_PURGE_POWERLESS("Purging powerless users..."),
    DATABASE_PURGED("Purged {0} users from the database."),
    DATABASE_READ_FAILED("Exception while reading {0} (Are you sure you formatted it correctly?){1}"),
    DATABASE_SAVE_FAILED("Could not save MCMMO user {0}"),
    DATABASE_UUIDCOMPLETE("UUID upgrade completed!"),
    DATABASE_UUIDFETCH_FAILED("Unable to fetch UUIDs!"),
    DATABASE_UUIDSTART("Starting to check and update UUIDs, total amount of users: {0}"),
    DATABASE_USER_MISSING("No matching MCMMO record for {0}"),
    DATABASE_USER_READ_FAILED("Exception while reading {0} during user {1} (Are you sure you formatted it correctly?) {2}"),

    // Formula
    FORMULA_SAVE_FAILED("Could not save {0}. {1}"),

    // Heads
    HEADS_COOLDOWN_FAILED("Could not persist the victim's head cooldown. Skipping drop."),
    HEADS_ENABLE_FAILED("Could not enable MCMMO head rewards"),
    HEADS_MISSING_PROVIDER("Head rewards require GuiRedeemMCMMO with credit voucher support. No heads will drop until it is available."),
    HEADS_REDEEM_FAILED("Unable to redeem MCMMO head {0}"),

    // Import
    IMPORT_COMPLETE("Import finished! Created {0} files!"),
    IMPORT_COPY_LOG("Copy and paste latest.log to {0} and rename it to import.log"),
    IMPORT_CREATE_FILE("Could not create output file! {0}"),
    IMPORT_CREATE_FOLDER("Could not create output directory! {0}"),
    IMPORT_CREATING("Creating {0}"),
    IMPORT_DELETE_FILE("Not able to delete old output file! {0}"),
    IMPORT_MISSING_FILE("Could not find {0} ! (No such file or directory)"),
    IMPORT_STARTING("Starting import of mod materials..."),
    IMPORT_UNKNOWN_TYPE("Something went wrong!! type is {0}"),

    // MineageCombat
    MINEAGE_COMBAT_UNAVAILABLE("Cannot check MineageCombat tags. Blocking Chimaera Wing teleports until the service is available."),

    // Mods
    MODS_CALL_OF_WILD("Incomplete Call of the Wild information. This entity will not be able to be summoned by Call of the Wild."),
    MODS_DISABLED("Cauldron implementation found, but the custom {0} config for MCMMO is disabled!"),
    MODS_ENABLE("To enable, set {0} to TRUE in config.yml."),
    MODS_ENTITY_WARNING("This custom entity may not function properly."),
    MODS_INCOMPLETE_REPAIR("Incomplete repair information. This item will be unrepairable. - {0}"),
    MODS_INVALID_CLASS("Invalid class ({0}) detected for {1}."),
    MODS_INVALID_MATERIAL("Invalid material name. This item will be skipped. - {0}"),

    // Plugin
    PLUGIN_BACKUP_MISSING("Backup class not found!"),
    PLUGIN_COMPAT_MISSING("NoCheatPlus plugin found, but CompatNoCheatPlus was not found!"),
    PLUGIN_COMPAT_WARNING("MCMMO will not work properly alongside NoCheatPlus without CompatNoCheatPlus"),
    PLUGIN_ENABLE_FAILED("There was an error while enabling MCMMO!"),
    PLUGIN_HEALTH_BAR("HealthBar plugin found, MCMMO's healthbars are automatically disabled."),
    PLUGIN_JAR_WARNING("Please do not replace the MCMMO jar while the server is running."),
    PLUGIN_SHUTDOWN_FAILED("Shutdown failed for {0}"),

    // Profile
    PROFILE_INVALID_SKILL("Invalid MCMMO skill ({0})"),
    PROFILE_LOAD_FAILED("Giving up on attempting to load the PlayerProfile for {0}"),
    PROFILE_LOGGED_OUT("Aborting profile loading recovery for {0} - player logged out"),
    PROFILE_MISSING("A valid MCMMOPlayer object could not be found for {0}."),
    PROFILE_SAVE_FAILED("PlayerProfile saving failed for player: {0} {1}"),

    // SQL
    SQL_ACCOUNT_FAILED("Unable to create new user account in DB"),
    SQL_ADD_UUIDS("Adding UUIDs to MCMMO MySQL user table..."),
    SQL_ALCHEMY("Updating MCMMO MySQL tables for Alchemy..."),
    SQL_BLAST_MINING("Updating MCMMO MySQL tables for Blast Mining..."),
    SQL_COOLDOWNS_FAILED("Failed to update cooldowns for {0}"),
    SQL_CREATE_FAILED("Failed to create new account for {0}"),
    SQL_DISPLAY_FAILED("Failed to update hud settings for {0}"),
    SQL_DROP_UNIQUENESS("Updating MCMMO MySQL tables to drop name uniqueness..."),
    SQL_EXCEPTION("SQLException: {0}"),
    SQL_EXPERIENCE_FAILED("Failed to update experience for {0}"),
    SQL_FISHING("Updating MCMMO MySQL tables for Fishing..."),
    SQL_HEALTH_BARS("Updating MCMMO MySQL tables for mob healthbars..."),
    SQL_INDEX_TABLES("Indexing tables, this may take a while on larger databases"),
    SQL_LOCATION("Location: {0} {1} {2}"),
    SQL_LOGIN_FAILED("Failed to update last login for {0}"),
    SQL_ORPHANS("Killing orphans"),
    SQL_REMOVE_HUD("Removing Spout HUD type from huds table..."),
    SQL_SCOREBOARD_TIPS("Updating MCMMO MySQL tables for scoreboard tips..."),
    SQL_SKILLS_FAILED("Failed to update skills for {0}"),
    SQL_STATE("SQLState: {0}"),
    SQL_VENDOR_ERROR("VendorError: {0}"),

    // Shutdown
    SHUTDOWN_BLOCKS("placed blocks"),
    SHUTDOWN_BREWING("brewing"),
    SHUTDOWN_CLEANUP("block cleanup"),
    SHUTDOWN_FORMULA("formula.yml"),
    SHUTDOWN_PLAYERS("player cleanup"),
    SHUTDOWN_PROFILES("player profiles"),
    SHUTDOWN_SCOREBOARDS("scoreboards"),

    // Taming
    TAMING_PROTECTION_FAILED("Could not verify wolf PvP protection. Blocking the attack."),

    // Validation
    VALIDATION_ABOVE_OR_DISABLED("{0} should be greater than 0, or -1!"),
    VALIDATION_ABOVE_OR_DISABLED_CUTOFF("{0} should be greater than 0 or -1!"),
    VALIDATION_AT_LEAST("{0} should be at least {1}!"),
    VALIDATION_AT_MOST("{0} should be less than or equal to {1}!"),
    VALIDATION_BETWEEN("{0} should be between {1} and {2}!"),
    VALIDATION_BOOLEAN("{0} must be true or false."),
    VALIDATION_DISPLAY_TIME("{0} cannot be 0! Set to -1 to disable or set a valid value."),
    VALIDATION_DROP_CHANCE("{0} has an invalid Drop_Chance: {1}"),
    VALIDATION_DROP_LEVEL("{0} has an invalid Drop_Level: {1}"),
    VALIDATION_DUPLICATE_ANVIL("Cannot use the same item for Repair and Salvage anvils!"),
    VALIDATION_DYE_COLOR("Invalid Dye_Color: {0}"),
    VALIDATION_ENCHANT_RATE("The enchant drop rate for {0} items that are {1} should be between 0.0 and 100.0!"),
    VALIDATION_GREATER_OR_EQUAL("{0} should be greater than or equal to {1}!"),
    VALIDATION_GREATER_THAN("{0} should be greater than {1}!"),
    VALIDATION_INVALID("{0} is invalid!"),
    VALIDATION_INVALID_MATERIAL_SETTING("{0} is invalid!!"),
    VALIDATION_ITEM_DATA("Invalid item data in {0}.{1}"),
    VALIDATION_ITEM_RATE("The item drop rate for {0} items that are {1} should be between 0.0 and 100.0!"),
    VALIDATION_ITEM_TYPE("{0} has an invalid ItemType of {1}"),
    VALIDATION_MATERIAL("Invalid material: {0}"),
    VALIDATION_MATERIAL_TYPE("{0} has an invalid MaterialType of {1}"),
    VALIDATION_MAXIMUM_DURABILITY("Maximum durability of {0} must be greater than 0!"),
    VALIDATION_MAXIMUM_QUANTITY("Maximum quantity of {0} must be greater than 0!"),
    VALIDATION_MINIMUM_INTERVAL("{0} should be greater than, or equal to {1}!"),
    VALIDATION_MINIMUM_LEVEL("{0} has an invalid MinimumLevel of {1}"),
    VALIDATION_MINIMUM_QUANTITY("Minimum quantity of {0} must be greater than 0!"),
    VALIDATION_POSITIVE("{0} must be greater than 0!"),
    VALIDATION_POTION("Invalid potion at {0}.{1} ({2})"),
    VALIDATION_RANGE("{0} only accepts values from {1} to {2}!"),
    VALIDATION_RARITY("Invalid Rarity for item: {0}"),
    VALIDATION_REPAIR_MATERIAL("{0} has an invalid repair material: {1}"),
    VALIDATION_SALVAGE_MATERIAL("{0} has an invalid salvage material: {1}"),
    VALIDATION_SCOREBOARD_OUTPUT("Either Board or Print in {0} must be true!"),
    VALIDATION_TOTAL_ENCHANT_RATE("The total enchant drop rate for {0} should be between 0.0 and 100.0!"),
    VALIDATION_TOTAL_ITEM_RATE("The total item drop rate for {0} should be between 0.0 and 100.0!"),
    VALIDATION_TREASURE_AMOUNT("Amount of {0} must be greater than 0! {1}"),
    VALIDATION_TREASURE_DATA("Data of {0} is invalid! {1}"),
    VALIDATION_TREASURE_XP("{0} has an invalid XP value: {1}");

    private final String pattern;

    Diagnostic(String pattern) {
        this.pattern = pattern;
    }

    public String text() {
        return pattern;
    }

    public String format(Object... values) {
        return LocaleLoader.render(pattern, values);
    }
}
