# MCMMO 1.0.0 for Minecraft 1.8.8

This custom build for DebuffPvP uses the January 28, 2016
[MCMMO 1.5.04-SNAPSHOT source](https://github.com/MCMMO-Dev/MCMMO/commit/6a0529f02de3d798fa861a5b2302ac80bf3241f3).
It adapts selected changes from the later
[1.5.04 release](https://github.com/MCMMO-Dev/MCMMO/commit/31b83becada7404356c65e267765d2bb956e0e80).
The version shown by Bukkit is specific to this build. The original project
credits and license are included. Changes were made on December 27, 2026.

## Skill progression

Players convert credits to levels through the built-in `/mcmmo` menu.
Configure its items, messages and per-skill unlock prices in `Credits.yml`.
A positive entry in `Prices` offers a one-time Vault purchase. Missing prices
and zero values keep skills off sale. Locked icons use `LockedSkills.Lore`.
Clicking a priced skill buys it. The slot switches to redemption in the same
menu after payment and ownership are recorded.
Previous purchases remain in `credits.db` across restarts. Nine primary skill caps
default to 2000 for new installations. These caps are configurable individually.
The access checks run in MCMMO. Operators bypass the unlock check.
The nine primary skills determine offline rankings. Online power counts
the skills a player can access. Salvage and Smelting derive their levels
from the parent list in `child.yml`. An empty list uses the bundled parents.
Wolf attacks use `Skills.Taming.Gore` for bleeding damage and `Particles.Pummel`
for the knockback effect.

Set `Skill_Unlocks.Enabled` to `false` and restart to skip individual unlock checks.
Plugins can check server availability with
`ExperienceAPI.isSkillAvailable(String)` before checking individual unlocks.
Keep the separate head option off unless you want PvP head rewards.
WorldGuard 6 and MassiveCore-based Factions are optional. Owned wolf attacks
check protected areas and combat rules. A detected incompatible provider blocks
wolf PvP when protection cannot be verified.

## Installation

1. Stop the server. Back up the old JAR and the entire MCMMO folder. Back up the database too if you use MySQL.
2. Replace MCMMO.jar. Keep your player data and the existing plugin folder. Back up credit data before retiring any external credit plugin.
3. Start the server and check the log for configuration warnings. Check a known player's skills and a brewing recipe before opening the server.

Existing numeric potion recipes and legacy potion rewards still work. Alchemy itself has no extra dependency. This build defaults to half volume.

```yaml
Sounds:
    MasterVolume: 0.5
```

Use `0.0` to mute MCMMO effects or `0.5` for half volume. Individual sound
switches still apply.

## Editing messages

On startup, MCMMO creates `plugins/MCMMO/lang.yml` using the server locale.
On first creation it also imports any head reward text and admin chat prefix
from older `config.yml` files. Edit `Head_Rewards` and `Chat.AdminPrefix` in
`lang.yml` after that. Restart the server to load changes.

Leave the first two lines in place. When a generated language file needs an
update, MCMMO keeps an exact copy under `plugins/MCMMO/recovery/` before
replacing the original. The new file includes missing keys, drops retired
entries and refreshes known old default wording. Custom translations are
preserved. Formatting is regenerated and comments can move to the top of
their section. Files that already match require no writes. Set
`General.Config_Update_Overwrite` to `false` to stage `lang.yml.new` instead.

- Use `MCMMO.NoPermission` for command and subcommand permission denials,
  including aliases and locked skills. Cooldown and usage messages remain
  separate. Server filters and other plugins can block
  commands before they reach MCMMO.
- `/mcmmo` opens the redemption menu. `/credits` handles balances and payments.
  `Commands.Description.mcmmo` sets the command list description only.
- `MOTD.Version` controls the version in the login message. Keep `{0}` for the version.
- `MCMMO.Prefix` applies once to regular notifications. Leave it blank to
  turn it off. The shared command replies, version, headings, help, stats,
  item text and admin chat keep their own formatting.
- `MCMMO.InGameOnly` replaces `Commands.NoConsole`. `MCMMO.PlayerNotFound`
  replaces `Commands.DoesNotExist`, `Commands.Offline` and `Commands.NotLoaded`.
  Existing shared values take priority. Otherwise the first customized lookup
  message in that order becomes the shared reply.
- `MCMMO.IncorrectUsage` replaces the four numbered usage templates.
  Keep `%usage%` to insert the complete command syntax. Use `Commands.Usage`
  for argument labels and `Commands.Help` for help rows. Permission checks
  still determine which help rows appear.
- Keep the original placeholder numbers. Use `&` color codes or legacy color names
  such as `[[GOLD]]`. Head rewards use `%victim%` and `%credits%`.
- If the file is invalid, check the console, correct it and restart. Invalid
  files, hand-written overrides without the generated header, symbolic links
  and files generated for another locale are left in place. Missing entries
  still use defaults in memory. Move a file aside to regenerate all entries.
- Use `Commands.Database` for the storage names displayed by `/mmoshowdb`.
  Editing usage text and display labels does not change command syntax.
- The plugin supplies server diagnostics, configuration validation errors
  and the staff alert for failed profile loads. The player messages under
  `Profile.Loading` remain editable. `Commands.Chat.Console` names the chat
  sender when the console uses admin chat.
- The plugin no longer checks for online updates or sends update notices.
  Older configuration files can retain unused update settings. The server
  can keep its shared Updater folder for other plugins.
- Messages sent by other plugins remain in their own files. Keep potion recipes,
  treasure item definitions and gameplay settings in their existing files.
  Internal debug traces and exception details stay in the server log.

## Command permissions

- Grant `mcmmo.commands.player` to enable `/mctop`, `/mcrank`, `/inspect`,
  `/mccooldown`, `/mobhealth`, `/mcscoreboard` and `/mcmmo help`. Operators
  receive it by default. This also applies to aliases, including `/mcsb`,
  `/mccooldowns`, `/mcmobhealth`, `/mcmmo ?` and `/mcmmo commands`.
  Legacy individual command grants alone cannot open these commands.
- `/mcmmo` and `/mcstats` are public. Players change their own notifications
  and ability preparation directly in the `/mcmmo` menu.
- Inspecting distant, offline or hidden players requires the applicable
  additional permissions. Use `mcmmo.commands.mcrank.others` to check another player's rank.
- Database and experience conversion have separate permissions. An explicit
  denial takes precedence over the legacy conversion grant. Skill resets
  respect individual denials even when the requested target is `all`.
- Hardcore and Vampirism use independent toggle and modification permissions.

## Alchemy

New installations get named recipes in `potions.yml`. Here are two example entries
under `Potions`. The bundled file has the complete recipe links.

```yaml
Potions:
    POTION_OF_STRENGTH_II:
        Material: POTION
        PotionData:
            PotionType: STRENGTH
            Upgraded: true
    POTION_OF_STRENGTH_EXTENDED:
        Material: POTION
        PotionData:
            PotionType: STRENGTH
            Extended: true
```

Choose one variant per entry. Use `SPLASH_POTION` as the material for splash
variants. The plugin encodes these as normal 1.8 potion items using their legacy
data values. The names in this file are recipe identifiers. `Name` and `Lore`
control display text and support ampersand colors. For custom effects, see the
bundled `UNCRAFTABLE` recipes. The effect format is type, amplifier and duration
in ticks. Avoid defining the same data value twice. Existing numeric keys and
named recipes can share a file if each item has a unique data value.

The optional `PotionData` format also works for potion rewards in `treasures.yml`.
For example, this entry under the Witch section gives a splash Speed II potion.

```yaml
SPLASH_POTION|0|SPEED:
    PotionData:
        PotionType: SPEED
        Upgraded: true
    Amount: 1
    XP: 0
    Drop_Chance: 1.0
    Drop_Level: 0
```

The existing `POTION_SPEED` format remains supported. Lingering potions, brewing
fuel and other mechanics introduced in Minecraft 1.9 are outside this build.

## Other changes

- Brewing checks the ingredient and stand before applying results. Cancelled events or modified contents abort the transaction without awarding Alchemy XP. Potion stages account for custom effects and upgrades.
- The config updater keeps user settings and comments when adding defaults. It validates the result before replacing the file. `General.Config_Update_Overwrite: false` writes a separate `.new` file. Invalid YAML stops startup and leaves the problem file available for repair.
- Block drops and salvage use centered positions. Green Thumb and Shroom Thumb handle ingredient consumption more carefully. Interaction checks cover the 1.8 wood fences and gates. Double drops handle missing item data.
- Enchantment lookups support Depth Strider and Bukkit names. Console `mctop` output is plain text. French and German translations have been updated.

## Building

Use JDK 8 with Maven 3.9.9 and run `mvn clean package` in the directory containing
`pom.xml`. This runs the configuration and potion tests and produces
`target/MCMMO.jar`. The file prefixed with `original-` lacks the bundled database libraries.
