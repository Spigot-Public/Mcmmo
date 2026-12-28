# mcMMO 1.0.0 permissions

[Command guide](../README.md#commands) · [Skill unlocks](../README.md#skill-unlocks) · [Permission definitions](../src/main/resources/plugin.yml)

This reference lists all 507 distinct permissions in the plugin descriptor. **Everyone** includes operators. **OP** means operators only. **Off** means no automatic grant. Defaults include inherited permissions. Rank overrides, skill unlocks and party requirements still apply.

Grant **`mcmmo.commands.player`** for the ten [shared commands](../README.md#shared-permission). Legacy command nodes remain listed for compatibility. Individual action nodes can restrict specific subcommands.

[Skill Unlocks](#skill-unlocks) · [Commands](#commands) · [Chat](#chat) · [Skills](#skills) · [Abilities](#abilities) · [Perks](#perks) · [Bypasses](#bypasses) · [Other Permissions](#other-permissions)

## Skill Unlocks

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.unlock.acrobatics` | Off | Bypass the purchase requirement for Acrobatics. |
| `mcmmo.unlock.alchemy` | Off | Bypass the purchase requirement for Alchemy. |
| `mcmmo.unlock.archery` | Off | Bypass the purchase requirement for Archery when enabled. |
| `mcmmo.unlock.axes` | Off | Bypass the purchase requirement for Axes when enabled. |
| `mcmmo.unlock.excavation` | Off | Bypass the purchase requirement for Excavation. |
| `mcmmo.unlock.fishing` | Off | Bypass the purchase requirement for Fishing. |
| `mcmmo.unlock.herbalism` | Off | Bypass the purchase requirement for Herbalism. |
| `mcmmo.unlock.mining` | Off | Bypass the purchase requirement for Mining. |
| `mcmmo.unlock.repair` | Off | Bypass the purchase requirement for Repair. |
| `mcmmo.unlock.swords` | Off | Bypass the purchase requirement for Swords when enabled. |
| `mcmmo.unlock.taming` | Off | Bypass the purchase requirement for Taming. |
| `mcmmo.unlock.unarmed` | Off | Bypass the purchase requirement for Unarmed when enabled. |
| `mcmmo.unlock.woodcutting` | Off | Bypass the purchase requirement for Woodcutting. |

## Commands

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.commands.*` | Off | Implies all `mcmmo.commands` permissions. |
| `mcmmo.commands.acrobatics` | Everyone | Allows access to the acrobatics command. |
| `mcmmo.commands.addlevels` | OP | Allows access to the addlevels command. |
| `mcmmo.commands.addlevels.others` | OP | Allows access to the addlevels command for other players. |
| `mcmmo.commands.addxp` | OP | Allows access to the addxp command. |
| `mcmmo.commands.addxp.others` | OP | Allows access to the addxp command for other players. |
| `mcmmo.commands.alchemy` | Everyone | Allows access to the alchemy command. |
| `mcmmo.commands.all` | Off | Includes player and operator command groups. |
| `mcmmo.commands.archery` | Everyone | Allows access to the archery command. |
| `mcmmo.commands.axes` | Everyone | Allows access to the axes command. |
| `mcmmo.commands.defaults` | Everyone | Default command group for players. |
| `mcmmo.commands.defaultsop` | OP | Command group for operators. Includes the default player commands. |
| `mcmmo.commands.excavation` | Everyone | Allows access to the excavation command. |
| `mcmmo.commands.fishing` | Everyone | Allows access to the fishing command. |
| `mcmmo.commands.hardcore` | OP | Allows access to the hardcore command. |
| `mcmmo.commands.hardcore.*` | Off | Implies access to all `mcmmo.commands.hardcore` permissions. |
| `mcmmo.commands.hardcore.all` | OP | Implies access to all `mcmmo.commands.hardcore` permissions. |
| `mcmmo.commands.hardcore.modify` | OP | Allows access to the hardcore command to modify the hardcore rate. |
| `mcmmo.commands.hardcore.toggle` | OP | Allows access to the hardcore command to toggle hardcore on/off. |
| `mcmmo.commands.herbalism` | Everyone | Allows access to the herbalism command. |
| `mcmmo.commands.inspect` | OP | Legacy node. Use `mcmmo.commands.player` for /inspect. |
| `mcmmo.commands.inspect.*` | Off | Implies access to all `mcmmo.commands.inspect` permissions. |
| `mcmmo.commands.inspect.all` | Off | Implies access to all `mcmmo.commands.inspect` permissions. |
| `mcmmo.commands.inspect.far` | OP | Allows access to the inspect command for far players. |
| `mcmmo.commands.inspect.hidden` | OP | Allows access to the inspect command for hidden players. |
| `mcmmo.commands.inspect.offline` | OP | Allows access to the inspect command for offline players. |
| `mcmmo.commands.mcability` | Everyone | Public /mcability self toggle. Retained for compatibility, no grant required. |
| `mcmmo.commands.mcability.others` | OP | Allows access to the mcability command for other players. |
| `mcmmo.commands.mcconvert.*` | Off | Allows access to the mcconvert commands. |
| `mcmmo.commands.mcconvert.all` | OP | Allows both database and experience conversion. |
| `mcmmo.commands.mcconvert.database` | OP | Allows access to the mcconvert command for databases. |
| `mcmmo.commands.mcconvert.experience` | OP | Allows access to the mcconvert command for experience. |
| `mcmmo.commands.mccooldown` | OP | Legacy node. Use `mcmmo.commands.player` for /mccooldown. |
| `mcmmo.commands.mcgod` | OP | Allows access to the mcgod command. |
| `mcmmo.commands.mcgod.others` | OP | Allows access to the mcgod command for other players. |
| `mcmmo.commands.mcimport` | OP | Allows access to the mcimport command. |
| `mcmmo.commands.mcmmo.*` | Off | Implies access to all `mcmmo.commands.mcmmo` permissions. |
| `mcmmo.commands.mcmmo.all` | OP | Includes the legacy description and help nodes. Help requires `mcmmo.commands.player`. |
| `mcmmo.commands.mcmmo.description` | Everyone | Legacy permission. The silent /mcmmo command requires no grant. |
| `mcmmo.commands.mcmmo.help` | OP | Legacy help node. Access to /mcmmo help, /mcmmo ? and /mcmmo commands requires `mcmmo.commands.player`. |
| `mcmmo.commands.mcnotify` | Everyone | Public /mcnotify command. Retained for compatibility, no grant required. |
| `mcmmo.commands.mcpurge` | OP | Allows access to the mcpurge command. |
| `mcmmo.commands.mcrank` | OP | Legacy node. Use `mcmmo.commands.player` for /mcrank. |
| `mcmmo.commands.mcrank.others` | OP | Allows access to the mcrank command for other players. |
| `mcmmo.commands.mcrank.others.*` | Off | Implies access to all `mcmmo.commands.mcrank.others` permissions. |
| `mcmmo.commands.mcrank.others.all` | OP | Implies access to all `mcmmo.commands.mcrank.others` permissions. |
| `mcmmo.commands.mcrank.others.far` | OP | Allows access to the mcrank command for far players. |
| `mcmmo.commands.mcrank.others.offline` | OP | Allows access to the mcrank command for offline players. |
| `mcmmo.commands.mcrefresh` | OP | Allows access to the mcrefresh command. |
| `mcmmo.commands.mcrefresh.others` | OP | Allows access to the mcrefresh command for other players. |
| `mcmmo.commands.mcremove` | OP | Allows access to the mcremove command. |
| `mcmmo.commands.mcscoreboard` | OP | Legacy node. Use `mcmmo.commands.player` for /mcscoreboard. |
| `mcmmo.commands.mcstats` | Everyone | View your own skills and XP with /mcstats or /stats. |
| `mcmmo.commands.mctop` | OP | Legacy node. Use `mcmmo.commands.player` for /mctop. |
| `mcmmo.commands.mctop.*` | Off | Implies access to all `mcmmo.commands.mctop` permissions. |
| `mcmmo.commands.mctop.acrobatics` | OP | Allows access to the mctop command for acrobatics. |
| `mcmmo.commands.mctop.alchemy` | OP | Allows access to the mctop command for alchemy. |
| `mcmmo.commands.mctop.all` | OP | Implies access to all `mcmmo.commands.mctop` permissions. |
| `mcmmo.commands.mctop.archery` | OP | Allows access to the mctop command for archery. |
| `mcmmo.commands.mctop.axes` | OP | Allows access to the mctop command for axes. |
| `mcmmo.commands.mctop.excavation` | OP | Allows access to the mctop command for excavation. |
| `mcmmo.commands.mctop.fishing` | OP | Allows access to the mctop command for fishing. |
| `mcmmo.commands.mctop.herbalism` | OP | Allows access to the mctop command for herbalism. |
| `mcmmo.commands.mctop.mining` | OP | Allows access to the mctop command for mining. |
| `mcmmo.commands.mctop.repair` | OP | Allows access to the mctop command for repair. |
| `mcmmo.commands.mctop.salvage` | OP | Allows access to the mctop command for salvage. |
| `mcmmo.commands.mctop.smelting` | OP | Allows access to the mctop command for smelting. |
| `mcmmo.commands.mctop.swords` | OP | Allows access to the mctop command for swords. |
| `mcmmo.commands.mctop.taming` | OP | Allows access to the mctop command for taming. |
| `mcmmo.commands.mctop.unarmed` | OP | Allows access to the mctop command for unarmed. |
| `mcmmo.commands.mctop.woodcutting` | OP | Allows access to the mctop command for woodcutting. |
| `mcmmo.commands.mining` | Everyone | Allows access to the mining command. |
| `mcmmo.commands.mmoedit` | OP | Allows access to the mmoedit command. |
| `mcmmo.commands.mmoedit.others` | OP | Allows access to the mmoedit command for other players. |
| `mcmmo.commands.mmoshowdb` | OP | Allows access to the mmoshowdb command. |
| `mcmmo.commands.mobhealth` | OP | Legacy node. Use `mcmmo.commands.player` for /mobhealth. |
| `mcmmo.commands.party.*` | Off | Includes `mcmmo.commands.party.all` and all ten commands it controls. |
| `mcmmo.commands.party.accept` | OP | Allows access to the party accept command. |
| `mcmmo.commands.party.all` | OP | Includes `mcmmo.commands.player` and the party action permissions. |
| `mcmmo.commands.party.alliance` | OP | Allows access to the party alliance command. |
| `mcmmo.commands.party.chat` | OP | Controls the /party chat subcommand. |
| `mcmmo.commands.party.create` | OP | Allows access to the party create command. |
| `mcmmo.commands.party.disband` | OP | Allows access to the party disband command. |
| `mcmmo.commands.party.help` | OP | Allows access to the party help command. |
| `mcmmo.commands.party.info` | OP | Allows access to the party info command. |
| `mcmmo.commands.party.invite` | OP | Allows access to the party invite command. |
| `mcmmo.commands.party.itemshare` | OP | Allows access to the party itemshare command. |
| `mcmmo.commands.party.join` | OP | Allows access to the party join command. |
| `mcmmo.commands.party.kick` | OP | Allows access to the party kick command. |
| `mcmmo.commands.party.lock` | OP | Allows access to the party lock command. |
| `mcmmo.commands.party.owner` | OP | Allows access to the party owner command. |
| `mcmmo.commands.party.password` | OP | Allows access to the party password command. |
| `mcmmo.commands.party.quit` | OP | Allows access to the party quit command. |
| `mcmmo.commands.party.rename` | OP | Allows access to the party rename command. |
| `mcmmo.commands.party.teleport` | OP | Controls the /party teleport subcommand. |
| `mcmmo.commands.party.unlock` | OP | Allows access to the party unlock command. |
| `mcmmo.commands.party.xpshare` | OP | Allows access to the party xpshare command. |
| `mcmmo.commands.player` | OP | Grants /mctop, /mcrank, /inspect, /mccooldown, /mobhealth, /mcscoreboard, /party, /partychat, /ptp and /mcmmo help. |
| `mcmmo.commands.ptp` | OP | Legacy node. Use `mcmmo.commands.player` for /ptp. |
| `mcmmo.commands.ptp.*` | Off | Implies access to all `mcmmo.commands.ptp` permissions. |
| `mcmmo.commands.ptp.accept` | OP | Allows access to the ptp accept command. |
| `mcmmo.commands.ptp.acceptall` | OP | Allows access to the ptp acceptall command. |
| `mcmmo.commands.ptp.all` | Off | Grants party teleport actions in all worlds. The shared command permission is still required. |
| `mcmmo.commands.ptp.send` | OP | Allows access to the ptp &lt;player&gt; command. |
| `mcmmo.commands.ptp.toggle` | OP | Allows access to the ptp toggle command. |
| `mcmmo.commands.ptp.world.*` | Off | Implies access to all `mcmmo.commands.ptp.world` permissions. |
| `mcmmo.commands.ptp.world.all` | OP | Permit party teleportation in every world when per-world checks are enabled. |
| `mcmmo.commands.repair` | Everyone | Allows access to the repair command. |
| `mcmmo.commands.salvage` | Everyone | Allows access to the salvage command. |
| `mcmmo.commands.skillreset` | OP | Allows access to the skillreset command. |
| `mcmmo.commands.skillreset.*` | Off | Implies access to all `mcmmo.commands.skillreset` permissions. |
| `mcmmo.commands.skillreset.acrobatics` | OP | Allows access to the skillreset command for acrobatics. |
| `mcmmo.commands.skillreset.alchemy` | OP | Allows access to the skillreset command for alchemy. |
| `mcmmo.commands.skillreset.all` | OP | Implies access to all `mcmmo.commands.skillreset` permissions. |
| `mcmmo.commands.skillreset.archery` | OP | Allows access to the skillreset command for archery. |
| `mcmmo.commands.skillreset.axes` | OP | Allows access to the skillreset command for axes. |
| `mcmmo.commands.skillreset.excavation` | OP | Allows access to the skillreset command for excavation. |
| `mcmmo.commands.skillreset.fishing` | OP | Allows access to the skillreset command for fishing. |
| `mcmmo.commands.skillreset.herbalism` | OP | Allows access to the skillreset command for herbalism. |
| `mcmmo.commands.skillreset.mining` | OP | Allows access to the skillreset command for mining. |
| `mcmmo.commands.skillreset.others` | OP | Allows access to the skillreset command for other players. |
| `mcmmo.commands.skillreset.others.*` | Off | Implies access to all `mcmmo.commands.skillreset.others` permissions. |
| `mcmmo.commands.skillreset.others.acrobatics` | OP | Allows access to the skillreset command for acrobatics for other players. |
| `mcmmo.commands.skillreset.others.alchemy` | OP | Allows access to the skillreset command for alchemy for other players. |
| `mcmmo.commands.skillreset.others.all` | OP | Implies access to all `mcmmo.commands.skillreset.others` permissions. |
| `mcmmo.commands.skillreset.others.archery` | OP | Allows access to the skillreset command for archery for other players. |
| `mcmmo.commands.skillreset.others.axes` | OP | Allows access to the skillreset command for axes for other players. |
| `mcmmo.commands.skillreset.others.excavation` | OP | Allows access to the skillreset command for excavation for other players. |
| `mcmmo.commands.skillreset.others.fishing` | OP | Allows access to the skillreset command for fishing for other players. |
| `mcmmo.commands.skillreset.others.herbalism` | OP | Allows access to the skillreset command for herbalism for other players. |
| `mcmmo.commands.skillreset.others.mining` | OP | Allows access to the skillreset command for mining for other players. |
| `mcmmo.commands.skillreset.others.repair` | OP | Allows access to the skillreset command for repair for other players. |
| `mcmmo.commands.skillreset.others.salvage` | OP | Allows access to the skillreset command for salvage for other players. |
| `mcmmo.commands.skillreset.others.smelting` | OP | Allows access to the skillreset command for smelting for other players. |
| `mcmmo.commands.skillreset.others.swords` | OP | Allows access to the skillreset command for swords for other players. |
| `mcmmo.commands.skillreset.others.taming` | OP | Allows access to the skillreset command for taming for other players. |
| `mcmmo.commands.skillreset.others.unarmed` | OP | Allows access to the skillreset command for unarmed for other players. |
| `mcmmo.commands.skillreset.others.woodcutting` | OP | Allows access to the skillreset command for woodcutting for other players. |
| `mcmmo.commands.skillreset.repair` | OP | Allows access to the skillreset command for repair. |
| `mcmmo.commands.skillreset.salvage` | OP | Allows access to the skillreset command for smelting. |
| `mcmmo.commands.skillreset.smelting` | OP | Allows access to the skillreset command for smelting. |
| `mcmmo.commands.skillreset.swords` | OP | Allows access to the skillreset command for swords. |
| `mcmmo.commands.skillreset.taming` | OP | Allows access to the skillreset command for taming. |
| `mcmmo.commands.skillreset.unarmed` | OP | Allows access to the skillreset command for unarmed. |
| `mcmmo.commands.skillreset.woodcutting` | OP | Allows access to the skillreset command for woodcutting. |
| `mcmmo.commands.smelting` | Everyone | Allows access to the smelting command. |
| `mcmmo.commands.swords` | Everyone | Allows access to the swords command. |
| `mcmmo.commands.taming` | Everyone | Allows access to the taming command. |
| `mcmmo.commands.unarmed` | Everyone | Allows access to the unarmed command. |
| `mcmmo.commands.vampirism` | OP | Allows access to the vampirism command. |
| `mcmmo.commands.vampirism.*` | Off | Implies access to all `mcmmo.commands.vampirism` permissions. |
| `mcmmo.commands.vampirism.all` | OP | Implies access to all `mcmmo.commands.vampirism` permissions. |
| `mcmmo.commands.vampirism.modify` | OP | Allows access to the vampirism command to modify the vampirism rate. |
| `mcmmo.commands.vampirism.toggle` | OP | Allows access to the vampirism command to toggle vampirism on/off. |
| `mcmmo.commands.woodcutting` | Everyone | Allows access to the woodcutting command. |
| `mcmmo.commands.xprate` | OP | Allows access to the xprate command. |
| `mcmmo.commands.xprate.*` | Off | Implies access to all `mcmmo.commands.xprate` permissions. |
| `mcmmo.commands.xprate.all` | OP | Implies access to all `mcmmo.commands.xprate` permissions. |
| `mcmmo.commands.xprate.reset` | OP | Allows access to the xprate reset command. |
| `mcmmo.commands.xprate.set` | OP | Allows access to the xprate command to control xp events. |

## Chat

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.chat.*` | Off | Implies all `mcmmo.chat` permissions. (Warning, contains adminchat) |
| `mcmmo.chat.adminchat` | OP | Allows participation in admin chat. |
| `mcmmo.chat.all` | OP | Grants admin chat and the legacy party chat node. Party chat requires `mcmmo.commands.player`. |
| `mcmmo.chat.partychat` | OP | Legacy node. Use `mcmmo.commands.player` for /partychat. |

## Skills

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.skills.*` | Off | Implies all `mcmmo.skills` permissions. |
| `mcmmo.skills.acrobatics` | Everyone | Allows access to the Acrobatics skill. |
| `mcmmo.skills.alchemy` | Everyone | Allows access to the Alchemy skill. |
| `mcmmo.skills.all` | Everyone | Grants the standard skill permissions. Paid skill checks still apply. |
| `mcmmo.skills.archery` | Everyone | Allows access to the Archery skill. |
| `mcmmo.skills.axes` | Everyone | Allows access to the Axes skill. |
| `mcmmo.skills.excavation` | Everyone | Allows access to the Excavation skill. |
| `mcmmo.skills.fishing` | Everyone | Allows access to the Fishing skill. |
| `mcmmo.skills.herbalism` | Everyone | Allows access to the Herbalism skill. |
| `mcmmo.skills.mining` | Everyone | Allows access to the Mining skill. |
| `mcmmo.skills.repair` | Everyone | Allows access to the Repair skill. |
| `mcmmo.skills.salvage` | Everyone | Allows access to the Salvage skill. |
| `mcmmo.skills.smelting` | Everyone | Allows access to the Smelting skill. |
| `mcmmo.skills.swords` | Everyone | Allows access to the Swords skill. |
| `mcmmo.skills.taming` | Everyone | Allows access to the Taming skill. |
| `mcmmo.skills.unarmed` | Everyone | Allows access to the Unarmed skill. |
| `mcmmo.skills.woodcutting` | Everyone | Allows access to the Woodcutting skill. |

## Abilities

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.ability.*` | Off | Implies all `mcmmo.ability` permissions. |
| `mcmmo.ability.acrobatics.*` | Off | Allows access to all Acrobatics abilities. |
| `mcmmo.ability.acrobatics.all` | Everyone | Allows access to all Acrobatics abilities. |
| `mcmmo.ability.acrobatics.dodge` | Everyone | Allows access to the Dodge ability. |
| `mcmmo.ability.acrobatics.gracefulroll` | Everyone | Allows access to the Graceful Roll ability. |
| `mcmmo.ability.acrobatics.roll` | Everyone | Allows access to the Roll ability. |
| `mcmmo.ability.alchemy.*` | Off | Allows access to all Alchemy abilities. |
| `mcmmo.ability.alchemy.all` | Everyone | Allows access to all Alchemy abilities. |
| `mcmmo.ability.alchemy.catalysis` | Everyone | Allows access to the Catalysis ability. |
| `mcmmo.ability.alchemy.concoctions` | Everyone | Allows access to the Concoctions ability. |
| `mcmmo.ability.all` | Off | Grants the ability groups. Individual skill unlocks still apply. |
| `mcmmo.ability.archery.*` | Off | Allows access to all Archery abilities. |
| `mcmmo.ability.archery.all` | Everyone | Allows access to all Archery abilities. |
| `mcmmo.ability.archery.daze` | Everyone | Allows access to the Daze ability. |
| `mcmmo.ability.archery.retrieve` | Everyone | Allows tracking &amp; retrieval of arrows. |
| `mcmmo.ability.archery.skillshot` | Everyone | Allows bonus damage from the Archery SkillShot ability. |
| `mcmmo.ability.axes.*` | Off | Allows access to all Axes abilities. |
| `mcmmo.ability.axes.all` | Everyone | Allows access to all Axes abilities. |
| `mcmmo.ability.axes.armorimpact` | Everyone | Allows access to the Impact ability. |
| `mcmmo.ability.axes.axemastery` | Everyone | Allows bonus damage from Axes. |
| `mcmmo.ability.axes.criticalhit` | Everyone | Allows access to the Critical Hit ability. |
| `mcmmo.ability.axes.greaterimpact` | Everyone | Allows access to the Greater Impact ability. |
| `mcmmo.ability.axes.skullsplitter` | Everyone | Allows access to the Skull Splitter ability. |
| `mcmmo.ability.excavation.*` | Off | Allows access to all Excavation abilities. |
| `mcmmo.ability.excavation.all` | Everyone | Allows access to all Excavation abilities. |
| `mcmmo.ability.excavation.gigadrillbreaker` | Everyone | Allows access to the Giga Drill Breaker ability. |
| `mcmmo.ability.excavation.treasurehunter` | Everyone | Allows treasure drops from Excavation. |
| `mcmmo.ability.fishing.*` | Off | Allows access to all Fishing abilities. |
| `mcmmo.ability.fishing.all` | Everyone | Allows access to all Fishing abilities. |
| `mcmmo.ability.fishing.fishermansdiet` | Everyone | Allows access to the Fishermans's Diet ability. |
| `mcmmo.ability.fishing.icefishing` | Everyone | Allows access to the Ice Fishing ability. |
| `mcmmo.ability.fishing.magichunter` | Everyone | Allows enchanted drops from Fishing. |
| `mcmmo.ability.fishing.masterangler` | Everyone | Allows access to the Master Angler ability. |
| `mcmmo.ability.fishing.shake` | Everyone | Allows access to the Shake Mob ability. |
| `mcmmo.ability.fishing.treasurehunter` | Everyone | Allows treasure drops from Fishing. |
| `mcmmo.ability.fishing.vanillaxpboost` | Everyone | Allows vanilla XP boost from Fishing. |
| `mcmmo.ability.herbalism.*` | Off | Allows access to all Herbalism abilities. |
| `mcmmo.ability.herbalism.all` | Everyone | Allows access to all Herbalism abilities. |
| `mcmmo.ability.herbalism.doubledrops` | Everyone | Allows double drop chance from Herbalism. |
| `mcmmo.ability.herbalism.farmersdiet` | Everyone | Allows access to the Farmer's Diet ability. |
| `mcmmo.ability.herbalism.greenterra` | Everyone | Allows access to the Green Terra ability. |
| `mcmmo.ability.herbalism.greenthumb.*` | Off | Allows access to all Green Thumb abilities. |
| `mcmmo.ability.herbalism.greenthumb.all` | Everyone | Allows access to all Green Thumb abilities for blocks. |
| `mcmmo.ability.herbalism.greenthumb.blocks.*` | Off | Allows access to all Green Thumb abilities for blocks. |
| `mcmmo.ability.herbalism.greenthumb.blocks.all` | Everyone | Allows access to all Green Thumb abilities for blocks. |
| `mcmmo.ability.herbalism.greenthumb.blocks.cobblestone` | Everyone | Allows access to the Green Thumb ability for cobblestone. |
| `mcmmo.ability.herbalism.greenthumb.blocks.cobblewall` | Everyone | Allows access to the Green Thumb ability for cobblestone walls. |
| `mcmmo.ability.herbalism.greenthumb.blocks.dirt` | Everyone | Allows access to the Green Thumb ability for dirt. |
| `mcmmo.ability.herbalism.greenthumb.blocks.smoothbrick` | Everyone | Allows access to the Green Thumb ability for smooth brick. |
| `mcmmo.ability.herbalism.greenthumb.plants.*` | Off | Allows access to all Green Thumb abilities for plants. |
| `mcmmo.ability.herbalism.greenthumb.plants.all` | Everyone | Allows access to all Green Thumb abilities for plants. |
| `mcmmo.ability.herbalism.greenthumb.plants.carrot` | Everyone | Allows access to the Green Thumb ability for carrots. |
| `mcmmo.ability.herbalism.greenthumb.plants.cocoa` | Everyone | Allows access to the Green Thumb ability for cocoa. |
| `mcmmo.ability.herbalism.greenthumb.plants.crops` | Everyone | Allows access to the Green Thumb ability for wheat. |
| `mcmmo.ability.herbalism.greenthumb.plants.netherwarts` | Everyone | Allows access to the Green Thumb ability for netherwart. |
| `mcmmo.ability.herbalism.greenthumb.plants.potato` | Everyone | Allows access to the Green Thumb ability for potatoes. |
| `mcmmo.ability.herbalism.hylianluck` | Everyone | Allows access to the Hylian Luck ability. |
| `mcmmo.ability.herbalism.shroomthumb` | Everyone | Allows access to the Shroom Thumb ability. |
| `mcmmo.ability.mining.*` | Off | Allows access to all Mining abilities. |
| `mcmmo.ability.mining.all` | Everyone | Allows access to all Mining abilities. |
| `mcmmo.ability.mining.blastmining.*` | Off | Allows access to all Blast Mining abilities. |
| `mcmmo.ability.mining.blastmining.all` | Everyone | Allows access to all Blast Mining abilities. |
| `mcmmo.ability.mining.blastmining.biggerbombs` | Everyone | Allows access to the Bigger Bombs ability. |
| `mcmmo.ability.mining.blastmining.demolitionsexpertise` | Everyone | Allows access to the Demolitions Expertise ability. |
| `mcmmo.ability.mining.blastmining.detonate` | Everyone | Allows for remote TNT detonation. |
| `mcmmo.ability.mining.doubledrops` | Everyone | Allows double drop chance when mining. |
| `mcmmo.ability.mining.superbreaker` | Everyone | Allows access to the Super Breaker ability. |
| `mcmmo.ability.repair.*` | Off | Allows access to all Repair abilities. |
| `mcmmo.ability.repair.all` | Everyone | Allows access to all Repair abilities. |
| `mcmmo.ability.repair.arcaneforging` | Everyone | Allows access to the Arcane Forging ability. |
| `mcmmo.ability.repair.armorrepair` | Everyone | Allows ability to repair armor. |
| `mcmmo.ability.repair.diamondrepair` | Everyone | Allows ability to repair Diamond tools &amp; armor. |
| `mcmmo.ability.repair.goldrepair` | Everyone | Allows ability to repair Gold tools &amp; armor. |
| `mcmmo.ability.repair.ironrepair` | Everyone | Allows ability to repair Iron tools &amp; armor. |
| `mcmmo.ability.repair.leatherrepair` | Everyone | Allows ability to repair Leather armor. |
| `mcmmo.ability.repair.othermaterialrepair` | Everyone | Allows ability to repair items of material type OTHER. |
| `mcmmo.ability.repair.otherrepair` | Everyone | Allows ability to repair items of type OTHER. |
| `mcmmo.ability.repair.repairmastery` | Everyone | Allows access to Repair Mastery. |
| `mcmmo.ability.repair.stonerepair` | Everyone | Allows ability to repair Stone tools. |
| `mcmmo.ability.repair.stringrepair` | Everyone | Allows ability to repair Bow and Fishing rod. |
| `mcmmo.ability.repair.superrepair` | OP | Allows access to Super Repair bonus. |
| `mcmmo.ability.repair.toolrepair` | Everyone | Allows ability to repair tools. |
| `mcmmo.ability.repair.woodrepair` | Everyone | Allows ability to repair Wood tools. |
| `mcmmo.ability.salvage.*` | Off | Allows access to all Salvage abilities. |
| `mcmmo.ability.salvage.advancedsalvage` | Everyone | Allows access to the Advanced Salvage ability. |
| `mcmmo.ability.salvage.all` | Everyone | Allows access to all Smelting abilities. |
| `mcmmo.ability.salvage.arcanesalvage` | Everyone | Allows access to the Arcane Salvage ability. |
| `mcmmo.ability.salvage.armorsalvage` | Everyone | Allows ability to salvage armor. |
| `mcmmo.ability.salvage.diamondsalvage` | Everyone | Allows ability to salvage Diamond tools &amp; armor. |
| `mcmmo.ability.salvage.goldsalvage` | Everyone | Allows ability to salvage Gold tools &amp; armor. |
| `mcmmo.ability.salvage.ironsalvage` | Everyone | Allows ability to salvage Iron tools &amp; armor. |
| `mcmmo.ability.salvage.leathersalvage` | Everyone | Allows ability to salvage Leather armor. |
| `mcmmo.ability.salvage.othermaterialsalvage` | Everyone | Allows ability to salvage items of material type OTHER. |
| `mcmmo.ability.salvage.othersalvage` | Everyone | Allows ability to salvage items of type OTHER. |
| `mcmmo.ability.salvage.stonesalvage` | Everyone | Allows ability to salvage Stone tools. |
| `mcmmo.ability.salvage.stringsalvage` | Everyone | Allows ability to salvage Bow and Fishing rod. |
| `mcmmo.ability.salvage.toolsalvage` | Everyone | Allows ability to salvage tools. |
| `mcmmo.ability.salvage.woodsalvage` | Everyone | Allows ability to salvage Wood tools. |
| `mcmmo.ability.smelting.*` | Off | Allows access to all Smelting abilities. |
| `mcmmo.ability.smelting.all` | Everyone | Allows access to all Smelting abilities. |
| `mcmmo.ability.smelting.fluxmining` | Everyone | Allows access to the Flux Mining ability. |
| `mcmmo.ability.smelting.fuelefficiency` | Everyone | Allows access to the Fuel Efficiency ability. |
| `mcmmo.ability.smelting.secondsmelt` | Everyone | Allows access to the Second Smelt ability. |
| `mcmmo.ability.smelting.vanillaxpboost` | Everyone | Allows vanilla XP boost from Smelting. |
| `mcmmo.ability.swords.*` | Off | Allows access to all Swords abilities. |
| `mcmmo.ability.swords.all` | Everyone | Allows access to all Swords abilities. |
| `mcmmo.ability.swords.bleed` | Everyone | Allows access to the Bleed ability. |
| `mcmmo.ability.swords.counter` | Everyone | Allows access to the Counter Attack ability. |
| `mcmmo.ability.swords.serratedstrikes` | Everyone | Allows access to the Serrated Strikes ability. |
| `mcmmo.ability.taming.*` | Off | Allows access to all Taming abilities. |
| `mcmmo.ability.taming.all` | Everyone | Allows access to all Taming abilities. |
| `mcmmo.ability.taming.beastlore` | Everyone | Allows access to the Beast Lore ability. |
| `mcmmo.ability.taming.callofthewild` | Off | Allows access to the Call of the Wild ability. |
| `mcmmo.ability.taming.callofthewild.*` | Off | Allows access to the Call of the Wild ability. |
| `mcmmo.ability.taming.callofthewild.all` | Everyone | Allows access to the Call of the Wild abilities. |
| `mcmmo.ability.taming.callofthewild.horse` | Everyone | Allows players to summon Horses with Call of the Wild. |
| `mcmmo.ability.taming.callofthewild.ocelot` | Everyone | Allows players to summon Ocelots with Call of the Wild. |
| `mcmmo.ability.taming.callofthewild.renamepets` | Everyone | Allows players to rename pets with Call of the Wild. |
| `mcmmo.ability.taming.callofthewild.wolf` | Everyone | Allows players to summon Wolves with Call of the Wild. |
| `mcmmo.ability.taming.environmentallyaware` | Everyone | Allows access to the Environmentally Aware ability. |
| `mcmmo.ability.taming.fastfood` | Everyone | Allows access to the Fast Food Service ability. |
| `mcmmo.ability.taming.gore` | Everyone | Allows access to the Gore ability. |
| `mcmmo.ability.taming.holyhound` | Everyone | Allows access to the Holy Hound ability. |
| `mcmmo.ability.taming.pummel` | Everyone | Allows access to the Pummel ability. |
| `mcmmo.ability.taming.sharpenedclaws` | Everyone | Allows access to the Sharpened Claws ability. |
| `mcmmo.ability.taming.shockproof` | Everyone | Allows access to the Shock Proof ability. |
| `mcmmo.ability.taming.thickfur` | Everyone | Allows access to the Thick Fur ability. |
| `mcmmo.ability.unarmed.*` | Off | Allows access to all Unarmed abilities. |
| `mcmmo.ability.unarmed.all` | Everyone | Allows access to all Unarmed abilities. |
| `mcmmo.ability.unarmed.berserk` | Everyone | Allows access to the Berserker ability. |
| `mcmmo.ability.unarmed.blockcracker` | Everyone | Allows access to the Block Cracker ability. |
| `mcmmo.ability.unarmed.deflect` | Everyone | Allows access to the Deflect ability. |
| `mcmmo.ability.unarmed.disarm` | Everyone | Allows access to the Disarm ability. |
| `mcmmo.ability.unarmed.ironarm` | Everyone | Allows bonus damage from the Iron Arm ability. |
| `mcmmo.ability.unarmed.irongrip` | Everyone | Allows access to the Iron Grip ability. |
| `mcmmo.ability.woodcutting.*` | Off | Allows access to all Woodcutting abilities. |
| `mcmmo.ability.woodcutting.all` | Everyone | Allows access to all Woodcutting abilities. |
| `mcmmo.ability.woodcutting.doubledrops` | Everyone | Allows double drop chance when woodcutting. |
| `mcmmo.ability.woodcutting.leafblower` | Everyone | Allows access to Leaf Blower ability. |
| `mcmmo.ability.woodcutting.treefeller` | Everyone | Allows access to Tree Feller ability. |

## Perks

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.perks.*` | Off | Implies access to all mcmmo perks. |
| `mcmmo.perks.activationtime.*` | Off | Increased activation time perks typically given to donors or VIPs. |
| `mcmmo.perks.activationtime.all` | Off | Increased activation time perks typically given to donors or VIPs. |
| `mcmmo.perks.activationtime.eightseconds` | Off | Increases activation time by 8 seconds. |
| `mcmmo.perks.activationtime.fourseconds` | Off | Increases activation time by 4 seconds. |
| `mcmmo.perks.activationtime.twelveseconds` | Off | Increases activation time by 12 seconds. |
| `mcmmo.perks.all` | Off | Implies access to all mcmmo perks. |
| `mcmmo.perks.cooldowns.*` | Off | Reduced cooldown perks typically given to donors or VIPs. |
| `mcmmo.perks.cooldowns.all` | Off | Reduced cooldown perks typically given to donors or VIPs. |
| `mcmmo.perks.cooldowns.halved` | Off | Cuts cooldowns down by 1/2. |
| `mcmmo.perks.cooldowns.quartered` | Off | Cuts cooldowns down by 1/4. |
| `mcmmo.perks.cooldowns.thirded` | Off | Cuts cooldowns down by 1/3. |
| `mcmmo.perks.lucky.*` | Off | Gives all abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.acrobatics` | Off | Gives Acrobatics abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.alchemy` | Off | Gives Alchemy abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.all` | Off | Gives all abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.archery` | Off | Gives Archery abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.axes` | Off | Gives Axes abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.excavation` | Off | Gives Excavation abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.fishing` | Off | Gives Fishing abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.herbalism` | Off | Gives Herbalism abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.mining` | Off | Gives Mining abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.repair` | Off | Gives Repair abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.salvage` | Off | Gives Salvage abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.smelting` | Off | Gives Smelting abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.swords` | Off | Gives Swords abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.taming` | Off | Gives Taming abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.unarmed` | Off | Gives Unarmed abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.lucky.woodcutting` | Off | Gives Woodcutting abilities &amp; skills a 33.3% better chance to activate. |
| `mcmmo.perks.xp.*` | Off | XP Perks typically given to donors or VIPs. |
| `mcmmo.perks.xp.10percentboost` | Off | Multiplies incoming XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.*` | Off | Multiplies incoming XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.acrobatics` | Off | Multiplies incoming Acrobatics XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.alchemy` | Off | Multiplies incoming Acrobatics XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.all` | Off | Multiplies incoming XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.archery` | Off | Multiplies incoming Archery XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.axes` | Off | Multiplies incoming Axes XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.excavation` | Off | Multiplies incoming Excavation XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.fishing` | Off | Multiplies incoming Fishing XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.herbalism` | Off | Multiplies incoming Herbalism XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.mining` | Off | Multiplies incoming Mining XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.repair` | Off | Multiplies incoming Repair XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.smelting` | Off | Multiplies incoming Smelting XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.swords` | Off | Multiplies incoming Swords XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.taming` | Off | Multiplies incoming Taming XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.unarmed` | Off | Multiplies incoming Unarmed XP by 1.1. |
| `mcmmo.perks.xp.10percentboost.woodcutting` | Off | Multiplies incoming Woodcutting XP by 1.1. |
| `mcmmo.perks.xp.150percentboost` | Off | Multiplies incoming XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.*` | Off | Multiplies incoming XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.acrobatics` | Off | Multiplies incoming Acrobatics XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.alchemy` | Off | Multiplies incoming Alchemy XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.all` | Off | Multiplies incoming XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.archery` | Off | Multiplies incoming Archery XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.axes` | Off | Multiplies incoming Axes XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.excavation` | Off | Multiplies incoming Excavation XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.fishing` | Off | Multiplies incoming Fishing XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.herbalism` | Off | Multiplies incoming Herbalism XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.mining` | Off | Multiplies incoming Mining XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.repair` | Off | Multiplies incoming Repair XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.smelting` | Off | Multiplies incoming Smelting XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.swords` | Off | Multiplies incoming Swords XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.taming` | Off | Multiplies incoming Taming XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.unarmed` | Off | Multiplies incoming Unarmed XP by 2.5. |
| `mcmmo.perks.xp.150percentboost.woodcutting` | Off | Multiplies incoming Woodcutting XP by 2.5. |
| `mcmmo.perks.xp.50percentboost` | Off | Multiplies incoming XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.*` | Off | Multiplies incoming XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.acrobatics` | Off | Multiplies incoming Acrobatics XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.alchemy` | Off | Multiplies incoming Acrobatics XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.all` | Off | Multiplies incoming XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.archery` | Off | Multiplies incoming Archery XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.axes` | Off | Multiplies incoming Axes XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.excavation` | Off | Multiplies incoming Excavation XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.fishing` | Off | Multiplies incoming Fishing XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.herbalism` | Off | Multiplies incoming Herbalism XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.mining` | Off | Multiplies incoming Mining XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.repair` | Off | Multiplies incoming Repair XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.smelting` | Off | Multiplies incoming Smelting XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.swords` | Off | Multiplies incoming Swords XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.taming` | Off | Multiplies incoming Taming XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.unarmed` | Off | Multiplies incoming Unarmed XP by 1.5. |
| `mcmmo.perks.xp.50percentboost.woodcutting` | Off | Multiplies incoming Woodcutting XP by 1.5. |
| `mcmmo.perks.xp.all` | Off | XP Perks typically given to donors or VIPs. |
| `mcmmo.perks.xp.customboost` | Off | Multiplies incoming XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.*` | Off | Multiplies incoming XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.acrobatics` | Off | Multiplies incoming Acrobatics XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.alchemy` | Off | Multiplies incoming Acrobatics XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.all` | Off | Multiplies incoming XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.archery` | Off | Multiplies incoming Archery XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.axes` | Off | Multiplies incoming Axes XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.excavation` | Off | Multiplies incoming Excavation XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.fishing` | Off | Multiplies incoming Fishing XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.herbalism` | Off | Multiplies incoming Herbalism XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.mining` | Off | Multiplies incoming Mining XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.repair` | Off | Multiplies incoming Repair XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.smelting` | Off | Multiplies incoming Smelting XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.swords` | Off | Multiplies incoming Swords XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.taming` | Off | Multiplies incoming Taming XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.unarmed` | Off | Multiplies incoming Unarmed XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.customboost.woodcutting` | Off | Multiplies incoming Woodcutting XP by the boost amount defined in the experience config. |
| `mcmmo.perks.xp.double` | Off | Doubles incoming XP. |
| `mcmmo.perks.xp.double.*` | Off | Doubles incoming XP. |
| `mcmmo.perks.xp.double.acrobatics` | Off | Doubles incoming Acrobatics XP. |
| `mcmmo.perks.xp.double.alchemy` | Off | Doubles incoming Alchemy XP. |
| `mcmmo.perks.xp.double.all` | Off | Doubles incoming XP. |
| `mcmmo.perks.xp.double.archery` | Off | Doubles incoming Archery XP. |
| `mcmmo.perks.xp.double.axes` | Off | Doubles incoming Axes XP. |
| `mcmmo.perks.xp.double.excavation` | Off | Doubles incoming Excavation XP. |
| `mcmmo.perks.xp.double.fishing` | Off | Doubles incoming Fishing XP. |
| `mcmmo.perks.xp.double.herbalism` | Off | Doubles incoming Herbalism XP. |
| `mcmmo.perks.xp.double.mining` | Off | Doubles incoming Mining XP. |
| `mcmmo.perks.xp.double.repair` | Off | Doubles incoming Repair XP. |
| `mcmmo.perks.xp.double.smelting` | Off | Doubles incoming Smelting XP. |
| `mcmmo.perks.xp.double.swords` | Off | Doubles incoming Swords XP. |
| `mcmmo.perks.xp.double.taming` | Off | Doubles incoming Taming XP. |
| `mcmmo.perks.xp.double.unarmed` | Off | Doubles incoming Unarmed XP. |
| `mcmmo.perks.xp.double.woodcutting` | Off | Doubles incoming Woodcutting XP. |
| `mcmmo.perks.xp.quadruple` | Off | Quadruples incoming XP. |
| `mcmmo.perks.xp.quadruple.*` | Off | Quadruples incoming XP. |
| `mcmmo.perks.xp.quadruple.acrobatics` | Off | Quadruples incoming Acrobatics XP. |
| `mcmmo.perks.xp.quadruple.alchemy` | Off | Quadruples incoming Alchemy XP. |
| `mcmmo.perks.xp.quadruple.all` | Off | Quadruples incoming XP. |
| `mcmmo.perks.xp.quadruple.archery` | Off | Quadruples incoming Archery XP. |
| `mcmmo.perks.xp.quadruple.axes` | Off | Quadruples incoming Axes XP. |
| `mcmmo.perks.xp.quadruple.excavation` | Off | Quadruples incoming Excavation XP. |
| `mcmmo.perks.xp.quadruple.fishing` | Off | Quadruples incoming Fishing XP. |
| `mcmmo.perks.xp.quadruple.herbalism` | Off | Quadruples incoming Herbalism XP. |
| `mcmmo.perks.xp.quadruple.mining` | Off | Quadruples incoming Mining XP. |
| `mcmmo.perks.xp.quadruple.repair` | Off | Quadruples incoming Repair XP. |
| `mcmmo.perks.xp.quadruple.smelting` | Off | Quadruples incoming Smelting XP. |
| `mcmmo.perks.xp.quadruple.swords` | Off | Quadruples incoming Swords XP. |
| `mcmmo.perks.xp.quadruple.taming` | Off | Quadruples incoming Taming XP. |
| `mcmmo.perks.xp.quadruple.unarmed` | Off | Quadruples incoming Unarmed XP. |
| `mcmmo.perks.xp.quadruple.woodcutting` | Off | Quadruples incoming Woodcutting XP. |
| `mcmmo.perks.xp.triple` | Off | Triples incoming XP. |
| `mcmmo.perks.xp.triple.*` | Off | Triples incoming XP. |
| `mcmmo.perks.xp.triple.acrobatics` | Off | Triples incoming Acrobatics XP. |
| `mcmmo.perks.xp.triple.alchemy` | Off | Triples incoming Acrobatics XP. |
| `mcmmo.perks.xp.triple.all` | Off | Triples incoming XP. |
| `mcmmo.perks.xp.triple.archery` | Off | Triples incoming Archery XP. |
| `mcmmo.perks.xp.triple.axes` | Off | Triples incoming Axes XP. |
| `mcmmo.perks.xp.triple.excavation` | Off | Triples incoming Excavation XP. |
| `mcmmo.perks.xp.triple.fishing` | Off | Triples incoming Fishing XP. |
| `mcmmo.perks.xp.triple.herbalism` | Off | Triples incoming Herbalism XP. |
| `mcmmo.perks.xp.triple.mining` | Off | Triples incoming Mining XP. |
| `mcmmo.perks.xp.triple.repair` | Off | Triples incoming Repair XP. |
| `mcmmo.perks.xp.triple.smelting` | Off | Triples incoming Smelting XP. |
| `mcmmo.perks.xp.triple.swords` | Off | Triples incoming Swords XP. |
| `mcmmo.perks.xp.triple.taming` | Off | Triples incoming Taming XP. |
| `mcmmo.perks.xp.triple.unarmed` | Off | Triples incoming Unarmed XP. |
| `mcmmo.perks.xp.triple.woodcutting` | Off | Triples incoming Woodcutting XP. |

## Bypasses

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.bypass.*` | Off | Implies all bypass permissions. |
| `mcmmo.bypass.all` | Off | Implies all bypass permissions. |
| `mcmmo.bypass.arcanebypass` | Off | Allows user to bypass Arcane Repair so he will never lose enchantments. |
| `mcmmo.bypass.fishingtraps` | Off | Allows user to bypass finding traps when Fishing. |
| `mcmmo.bypass.hardcoremode` | Off | Allows user to bypass negative penalties of Hardcore mode. |

## Other Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `mcmmo.*` | Off | Grants `mcmmo.all` through the bundled permission tree. Permission managers may expand wildcards separately. |
| `mcmmo.admin` | Off | Grants the mcconvert.all and xprate.all command groups only. |
| `mcmmo.all` | Off | Broad mcMMO access, including admin commands, perks, skills and bypasses. Skill unlocks are separate. |
| `mcmmo.defaults` | Everyone | Base player group for commands, chat, skills, mob health and the login message. |
| `mcmmo.defaultsop` | OP | Operator group for admin chat, commands, items and tools. |
| `mcmmo.item.*` | Off | Implies all `mcmmo.item` permissions. |
| `mcmmo.item.all` | OP | Implies all `mcmmo.item` permissions. |
| `mcmmo.item.chimaerawing` | OP | Allows use of Chimaera Wing item. |
| `mcmmo.mobhealthdisplay` | Everyone | Allows viewing of mob health display during combat. |
| `mcmmo.motd` | Everyone | Allows access to the motd. |
| `mcmmo.party.*` | Off | Implies access to all mcmmo party permissions. |
| `mcmmo.party.all` | Off | Implies access to all mcmmo party permissions. |
| `mcmmo.party.friendlyfire` | Off | Allows in-party friendly fire if both attacker and victim have this permission. |
| `mcmmo.showversion` | Everyone | Display the version in the login message. |
| `mcmmo.skillreset` | Off | Grants the skill reset group and explicitly denies the group for resetting other players. |
| `mcmmo.tools.*` | Off | Implies all `mcmmo.tools` permissions. |
| `mcmmo.tools.all` | OP | Implies all `mcmmo.tools` permissions. |
| `mcmmo.tools.updatecheck` | OP | Notifies admins if there is a new version of mcMMO available. |

## Additional checks

- With world-based teleport permissions enabled, mcMMO registers `mcmmo.commands.ptp.world.<world>` for each loaded world. Only operators receive it by default.
- `mcmmo.commands.mcconvert` is a legacy fallback when the specific conversion permission is unset.
- `mcmmo.ability.repair.repairbonus` appears only as a child permission. The declared Super Repair permission is `mcmmo.ability.repair.superrepair`.
