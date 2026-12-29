# MCMMO

**1.0.0 · Minecraft 1.8.8 · Java 8**

Players earn XP by mining, fishing, brewing potions and using other skills. They can compare their skill levels and overall rankings on the leaderboards. Server owners can offer skill purchases through GuiRedeemMCMMO or let everyone train skills from the start.

[Installation](#installation) · [Update notes](Changelog.txt) · [Commands](#commands) · [Skill unlocks](#skill-unlocks) · [Combat skills](#combat-skills) · [All 470 permissions](docs/permissions.md) · [Configuration](#configuration) · [Build from source](#build-from-source)

## Installation

The plugin name and server folder are `MCMMO`. On the first start the plugin moves an existing mixed-case folder into place, including player records, configuration and backups. Keep only one JAR. If two separate folders contain data, startup stops so you can choose which copy to use. Command names, permissions and the file `mcmmo.users` retain their existing spelling.

When another plugin declares a dependency on this build, use `MCMMO` in its plugin descriptor. A server that matches exact names can reject an older mixed-case dependency. Existing Java accessors, metadata and previously issued items remain supported.

1. [Build the plugin](#build-from-source) and stop the server. On an existing installation, back up the MCMMO folder and any external database.
2. Place `MCMMO.jar` in `plugins/`. Keep only one copy of the plugin. Keep the existing `plugins/MCMMO/` folder when upgrading.
3. Start the server to generate the configuration files. Choose how players [unlock skills](#skill-unlocks) before opening the server to players.
4. Restart after editing the files. Test with a non-operator account so the operator defaults do not hide permission issues.

**For a standalone server**, set `Skill_Unlocks.Enabled` to `false` in `plugins/MCMMO/config.yml` to let players train available skills without a purchase. The default is `true`. The [combat skill settings](#combat-skills) apply either way.

## Commands

### Public commands

Players can use these commands without a permission grant.

| Command | Alias | Description |
| --- | --- | --- |
| `/mcmmo` | — | Reserved for the future redeem menu. Currently sends no message. |
| `/mcstats` | `/stats` | Show your skill levels, XP and power level. |
| `/mcnotify` | `/notify` | Toggle ability notifications. |
| `/mcability` | — | Toggle whether right-clicking prepares your abilities. |

MCMMO saves both choices in the player's profile across reconnects, restarts and reloads. `/notify` shares the same preference as `/mcnotify`. Staff changes made with `/mcability <player>` also persist.

- `Abilities.Notifications` defaults to `true`. It controls ability alerts for players who have never used `/mcnotify`. Changing it preserves each player's explicit choice.
- `Abilities.Messages` controls the separate messages for preparing and lowering tools.
- Ability preparation starts enabled for each player. `Abilities.Enabled` still controls whether the server allows abilities. Skill unlocks and permissions still apply.

### Shared permission

Grant **`mcmmo.commands.player`** to unlock all seven commands below. Operators have it by default.

| Command | Aliases | Description |
| --- | --- | --- |
| `/mctop [skill] [page]` | — | Show the overall or skill leaderboard. |
| `/mcrank` | — | Show your position in the rankings. |
| `/inspect <player>` | — | View a nearby player's skill statistics. |
| `/mccooldown` | `/mccooldowns` | Check how long until your abilities are ready. |
| `/mobhealth <hearts\|bar\|disabled>` | `/mcmobhealth` | Choose how mob health appears. |
| `/mcscoreboard` | `/mcsb` | Manage the scoreboard and its display time. |
| `/mcmmo help` | `/mcmmo ?`, `/mcmmo commands` | Show the command guide. |

Checking someone else's rank requires `mcmmo.commands.mcrank.others`. Inspecting distant, offline or hidden players requires the matching `mcmmo.commands.inspect` subpermission.

### Chimaera Wings and MineageCombat

Chimaera Wings are disabled by default. To enable them, set `Items.Chimaera_Wing.Enabled` to `true`. If MineageCombat is installed, MCMMO checks the player's combat tag before the warmup and again before teleporting. A cancelled teleport costs no wings and starts no cooldown. The separate underground misfire penalty still applies when `Prevent_Use_Underground` is enabled.

Moving more than one block from the starting point cancels the warmup, even if the player returns. Death, respawn, a world change or disconnect also cancels it. Reconnecting to the same running server preserves the remaining Chimaera Wing and recent injury cooldowns.

Without MineageCombat, MCMMO uses its own teleport rules. If MineageCombat is enabled but its API is unavailable, MCMMO temporarily blocks wing teleports and logs a warning. Combat denials use `Teleport.Cancelled` in `lang.yml`.

### Staff commands

Grant only the actions a staff member needs. Operators receive the standard staff commands by default. The `mcmmo.admin` group covers conversion and XP rates only. See the [permission reference](docs/permissions.md) for individual actions.

| Command | Permission or group | Description |
| --- | --- | --- |
| `/addlevels [player] <skill> <levels>` | `mcmmo.commands.addlevels` | Add skill levels. |
| `/addxp [player] <skill> <xp>` | `mcmmo.commands.addxp` | Award skill XP. |
| `/mmoedit [player] <skill> <level>` | `mcmmo.commands.mmoedit` | Set a skill level. |
| `/skillreset [player] <skill>` | `mcmmo.commands.skillreset.all` | Reset one skill or all skills. This group includes other players. |
| `/mcability <player>` | `mcmmo.commands.mcability.others` | Toggle another player's ability preparation. |
| `/mcrefresh [player]` | `mcmmo.commands.mcrefresh` | Refresh ability cooldowns. |
| `/mcgod [player]` | `mcmmo.commands.mcgod` | Toggle god mode. |
| `/adminchat [message]` | `mcmmo.chat.adminchat` | Toggle staff chat or send a message with `/ac` or `/a`. |
| `/xprate` | `mcmmo.commands.xprate.all` | Change or reset the XP rate. Alias `/mcxprate`. |
| `/hardcore` | `mcmmo.commands.hardcore.all` | Manage skill loss on death. Alias `/mchardcore`. |
| `/vampirism` | `mcmmo.commands.vampirism.all` | Manage skill transfers on kills. Alias `/mcvampirism`. |
| `/mcimport` | `mcmmo.commands.mcimport` | Import mod material definitions. |
| `/mmoshowdb` | `mcmmo.commands.mmoshowdb` | Identify the active storage backend. |
| `/mcconvert` | `mcmmo.commands.mcconvert.all` | Convert database storage or the experience formula. |
| `/mcremove <player>` | `mcmmo.commands.mcremove` | Delete a player's MCMMO record. |
| `/mcpurge` | `mcmmo.commands.mcpurge` | Purge records that meet the configured cleanup criteria. |

Use the full player name for changes to a profile. For example, if only Alexander is online, typing Alex cannot change or remove Alexander’s data. Commands that support offline players still accept an exact name for an existing offline profile.

For commands with an optional player target, grant the matching `.others` permission when staff need to act on other players. Back up player data before conversion, resets or deletion.

## Vault economy

MCMMO can read a player's balance and check available funds through Vault 1.7.4 and an economy provider such as EssentialsX. Vault is optional for MCMMO. The plugin checks the active economy on demand so a provider can finish enabling after MCMMO starts. If no provider or account is available, the balance stays unavailable.

The built-in connection is read-only. It never charges players. The base `/mcmmo` command remains silent. The separate GuiRedeemMCMMO shop still handles purchases and level credits.

## Skill unlocks

With `Skill_Unlocks.Enabled` set to `true`, players can buy access through `/redeem` or receive an unlock from a rank. The purchase menu comes from **GuiRedeemMCMMO 1.0.0**, which requires Vault and an economy provider. Operators bypass purchases automatically.

### Upgrading skill permissions

1. If you use the shop, update both JARs together. Keep `plugins/GuiRedeemMCMMO/purchases.ledger` so players regain their purchases at login.
2. Update manual grants and denials for players and ranks to the `mcmmo.unlock.<skill>` permissions below. Review `mcmmo.*` grants, since some permissions plugins expand them to include every unlock.
3. Keep existing skill and command permissions. For example, `mcmmo.unlock.mining` bypasses the purchase, `mcmmo.skills.mining` grants access to the skill, and `mcmmo.commands.mining` controls the `/mining` command.

| Skill command | Unlock permission |
| --- | --- |
| `/acrobatics` | `mcmmo.unlock.acrobatics` |
| `/alchemy` | `mcmmo.unlock.alchemy` |
| `/archery` | `mcmmo.unlock.archery` |
| `/axes` | `mcmmo.unlock.axes` |
| `/excavation` | `mcmmo.unlock.excavation` |
| `/fishing` | `mcmmo.unlock.fishing` |
| `/herbalism` | `mcmmo.unlock.herbalism` |
| `/mining` | `mcmmo.unlock.mining` |
| `/repair` | `mcmmo.unlock.repair` |
| `/swords` | `mcmmo.unlock.swords` |
| `/taming` | `mcmmo.unlock.taming` |
| `/unarmed` | `mcmmo.unlock.unarmed` |
| `/woodcutting` | `mcmmo.unlock.woodcutting` |

By default, **`/salvage`** requires Fishing and Repair, and **`/smelting`** requires Mining and Repair. See [child.yml](src/main/resources/child.yml) for the parent skills.

### Combat skills

Archery, Axes, Swords and Unarmed each use two switches under `Skills.<skill>` in `plugins/MCMMO/config.yml`. **Both switches default to `false` for all four skills.** Existing files keep their values. When upgrading, check each `Enabled_For_PVE` entry because earlier builds set it to `true`. Restart after editing.

| `Enabled_For_PVP` | `Enabled_For_PVE` | Where the skill works |
| --- | --- | --- |
| `false` | `false` | Disabled for everyone, including operators |
| `true` | `false` | Against players and tamed animals |
| `false` | `true` | Against other mobs |
| `true` | `true` | Both types of combat |

The server still applies normal combat rules and global XP settings. Disabled skills retain saved levels and purchases. They earn no XP, contribute no power or rankings, and stay hidden in the matching GuiRedeemMCMMO menu. Enabling either mode makes the skill available again. Each new shop entry defaults to $25,000 in `GuiRedeemMCMMO/skills.yml`. Standard level caps still apply.

## Configuration

The server stores its active files under `plugins/MCMMO/`. Restart after making changes.

| File | What to edit |
| --- | --- |
| [config.yml](src/main/resources/config.yml) | Skill caps, storage, unlocks, sounds and optional head rewards. |
| [lang.yml](docs/lang.yml) | Player messages, item labels and command replies. The plugin updates older generated files on startup. Edit `MCMMO.NoPermission` for denials and `Commands.Help` for help text. |
| [advanced.yml](src/main/resources/advanced.yml) | Ability mechanics and skill-specific settings. |
| [experience.yml](src/main/resources/experience.yml) | XP values and progression. |
| [potions.yml](src/main/resources/potions.yml) | Alchemy recipes, potion strength and duration. |
| [treasures.yml](src/main/resources/treasures.yml) | Treasure drops and rewards. |
| [child.yml](src/main/resources/child.yml) | Parent skills for Smelting and Salvage. |
| [repair.vanilla.yml](src/main/resources/repair.vanilla.yml) | Repair materials and requirements under `Repairables`. |
| [salvage.vanilla.yml](src/main/resources/salvage.vanilla.yml) | Salvage materials and requirements under `Salvageables`. |

### Updating messages

MCMMO keeps server diagnostics, configuration validation and the staff alert for a failed profile load in the plugin. Players still receive the editable messages in `Profile.Loading.Success` and `Profile.Loading.Failure`. The staff alert uses your shared prefix. Both the online version check and its notifications have been removed.

Edit `plugins/MCMMO/lang.yml` and restart the server. Keep its two header lines. When the message list changes, MCMMO saves the original under `plugins/MCMMO/recovery/`, adds missing entries and removes retired ones. Custom translations stay in place. The upgrade can regroup entries and move comments to the top of their section. With `General.Config_Update_Overwrite` set to `false`, review `lang.yml.new` instead.

The first section in [lang.yml](docs/lang.yml) controls common command replies.

| Key | Where it appears |
| --- | --- |
| `MCMMO.Prefix` | Regular chat notifications. A single space separates the prefix and message. Set it to an empty string to disable it. |
| `MCMMO.NoPermission` | A player lacks permission to use a command or subcommand. |
| `MCMMO.InGameOnly` | A player-only command runs from the console. |
| `MCMMO.PlayerNotFound` | No matching player exists, the command needs an online player, or the profile is still loading. |
| `MCMMO.IncorrectUsage` | Invalid command syntax. Keep `%usage%` to include the slash, command and arguments. |
| `MCMMO.NoSkillNote` | The note about hidden skills on the stats screen. |

The five replies and labels below `Prefix` keep their own formatting. Version lines, headings, help, skill details, scoreboards, item names and lore also keep their own formatting. Existing text inside these entries, including a literal `[MCMMO]`, stays visible.

Head reward names, lore and messages are under `Head_Rewards`. The admin chat prefix is under `Chat.AdminPrefix`. When creating the language file for the first time, MCMMO imports existing text from older configs. [Language file details](BACKPORT.md#editing-messages) cover upgrades and troubleshooting.

Messages support `&` color codes. Keep numbered values such as `{0}` in translated messages. Head rewards use `%victim%` for the defeated player and `%credits%` for the reward amount. These tokens belong to MCMMO's message templates. Head rewards are off by default and use GuiRedeemMCMMO for credit payouts.

See the [configuration and compatibility guide](BACKPORT.md) for migration details, optional WorldGuard and Factions support, and potion examples.

### Data and recovery

Local player records live in `plugins/MCMMO/mcmmo.users`. The plugin stores the previous XP formula in `plugins/MCMMO/formula.yml`. Keep both files and `upgrades.yml` under plugin control.

The two preferences use a previously retired field in the local player record. Back up `mcmmo.users` before downgrading because older builds clear that field. MySQL servers store the preferences in the existing `huds` table. On the first upgrade, the database account needs `ALTER` permission to add the `mcnotify` and `mcability` columns.

On the first start after an upgrade, MCMMO copies the player records and formula from `flatfile/` or `FlatFileStuff/` into the main folder and verifies the copies. It moves the original directory, including any other old files, into `recovery/legacy-data-<id>/`. Empty old folders are removed. If copies disagree, startup stops before overwriting any data. Use a matching set of player data and formula files before restarting.

Settings for earning XP belong in `experience.yml`. Keep spare copies of repair and salvage configs outside the plugin folder because MCMMO loads additional `repair.*.yml` and `salvage.*.yml` files.

If a data file is malformed, MCMMO can refuse to enable and report the file and record in the console. Stop the server, keep a copy of the affected files and restore the matching data from a known good backup. A refusal to overwrite a file changed while running means newer in-memory changes may still be unsaved.

- With shutdown backups enabled, `backup/` contains dated ZIPs of the local settings, translations, flat files, mod definitions and optional head rewards data. Manual `/mcconvert` jobs also require a local backup. Keep ZIPs private because they can contain database credentials and the head rewards key.
- Check `recovery/` for original records saved before flat-file migrations or purges. Recovery files are kept separately from ZIP rotation.
- Back up an external database, symlink targets and world folders separately. Local archives do not include those. Restore player data and its corresponding XP formula together.
- `Commands.mcconvert.Failed` in `lang.yml` controls the message when a conversion stops. Existing translations are preserved and missing keys fall back to the bundled text.

## Build from source

Use JDK 8 and Maven 3.9.9 in the directory containing [pom.xml](pom.xml).

```sh
mvn clean package
```

Maven runs the tests and builds **`target/MCMMO.jar`**. Install this file. The intermediate `original-` JAR lacks the bundled database libraries.

## Credits and license

This Minecraft 1.8.8 build is maintained by **DebuffPvP** and based on [MCMMO](https://github.com/MCMMO-Dev/MCMMO). The [backport guide](BACKPORT.md) identifies the upstream source revisions.

Original contributors include nossr50, GJ, NuclearW, bm01, Glitchfinder, TfT_02, t00thpick1, Riking, gmcferrin and shatteredbeam. Thanks to EasyMFnE for Alchemy.

[GNU General Public License v3.0](LICENSE)
