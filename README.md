# lbFarmer

Paper/Spigot 1.21 farmer plugin (Folia supported). Region-bound virtual collectors with
per-product levels, XP collection, automation modules, NPC visuals and an open module API.

## Features

- Virtual stock per farmer with per-product upgrade levels (`collected-materials.yml`)
- Stock conversions (`conversions.yml`), XP collector + XP selling
- Modules: AutoSell, AutoHarvest, SpawnerKiller, AutoDeposit, Compactor, Magnet, XP Collector, Production
- NPC visuals: Citizens / FancyNpcs / ZNPCsPlus (reflective, optional) or hologram-only mode
- Logs, rank permissions, appearance editor (entity/baby/profession/glow), relocate, vouchers, eggs
- Own PlaceholderAPI expansion: `%lbfarmer_stored/level/fullness/xp/farmers/earned/top_earned_1/top_stored_1%`

## Commands (`/lbfarmer`, aliases `lbf`, `farmer`)

buy, manage, info, top, admin, give, voucher, egg, sell [all], sellxp, remove,
stats, invite, reload, return, setowner, bulkedit, near, productiondebug,
clearpermcache, deleteall. (`interact` is hidden, used by NPC click actions.)

## Hooks (`config.yml` → `hooks`)

| Type | Key | Options |
|---|---|---|
| Region | `provider` | auto, worldguard, towny, griefprevention, lands, protectionstones, griefdefender, ultimateclaims |
| Skyblock | auto | SuperiorSkyblock2, BentoBox, IridiumSkyblock, ASkyBlock, FabledSkyBlock, DeluxeSkyblock |
| Money | `money` | auto, vault, playerpoints |
| Price | `price-source` | default, shopguiplus, economyshopgui, excellentshop |
| Interaction | `interaction` | auto, none, citizens, fancy, znpcs |
| Stacker | auto | RoseStacker, WildStacker |
| Permission | auto | LuckPerms (cached), default |
| Items | auto | ItemsAdder, Oraxen |
| Placeholders | — | PlaceholderAPI consumed + `%lbfarmer_*%` provided |

Storage: `data.storage-type: yaml | sqlite | mysql` (SQLite/MySQL drivers shaded).

## Developer API

- Facade: `com.lbfarmer.api.LbFarmerAPI` (lookup by id/owner/region/block, stock queries, menu openers)
- Events: `FarmerCreate/Delete/LevelUp/Sell/StorageFull/Toggle/ToggleSetting/RoleChange/ItemCollect/GuiOpen`
- External modules: implement `com.lbfarmer.api.module.LbFarmerModule`, register via
  `META-INF/services/com.lbfarmer.api.module.LbFarmerModule`, drop the jar into
  `plugins/lbFarmer/modules/`. Per-farmer on/off state and `moduleAttributes` persist automatically.

## Build

Requires Java 21 + Maven. `mvn package` produces `target/lbFarmer-1.0.0.jar`.
`mvn test` runs the suite (MockBukkit, no server needed).
