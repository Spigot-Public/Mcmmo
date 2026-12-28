# mcMMO

**1.0.0 · Minecraft 1.8.8 · Java 8**

Players earn XP by mining, fishing, brewing potions and using other skills. They can form parties, share XP and compare their rankings. Server owners can offer skill purchases through GuiRedeemMCMMO or let everyone train skills from the start.

[Installation](#installation) · [Update notes](Changelog.txt) · [Commands](#commands) · [Skill unlocks](#skill-unlocks) · [Combat skills](#combat-skills) · [All 507 permissions](docs/permissions.md) · [Configuration](#configuration) · [Build from source](#build-from-source)

## Installation

1. [Build the plugin](#build-from-source) and stop the server. On an existing installation, back up the mcMMO folder and any external database.
2. Place `mcMMO.jar` in `plugins/`. Keep only one copy of the plugin. Keep the existing `plugins/mcMMO/` folder when upgrading.
3. Start the server to generate the configuration files. Choose how players [unlock skills](#skill-unlocks) before opening the server to players.
4. Restart after editing the files. Test with a non-operator account so the operator defaults do not hide permission issues.

**For a standalone server**, set `Skill_Unlocks.Enabled` to `false` in `plugins/mcMMO/config.yml` to let players train available skills without a purchase. The default is `true`. The [combat skill settings](#combat-skills) apply either way.

## Commands

### Public commands

Players can use these commands without a permission grant.

| Command | Alias | Description |
| --- | --- | --- |
| `/mcmmo` | — | Reserved for the future redeem menu. Currently sends no message. |
| `/mcstats` | `/stats` | Show your skill levels, XP and power level. |
| `/mcnotify` | `/notify` | Toggle ability notifications. |
| `/mcability` | — | Toggle whether right-clicking prepares your abilities. |

### Shared permission

Grant **`mcmmo.commands.player`** to unlock all ten commands below. Operators have it by default.

**Upgrading an existing server?** Replace direct grants and denials of `mcmmo.commands.party` with `mcmmo.commands.player` in your permissions plugin. Keep individual action nodes such as `mcmmo.commands.party.create` and `mcmmo.commands.ptp.accept` unchanged. The existing `mcmmo.commands.party.all` and `mcmmo.commands.party.*` groups still include the shared permission.

| Command | Aliases | Description |
| --- | --- | --- |
| `/mctop [skill] [page]` | — | Show the overall or skill leaderboard. |
| `/mcrank` | — | Show your position in the rankings. |
| `/inspect <player>` | — | View a nearby player's skill statistics. |
| `/mccooldown` | `/mccooldowns` | Check how long until your abilities are ready. |
| `/mobhealth <hearts\|bar\|disabled>` | `/mcmobhealth` | Choose how mob health appears. |
| `/mcscoreboard` | `/mcsb` | Manage the scoreboard and its display time. |
| `/party` | — | View, create, join or manage a party. Use `/party help` for actions. |
| `/partychat [message]` | `/pc`, `/p` | Toggle party chat or send one message. |
| `/ptp <player>` | — | Request a teleport to a party member. |
| `/mcmmo help` | `/mcmmo ?`, `/mcmmo commands` | Show the command guide. |

Party membership, feature levels, cooldowns and specific action denials still apply. Checking someone else's rank requires `mcmmo.commands.mcrank.others`. Inspecting distant, offline or hidden players requires the matching `mcmmo.commands.inspect` subpermission.

### Party teleports and Factions

The Factions build that provides `tpaccept` also controls who can bring outsiders into their own claims using `/ptp` and `/party teleport`. A receiving member needs the existing `tpaccept` grant from `/f perm` or `/f pperm`. Individual overrides take precedence over rank grants. The host's faction leader and operators are exempt. This restriction does not apply to members of the same faction or to hosts outside their own claims.

mcMMO checks manual and automatic acceptance and rechecks before teleporting. Denied hosts receive the existing Factions message. No extra permission or configuration is required. Servers without this Factions feature keep the normal mcMMO party rules.

Moving more than one block from the starting point cancels a warmup, even if the traveler returns. A death, respawn or world change by either participant cancels a pending warmup. Reconnecting to the same running server preserves the remaining party teleport, Chimaera Wing and recent injury cooldowns. Pending requests and warmups do not resume on reconnect.

### MineageCombat and friendly fire

mcMMO detects MineageCombat automatically. When it is enabled, both party members must be out of combat when a teleport is requested, accepted and completed. This also applies to automatic acceptance and `/party teleport`. A cancelled teleport leaves the cooldown untouched and sends no success message.

Chimaera Wings are disabled by default. If you enable `Items.Chimaera_Wing.Enabled`, mcMMO checks the user's combat tag before the warmup and again before teleporting. A cancelled teleport costs no wings and starts no cooldown. The separate underground misfire penalty still applies when `Prevent_Use_Underground` is enabled.

Without MineageCombat, mcMMO uses its own teleport rules. If MineageCombat is enabled but its API is unavailable, mcMMO temporarily blocks these teleports and logs a warning. Combat denials use the existing `Teleport.Cancelled` message in `lang.yml`.

Fishing rods and harmful splash effects respect mcMMO party and allied-party protection. Both players must have `mcmmo.party.friendlyfire` to allow friendly hits. Beneficial splash effects still apply to protected teammates.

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
| `/mcremove <player>` | `mcmmo.commands.mcremove` | Delete a player's mcMMO record. |
| `/mcpurge` | `mcmmo.commands.mcpurge` | Purge records that meet the configured cleanup criteria. |

For commands with an optional player target, grant the matching `.others` permission when staff need to act on other players. Back up player data before conversion, resets or deletion.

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

Archery, Axes, Swords and Unarmed each use two switches under `Skills.<skill>` in `plugins/mcMMO/config.yml`. **Both switches default to `false` for all four skills.** Existing files keep their values. When upgrading, check each `Enabled_For_PVE` entry because earlier builds set it to `true`. Restart after editing.

| `Enabled_For_PVP` | `Enabled_For_PVE` | Where the skill works |
| --- | --- | --- |
| `false` | `false` | Disabled for everyone, including operators |
| `true` | `false` | Against players and tamed animals |
| `false` | `true` | Against other mobs |
| `true` | `true` | Both types of combat |

The server still applies normal combat rules and global XP settings. Disabled skills retain saved levels and purchases. They earn no XP, contribute no power or rankings, and stay hidden in the matching GuiRedeemMCMMO menu. Enabling either mode makes the skill available again. Each new shop entry defaults to $25,000 in `GuiRedeemMCMMO/skills.yml`. Standard level caps still apply.

## Configuration

The server stores its active files under `plugins/mcMMO/`. Restart after making changes.

| File | What to edit |
| --- | --- |
| [config.yml](src/main/resources/config.yml) | Skill caps, parties, storage, unlocks, sounds and optional head rewards. |
| `lang.yml` | Generated on first start. Edit `mcMMO.NoPermission` for denials and `Commands.Help` for help text. |
| [advanced.yml](src/main/resources/advanced.yml) | Ability mechanics and skill-specific settings. |
| [experience.yml](src/main/resources/experience.yml) | XP values and progression. |
| [potions.yml](src/main/resources/potions.yml) | Alchemy recipes, potion strength and duration. |
| [treasures.yml](src/main/resources/treasures.yml) | Treasure drops and rewards. |

Messages support `&` color codes. Keep numbered values such as `{0}` in translated messages. Head rewards use `%victim%` for the defeated player and `%credits%` for the reward amount. These tokens belong to mcMMO's message templates. Head rewards are off by default and use GuiRedeemMCMMO for credit payouts.

See the [configuration and compatibility guide](BACKPORT.md) for migration details, optional WorldGuard and Factions support, and potion examples.

## Build from source

Use JDK 8 and Maven 3.9.9 in the directory containing [pom.xml](pom.xml).

```sh
mvn clean package
```

Maven runs the tests and builds **`target/mcMMO.jar`**. Install this file. The intermediate `original-` JAR lacks the bundled database libraries.

## Credits and license

This Minecraft 1.8.8 build is maintained by **DebuffPvP** and based on [mcMMO](https://github.com/mcMMO-Dev/mcMMO). The [backport guide](BACKPORT.md) identifies the upstream source revisions.

Original contributors include nossr50, GJ, NuclearW, bm01, Glitchfinder, TfT_02, t00thpick1, Riking, gmcferrin and shatteredbeam. Thanks to EasyMFnE for Alchemy.

[GNU General Public License v3.0](LICENSE)
