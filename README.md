# MCMMO

**1.0.0 · Minecraft 1.8.8 · Java 8**

[Download MCMMO.jar](https://github.com/Spigot-Public/Mcmmo/releases/download/v1.0.0/MCMMO.jar) · [Release notes](https://github.com/Spigot-Public/Mcmmo/releases/tag/v1.0.0)

Train nine skills and compare your progress on the leaderboards. Salvage and Smelting level up through their parent skills. Use `/credits` to check your balance or pay another player. Open `/mcmmo` to unlock skills, redeem credits for levels, and manage ability and notification preferences.

[Installation](#installation) · [Update notes](Changelog.txt) · [Commands](#commands) · [Credits](#credits) · [Skill unlocks](#skill-unlocks) · [Skill data](#skill-data) · [All 386 permissions](docs/permissions.md) · [Configuration](#configuration) · [Build from source](#build-from-source)

## Installation

The plugin name and server folder are `MCMMO`. On the first start the plugin moves an existing mixed-case folder into place, including player records, configuration and backups. Keep only one JAR. If two separate folders contain data, startup stops so you can choose which copy to use. Command names, permissions and the file `mcmmo.users` retain their existing spelling.

When another plugin declares a dependency on this build, use `MCMMO` in its plugin descriptor. A server that matches exact names can reject an older mixed-case dependency. Integrations should use `SkillAPI.getNonChildSkills()` to list trainable skills and `ExperienceAPI.isSkillAvailable(name)` to check a skill before using it.

1. [Download MCMMO.jar](https://github.com/Spigot-Public/Mcmmo/releases/download/v1.0.0/MCMMO.jar) or [build from source](#build-from-source). Stop the server. On an existing installation, back up the MCMMO folder, including `credits.db`, and any external database.
2. Place `MCMMO.jar` in `plugins/`. Keep only one copy of the plugin. Keep the existing `plugins/MCMMO/` folder when upgrading.
3. Start the server to generate the configuration files. Choose how players [unlock skills](#skill-unlocks) before opening the server to players.
4. Restart after editing the files. Test with a non-operator account so the operator defaults do not hide permission issues.

**To open all nine skills**, set `Skill_Unlocks.Enabled` to `false` in `plugins/MCMMO/config.yml` to let players train available skills without an individual unlock. The default is `true`.

## Commands

In usage messages, angle brackets mark arguments. For choices such as `<disabled,hearts,bar>`, enter one option. The skill and page on `/mctop` remain optional. Staff can omit the player to target themselves on commands that support it.

### Public commands

Players can use these commands without a permission grant.

| Command | Alias | Description |
| --- | --- | --- |
| `/mcmmo` | — | Open the skill menu, spend credits and change notification or ability preferences. |
| `/credits` | — | See your balance. |
| `/credits <player>` | — | See another player's balance by exact name. |
| `/credits pay <player> <amount>` | — | Send credits from your own balance. |
| `/mcstats` | `/stats` | Show your skill levels, XP and power level. |

In `/mcmmo`, use **Notifications** to switch ability alerts on or off. Use **Abilities** to choose whether right-clicking prepares a tool ability. Each button updates its own lore silently. MCMMO saves both choices in the player's profile across reconnects, restarts and reloads.

- `Abilities.Notifications` defaults to `true`. It controls ability alerts for players who have never changed the Notifications setting. Changing it preserves each player's explicit choice.
- `Abilities.Messages` controls the separate messages for preparing and lowering tools.
- Ability preparation starts enabled for each player. `Abilities.Enabled` still controls whether the server allows abilities. Skill unlocks and permissions still apply.

### Shared permission

Grant **`mcmmo.commands.player`** to unlock all seven commands below. Operators have it by default.

| Command | Aliases | Description |
| --- | --- | --- |
| `/mctop <skill> <page>` | — | Show the overall or skill leaderboard. |
| `/mcrank` | — | Show your position in the rankings. |
| `/inspect <player>` | — | View a nearby player's skill statistics. |
| `/mccooldown` | `/mccooldowns` | Check how long until your abilities are ready. |
| `/mobhealth <disabled,hearts,bar>` | `/mcmobhealth` | Choose how mob health appears. |
| `/mcscoreboard` | `/mcsb` | Manage the scoreboard and its display time. |
| `/mcmmo help` | `/mcmmo ?`, `/mcmmo commands` | Show the command guide. |

Checking someone else's rank requires `mcmmo.commands.mcrank.others`. Inspecting distant, offline or hidden players requires the matching `mcmmo.commands.inspect` subpermission.

### Chimaera Wings and MineageCombat

Chimaera Wings are disabled by default. To enable them, set `Items.Chimaera_Wing.Enabled` to `true`. If MineageCombat is installed, MCMMO checks the player's combat tag before the warmup and again before teleporting. A cancelled teleport costs no wings and starts no cooldown. The separate underground misfire penalty still applies when `Prevent_Use_Underground` is enabled.

Moving more than one block from the starting point cancels the warmup, even if the player returns. Death, respawn, a world change or disconnect also cancels it. Reconnecting to the same running server preserves the remaining Chimaera Wing and recent injury cooldowns.

Without MineageCombat, MCMMO uses its own teleport rules. If MineageCombat is enabled but its API is unavailable, MCMMO temporarily blocks wing teleports and logs a warning. Combat denials use `Teleport.Cancelled` in `lang.yml`.

### Staff commands

Grant only the actions a staff member needs. Operators receive the standard staff commands by default. The `mcmmo.admin` group covers credit grants and deductions, database conversion and XP rates. See the [permission reference](docs/permissions.md) for individual actions.

| Command | Permission or group | Description |
| --- | --- | --- |
| `/credits give <player> <amount>` | `mcmmo.admin` | Add credits to an existing player account. |
| `/credits take <player> <amount>` | `mcmmo.admin` | Remove the requested amount. If the player has too few credits, the balance stays unchanged and the sender sees `messages.NoMoreCredits`. |
| `/addlevels <player> <skill> <level>` | `mcmmo.commands.addlevels` | Add skill levels. |
| `/addxp <player> <skill> <xp>` | `mcmmo.commands.addxp` | Award skill XP. |
| `/mmoedit <player> <skill> <level>` | `mcmmo.commands.mmoedit` | Set a skill level. |
| `/skillreset <player> <skill>` | `mcmmo.commands.skillreset.all` | Reset one skill or all skills. This group includes other players. |
| `/mcrefresh <player>` | `mcmmo.commands.mcrefresh` | Refresh ability cooldowns. |
| `/mcgod <player>` | `mcmmo.commands.mcgod` | Toggle god mode. |
| `/adminchat <message>` | `mcmmo.chat.adminchat` | Toggle staff chat or send a message with `/ac` or `/a`. |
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

Players can buy a skill once from their personal Vault balance. Redeeming levels uses only MCMMO credits. Purchased skills remain usable if the economy goes offline.

## Credits

Open `/mcmmo` and click an unlocked skill. After the `messages.Redeem` prompt, type a positive whole number in chat. One credit adds one level. For example, typing `7` adds seven levels and deducts seven credits. The reply stays out of public chat. Click the red **[Click to cancel]** label, type `cancel` in chat or wait 60 seconds to exit. Each link cancels only the prompt that sent it. An old link cannot cancel a new prompt or reverse a completed redemption. Invalid text leaves the prompt open. Insufficient credits or a request exceeding a skill or power cap cancels the entire request. Existing XP is preserved.

**Upgrading an existing menu** — MCMMO keeps your `Credits.yml`. To add the clickable link, include the exact label `[Click to cancel]` in `messages.Redeem`. Edit these entries under your existing `messages` section and restart the server.

```yaml
  Redeem: "&aSpecify an amount of credits you want to add &c[Click to cancel]"
  Cancelled: "&cYou have cancelled credit redeeming"
```

The prompt and the cancellation confirmation both use `messages.Prefix` from `Credits.yml`. MCMMO adds one space after the prefix. Cancelling sends the confirmation once. The original link stays in chat history, but clicking it again has no effect. Set `Cancelled` to an empty string to silence the confirmation.

Edit [Credits.yml](src/main/resources/Credits.yml) for the 54-slot layout, item names, glow, lore and credit messages. Slots start at 0. The default lore shows `%credits%` and the current skill level alongside its cap using `%level%/%cap%` (for example, `125/2000`). The separate `/stats` line stays literal. Under `Toggles`, `AbilityNotify` and `AbilityUse` control the two preference buttons. You can move either button by changing its `Slot`. The `%status%` placeholder shows the next action using `messages.Enable` or `messages.Disable`.

Placeholders in `Credits.yml` work in the inventory title, item names, lore, toggle labels, messages and their prefix. The title is set when the inventory opens. These tokens are case insensitive.

| Placeholder | Value |
| --- | --- |
| `%level%`, `%cap%`, `%skill%` | Current level, configured maximum and name of the skill on the button or in the redemption prompt. |
| `%level_mining%`, `%cap_mining%` | Mining level and cap anywhere in the menu or messages. Substitute any of the nine skill names. Use these in a title or button without a selected skill. |
| `%player%` | Viewer in menus, player referenced by the message in chat. |
| `%credits%`, `%amount%` | Available credits in the menu. During redemption, `%credits%` shows the balance and `%amount%` shows the requested amount. Credit command messages retain the original balance or transaction amount. |
| `%price%` | Formatted cost of an available skill purchase. |
| `%status%` | Configured enable or disable action on a toggle button. |

For a title such as `Mining %level_mining%/%cap_mining%`, the level always belongs to the viewer. Without a selected skill, `%cap%` shows the common limit if all nine caps match. It shows a dash if they differ. Use `%level%/%cap%` on a skill. Older files containing `%level%/cap%` also work without being rewritten.

The open menu updates `%credits%` as soon as a credit transaction succeeds. If several transactions finish together, it shows the latest balance. One shared task checks skill access, displayed levels, caps and toggle states every 20 server ticks (about one second at 20 TPS). It rebuilds only changed buttons, skips database reads during the check and stops when the last menu closes. The refresh interval is fixed in the plugin.

If an open skill changes from **Redeem** to **Buy**, the next click only shows the new price. Click again to buy it. Skills already for sale when you open the menu still take one click.

Players start at zero. Operators, console and staff with `mcmmo.admin` can grant and deduct credits. Name-based commands accept exact names with existing MCMMO profiles, including offline players. Transfers and grants require positive whole numbers. Optional PvP head rewards credit the same account once per head.

Use `/credits pay <player> <amount>` to transfer credits. Omitting either argument shows the command usage. With both arguments present, entering your own name triggers `messages.CreditSelf` even if the amount is invalid. Tab completion excludes you from payment recipients. Staff can still use `give` and `take` on their own accounts.

Redemption and `/credits pay`, `give` and `take` use the same amount checks. Text and mixed entries like `12abc` use `messages.MustBeNumber`. Zero, negative numbers, decimals and numbers above the supported range use `messages.NumberInteger`. Both messages come from `Credits.yml` and appear without a prefix. Players can retry an invalid redemption amount in the same chat prompt.

Set `messages.Prefix` in `Credits.yml` for `MaxLevel`, `Redeem`, `Cancelled`, `CreditTaken`, `CreditsTaken`, `CreditsBalance`, `OthersBalance` and `Locked`. MCMMO adds one space after the prefix. Set `Prefix: ""` to disable it. Files without this entry keep their previous formatting. Other credit messages and item lore stay unprefixed. The global prefix in `lang.yml` does not apply to credits.

MCMMO creates `plugins/MCMMO/Credits.yml` once. After editing it, restart the server. Invalid settings leave the file intact and disable credits until corrected. Balances are stored by UUID in `plugins/MCMMO/credits.db` on this server, even when the skill database is remote. Back up the database alongside the skill data while the server is stopped. Previous external credit balances and purchases are not imported. Disable any separate handler for `/credits` before switching.

MCMMO records a reservation before applying levels. If a crash interrupts the profile save, startup logs the UUID, skill, previous level and amount. Check the player's saved profile and backups before adjusting the account. The outstanding reservation blocks additional redemptions for that player until resolved.

## Skill unlocks

With `Skill_Unlocks.Enabled` set to `true` (the default), MCMMO checks previous purchases and `mcmmo.unlock.<skill>`. Operators bypass this check. Set the option to `false` to skip the unlock check for everyone. Standard skill permissions still apply in both cases.

Edit the top-level `Prices` section of [Credits.yml](src/main/resources/Credits.yml) and restart. The nine prices in the bundled file are $25,000 each. Enter a positive whole number of dollars for each skill you want to sell. For example, `Prices.Mining` controls Mining. A missing price or a value of zero keeps that skill off sale. An older file without a `Prices` section keeps all purchases off. Changing or removing a price leaves earlier purchases intact.

All locked skill icons use `LockedSkills.Lore` from `Credits.yml`. Keep `%price%` in the locked lore or skill item name so players can see the price before buying. The shop hides the default buy action for skills that are off sale. Each unlocked icon uses its own `Skills.<skill>.Lore`.

Click **Buy** once to purchase a locked skill at its displayed price. The shop stays open. When Vault confirms the withdrawal and MCMMO saves the purchase, that slot switches to its redemption lore. The next click on it starts the usual chat prompt for assigning credits. If the player has insufficient funds, the skill stays locked and the player receives `messages.InsufficientFunds`. Buying access preserves the player's skill level, XP and credits. Operators and players with an unlock permission skip the charge.

MCMMO stores purchases by UUID and skill in `credits.db`. If a provider reports an uncertain withdrawal, the pending record blocks another charge for that skill. Check the startup warning against the economy records before making adjustments.

For example, `mcmmo.unlock.mining` unlocks Mining, `mcmmo.skills.mining` grants access to the skill and `mcmmo.commands.mining` controls `/mining`. Review `mcmmo.*` grants because some permission plugins expand them to include every unlock.

| Skill command | Unlock permission |
| --- | --- |
| `/acrobatics` | `mcmmo.unlock.acrobatics` |
| `/alchemy` | `mcmmo.unlock.alchemy` |
| `/excavation` | `mcmmo.unlock.excavation` |
| `/fishing` | `mcmmo.unlock.fishing` |
| `/herbalism` | `mcmmo.unlock.herbalism` |
| `/mining` | `mcmmo.unlock.mining` |
| `/repair` | `mcmmo.unlock.repair` |
| `/taming` | `mcmmo.unlock.taming` |
| `/woodcutting` | `mcmmo.unlock.woodcutting` |

By default, **`/salvage`** requires Fishing and Repair, and **`/smelting`** requires Mining and Repair. See [child.yml](src/main/resources/child.yml) for the parent skills.

### Skill data

The nine skills in the table above contribute to power level. Salvage and Smelting derive their levels from their parents. They do not add to power a second time. Taming uses the combat experience settings for wolf attacks.

Upgrades keep your existing player data. Leave the fields in `mcmmo.users` in their original order and keep your existing SQL tables. Older records may contain unused values. New SQL tables store only the current skills and cooldowns.

On startup, MCMMO updates generated settings and language entries. It saves originals in `plugins/MCMMO/recovery/` before removing obsolete entries. With `General.Config_Update_Overwrite` off, review the `.new` files for updates. Keep the first two lines of `lang.yml` intact so the automatic upgrade can identify it. Check any external menus against the nine skill commands above.

## Configuration

The server stores its active files under `plugins/MCMMO/`. Restart after making changes.

| File | What to edit |
| --- | --- |
| [Credits.yml](src/main/resources/Credits.yml) | Unlock prices, redemption menu, skill and toggle icons, lore and credit messages. |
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
| `MCMMO.IncorrectUsage` | Defaults to `&cUSAGE: %usage%`. The placeholder inserts the lowercase command and its arguments. |
| `MCMMO.NoSkillNote` | The note about hidden skills on the stats screen. |

The five replies and labels below `Prefix` keep their own formatting. Version lines, headings, help, skill details, scoreboards, item names and lore also keep their own formatting. Existing text inside these entries, including a literal `[MCMMO]`, stays visible.

Head reward names, lore and messages are under `Head_Rewards`. The admin chat prefix is under `Chat.AdminPrefix`. When creating the language file for the first time, MCMMO imports existing text from older configs. [Language file details](BACKPORT.md#editing-messages) cover upgrades and troubleshooting.

Messages support `&` color codes. Keep numbered values such as `{0}` in translated messages. Head rewards use `%victim%` for the defeated player and `%credits%` for the reward amount. These tokens belong to MCMMO's message templates. Head rewards are off by default and deposit directly into the player's MCMMO credit balance.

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
