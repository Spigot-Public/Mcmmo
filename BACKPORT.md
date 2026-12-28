# mcMMO 1.0.0 for Minecraft 1.8.8

This custom build for DebuffPvP uses the January 28, 2016
[mcMMO 1.5.04-SNAPSHOT source](https://github.com/mcMMO-Dev/mcMMO/commit/6a0529f02de3d798fa861a5b2302ac80bf3241f3).
It adapts selected changes from the later
[1.5.04 release](https://github.com/mcMMO-Dev/mcMMO/commit/31b83becada7404356c65e267765d2bb956e0e80).
The version shown by Bukkit is specific to this build. The original project
credits and license are included. Changes were made on December 27, 2026.

## Skill progression

This build is paired with GuiRedeemMCMMO 1.0.0. Players buy access in /redeem
and use the same menu to convert credits to levels. Nine primary skill caps
default to 2000 for new installations. These caps are configurable individually.
The access checks run in mcMMO. Operators bypass the purchase requirement.
Archery, Axes, Swords and Unarmed default to disabled. Each uses its own
`Enabled_For_PVP` and `Enabled_For_PVE` settings. Check both values when
upgrading because existing configuration files keep their settings.
Disabling both modes preserves saved progress and excludes the skill from
power, rankings and the shop. Offline rankings use the available skills.
Online power counts the skills a player can access.

Set `Skill_Unlocks.Enabled` to `false` and restart to skip purchases.
The combat settings still apply. Plugins can check server availability with
`ExperienceAPI.isSkillAvailable(String)` before checking individual unlocks.
Keep the separate head option off unless you want PvP head rewards.
WorldGuard 6 and MassiveCore-based Factions are optional. Owned wolf attacks
check protected areas and combat rules. A detected incompatible provider blocks
wolf PvP when protection cannot be verified.

## Installation

1. Stop the server. Back up the old JAR and the entire mcMMO folder. Back up the database too if you use MySQL.
2. Replace both old JARs. Use the matching GuiRedeemMCMMO with Vault and an economy provider. Keep existing player data and both plugin folders. See the companion README for migration and credit storage.
3. Start the server and check the log for configuration warnings. Check a known player's skills and a brewing recipe before opening the server.

Existing numeric potion recipes and legacy potion rewards still work. Alchemy itself has no extra dependency. This build defaults to half volume.

```yaml
Sounds:
    MasterVolume: 0.5
```

Use `0.0` to mute mcMMO effects or `0.5` for half volume. Individual sound
switches still apply. The upstream update check defaults to off for new installs.

## Editing messages

On startup, mcMMO creates `plugins/mcMMO/lang.yml` from the selected language
and the server's current settings. The first import reads head rewards and chat
prefixes from `config.yml`. Your configuration stays intact. Edit messages in `lang.yml` after the first start. Restart to apply edits.

- Use `mcMMO.NoPermission` for command and subcommand permission denials,
  including aliases and locked skills. Party level, membership, cooldown and
  usage messages remain separate. Server filters and other plugins can block
  commands before they reach mcMMO.
- `/mcmmo` is silent and reserved for the future redeem menu. The plugin
  keeps `mcMMO.Description` for compatibility with existing language files.
- `MOTD.Version` controls the version in the login message. Keep `{0}` for the version.
- Use `Commands.Help` for help rows and `Commands.Usage` for usage messages.
  Permission checks still determine which help rows appear.
- Keep the original placeholder numbers. Use `&` color codes or legacy color names
  such as `[[GOLD]]`. Head rewards use `%victim%` and `%credits%`.
- A missing key uses its default. For invalid YAML, check the console, correct
  the file and restart. mcMMO leaves your edited file in place. To regenerate
  all entries, move the file aside before starting the server.
- Messages sent by other plugins remain in their own files. Keep potion recipes,
  treasure item definitions and gameplay settings in their existing files.
  Internal debug traces and exception details stay in the server log.

## Command permissions

- Grant `mcmmo.commands.player` to enable `/mctop`, `/mcrank`, `/inspect`,
  `/mccooldown`, `/mobhealth`, `/mcscoreboard`, `/party`, `/partychat`,
  `/ptp` and `/mcmmo help`. Operators receive it by default. This also
  applies to aliases, including `/pc`, `/p`, `/mcmmo ?` and `/mcmmo commands`.
  Legacy individual command grants alone cannot open these commands.
- `/mcmmo`, `/mcstats`, `/mcnotify` and the personal `/mcability` toggle
  are public. Toggling another player's abilities still requires
  `mcmmo.commands.mcability.others`.
- The shared node preserves party level requirements, specific subcommand
  denials, world restrictions and staff-only actions. Replace direct grants
  and denials of `mcmmo.commands.party` with `mcmmo.commands.player`.
  Leave action nodes such as `mcmmo.commands.party.create` unchanged.
  The existing `mcmmo.commands.party.all` and `mcmmo.commands.party.*`
  groups include the new shared permission through Bukkit inheritance.
- Inspecting distant, offline or hidden players requires the applicable
  additional permissions. Party chat and party teleport check the same
  action permissions when entered through `/party` as through the shortcuts.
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
`target/mcMMO.jar`. The file prefixed with `original-` lacks the bundled database libraries.
