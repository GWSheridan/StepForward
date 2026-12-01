# Modpack Support

Step Forward uses Minecraft 1.21.1 datapacks for crafting, the Ascendant Assembly Station, and Workbench upgrade definitions. Install your pack in the world's `datapacks` directory. Use data pack format 48 and run `/reload` after editing the pack.

## Recipes and ingredient tags

Replace a recipe using the same namespace and path, such as `data/stepforward/recipe/kinetic_boots.json`. Assembly Station recipes use the `stepforward:ascendant_assembly` type with the same ingredient and result format as a shapeless recipe. The station accepts up to three ingredients.

The Ascendant Boots upgrade uses `stepforward:ascendant_boots_upgrade` with the same recipe format. This type requires exactly one Quantum Boots input and one Ascendant Boots output. It carries the input boots' saved components into the output and then applies any components specified in the recipe's result.

Add items to the shared tags under `data/stepforward/tags/item/` to give players more ingredient choices across the recipes that use them. Set `replace` to `true` in your tag file to supply the entire list.

| Tag | Default member |
| --- | --- |
| `stepforward:kinetic_conductors` | Copper Ingot |
| `stepforward:kinetic_crystals` | Amethyst Shard |
| `stepforward:ascendant_alloys` | Netherite Ingot |

## Workbench upgrades

Override `data/stepforward/recipe/workbench/step_height.json` to change the cost and maximum height for new Step Height installations. This example charges 7 KE and grants up to +0.50 blocks.

```json
{
  "type": "stepforward:workbench_upgrade",
  "upgrade": "step_height",
  "installation_ke": 7,
  "strength": 50,
  "enabled": true
}
```

| Recipe filename | `upgrade` | Meaning of `strength` |
| --- | --- | --- |
| `step_height.json` | `step_height` | Maximum bonus in hundredths of a block. Use a multiple of 5 from 5 to 100. |
| `impact_absorption.json` | `impact_absorption` | Fall damage reduction from 0 to 100 percent. |
| `energy_efficiency.json` | `energy_efficiency` | Ability KE cost reduction from 0 to 100 percent. |

Installation cost is a whole number from 0 to 10,000 KE and is charged when the world's KE system is enabled. Set `enabled` to `false` to block new installations while allowing existing modules to be removed. A missing recipe also blocks new installations. Installed modules keep their saved strength and calibration when the datapack changes. The Calibration Station offers five equal steps from zero to each pair's installed maximum.

## Just Enough Items

Install JEI for Minecraft 1.21.1 on the client to browse Ascendant Assembly Station recipes and Kinetic Workbench upgrades. Hover over either station item and press the JEI Show Uses key (default `U`) to open its category. [JEI releases](https://github.com/mezz/JustEnoughItems/releases)

The categories use the current world's recipes, including ingredient tags, installation costs, and effects. Datapack changes appear after `/reload`. JEI omits disabled or missing upgrade installations. A module's crafting recipe can still appear under its own category. Server settings control access to the stations and whether the world charges KE for installation.

## Roughly Enough Items

On NeoForge or Fabric, install REI for Minecraft 1.21.1 with its listed dependencies. Hover over the Ascendant Assembly Station or Kinetic Workbench in REI and press Show Uses (default `U`) to open the corresponding category. [REI downloads](https://www.curseforge.com/minecraft/mc-mods/roughly-enough-items/files/all?version=1.21.1)

REI displays Assembly inputs, including tag alternatives, and the Workbench's module, upgraded boots, KE installation cost, and effect. The displays refresh from the world's datapack on `/reload` and omit disabled or missing installations. Server settings still control station access and KE charges.

Use the development playtests to check both categories before and after datapack reloads and to verify first-spawn stepping.

```sh
./gradlew -PtestRei -I gradle/first-spawn-test.gradle :neoforge:runClient :fabric:runClient
./gradlew -PverifyReiAbsent -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
```

## EMI

Install EMI for Minecraft 1.21.1 on NeoForge or Fabric. Hover over the Ascendant Assembly Station or Kinetic Workbench in EMI and press View Uses (default `U`) to open its recipes. [EMI releases](https://github.com/emilyploszaj/emi/releases/tag/1.1.24%2B1.21.1)

EMI shows the current Assembly inputs and outputs, including alternatives supplied by tags. Workbench displays include the module, upgraded boots, installation cost in KE, and effect. The displays refresh after `/reload` and omit disabled or missing installations. Server settings control station access and whether installations charge KE.

Use these development playtests to check both displays across datapack reloads and to verify first-spawn stepping.

```sh
./gradlew -PtestEmi -I gradle/first-spawn-test.gradle :neoforge:runClient :fabric:runClient
./gradlew -PverifyEmiAbsent -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
```

## Curios

Install Curios for Minecraft 1.21.1 on NeoForge and equip a Kinetic Core in a **Charm** slot. In multiplayer, install Curios on the server and client. Press **V** to discharge the equipped Core into your KE balance, or sneak and press **V** to charge it. Rebind **Use Equipped Kinetic Core** in the Step Forward section of Controls. [Curios downloads](https://www.curseforge.com/minecraft/mc-mods/curios/files/all?page=1&version=1.21.1)

Each use transfers up to 10 KE within the Core and player capacity limits. Charging protects the player's emergency reserve, and saved charge travels with the Core when you unequip it. The key targets the first active Charm slot containing a Kinetic Core. Transfers require Kinetic Energy, `technology.enabled`, and `core.enabled` on the server.

The Curios playtest covers its inventory screen, the equipped transfer key, server settings, and saving and reopening a world with the Core equipped.

```sh
./gradlew -PtestCurios -I gradle/first-spawn-test.gradle :neoforge:runClient
./gradlew -PverifyCuriosAbsent -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
```

## Accessories

Install Accessories and its listed dependencies on NeoForge or Fabric and equip a Kinetic Core in an Accessories **Charm** slot. In multiplayer, install Accessories on both the server and client. Press **V** to discharge, or sneak and press **V** to charge. Rebind **Use Equipped Kinetic Core** in Controls. [Accessories downloads](https://www.curseforge.com/minecraft/mc-mods/accessories/files/all?page=1&version=1.21.1)

On NeoForge 21.1.262 and later, use owo-lib `0.12.15.6-beta.1+1.21` or a compatible newer build for the world-join handshake fix. [NeoForge owo-lib download](https://modrinth.com/mod/owo-lib/version/wbdHEItB)

An equipped Core uses the same transfer limit, saved charge, emergency reserve, and server toggles as a Curios Core. When both integrations are installed on NeoForge, the key uses a Core in the first active Curios Charm slot if one is equipped. Otherwise it uses the first Accessories Charm slot with a Core. Each press transfers energy through a single Core.

```sh
./gradlew -PtestAccessories -I gradle/first-spawn-test.gradle :neoforge:runClient :fabric:runClient
./gradlew -PtestAccessoriesWithCurios -I gradle/first-spawn-test.gradle :neoforge:runClient
./gradlew -PverifyAccessoriesAbsent -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
```

## Trinkets

Install Trinkets for Minecraft 1.21.1 on Fabric and equip a Kinetic Core in the **Necklace** slot beside the chest armor slot. In multiplayer, install Trinkets on both the server and client. Press **V** to discharge, or sneak and press **V** to charge. Rebind **Use Equipped Kinetic Core** in Controls. [Trinkets downloads](https://modrinth.com/mod/trinkets/version/3.10.0)

Transfers retain the standard limits, emergency reserve, and server feature toggles. Stored KE stays on the Core when it is unequipped. With both Accessories and Trinkets installed, each press uses one Core. The Accessories Charm slot takes priority when it holds a Kinetic Core.

```sh
./gradlew -PtestTrinkets -I gradle/first-spawn-test.gradle :fabric:runClient
./gradlew -PtestTrinketsWithAccessories -I gradle/first-spawn-test.gradle :fabric:runClient
./gradlew -PverifyTrinketsAbsent -PverifyAccessoriesAbsent -PverifyCuriosAbsent -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
```

## External Charger power

The Kinetic Charger can accept Forge Energy on NeoForge and Forge, or Team Reborn Energy on Fabric. Use matching Step Forward versions on the server and clients so they can synchronize the Charger menu. On Fabric, install the compatible Energy API on the server and every connecting client, or in your single-player profile. Fabric synchronizes the library's energy data component when clients join. [Fabric Energy API 4.1.0](https://maven.fabricmc.net/teamreborn/energy/4.1.0/)

Set `enabled=true` in the world's `serverconfig/stepforward-external-energy.properties` and run `/stepforward reload`. The Modpack presets leave this setting off by default. The Charger also requires Kinetic Energy, the Charger, and the Core to be enabled in the server settings.

| Setting | Default | Effect |
| --- | --- | --- |
| `enabled` | `false` | Enables external power input and the **Use external** button. |
| `milli-ke-per-unit` | `10` | Each accepted external unit becomes 0.010 KE at the default rate. |
| `input-per-tick` | `100` | Caps the total input per Charger each game tick across all sides. |

The two numeric settings accept whole numbers from `1` to `50000`. Attach a compatible cable to any face, put a Core into the Charger, and select **Use external**. The Charger stores up to 50 KE in the world and accepts only whole external units that fit. Both controls use your private Core slot. **Use player KE** spends from your own balance above the emergency reserve, while **Use external** spends from the block's shared buffer. Cables can only send power into the Charger. Changing the conversion rate applies to future input. Breaking the Charger clears its buffer.

```sh
./gradlew -PtestExternalEnergy -I gradle/first-spawn-test.gradle :neoforge:runClient :forge:runClient :fabric:runClient
./gradlew -PtestCharger -PverifyExternalEnergyApiAbsent -I gradle/first-spawn-test.gradle :fabric:runClient
```

## Server feature settings

### World presets

Use `/stepforward preset` to see the active preset. An operator can change it with `/stepforward preset <id>`. To set a preset before the world starts, put `preset=<id>` in `serverconfig/stepforward-preset.properties`. Run `/stepforward reload` if you edit the file while the server is running.

| Preset ID | Movement | Kinetic Energy | Technology | Player mode selection |
| --- | --- | --- | --- | --- |
| `classic` | Classic step assist up to 1.0 block | Off | Off | Locked by default |
| `vanilla-plus` | Adaptive step assist up to 1.25 blocks | Off | On | Allowed |
| `technology` | Adaptive step assist up to 1.25 blocks | On | On | Allowed |

New worlds use Vanilla Plus. Momentum and advanced abilities default to off in all three presets. Technology lets players earn KE through movement from an empty inventory.

An uncommented setting in any gameplay configuration file overrides the preset. For example, `capacity=72` in `stepforward-energy.properties` keeps the capacity at 72 KE when a preset enables energy. Switching from Classic to Technology changes the energy default while keeping that capacity. If the file also contains `enabled=false`, energy stays off.

Older worlds may already have active entries for every default. Comment out or remove any entry that should inherit from the selected preset. New worlds start with commented examples. Switching presets writes only the preset file and keeps the individual settings. A rejected switch leaves the previous preset and settings active.

### Technology toggles

Edit the world's `serverconfig/stepforward-technology.properties` and run `/stepforward reload` as an operator. The server checks the settings when a player opens a station or uses it.

| Setting | What setting it to `false` disables |
| --- | --- |
| `technology.enabled` | All technology features listed below. |
| `workbench.enabled` | Workbench access and module transactions. |
| `charger.enabled` | Charger access and charge transfers at the station. |
| `analyser.enabled` | Momentum Analyser access and sampling. |
| `calibration.enabled` | Calibration Station access and saved tuning changes. |
| `assembly.enabled` | Assembly Station access and assembly. |
| `core.enabled` | Charging or discharging a Kinetic Core held in a hand. |
| `equipment.enabled` | Gear perks such as Kinetic step height, Padded Soles fall protection, Jump Spring strength, and equipment energy bonuses. |

Vanilla Plus and Technology default all entries to `true`. Classic defaults the master switch to `false`. The switches govern gameplay access and perks. Crafting recipes remain available to datapacks, and equipment keeps its ordinary armour attributes. Setting `technology.enabled=false` with the default movement settings gives players basic Step Assist from first spawn without the technology systems.

### Powered Ascendant landings

Edit `serverconfig/stepforward-ascendant-landing.properties` and run
`/stepforward reload` as an operator. Players can view the effective rules
with `/stepforward landing`.

| Setting | Default | Valid values |
| --- | --- | --- |
| `enabled` | `true` | `true` or `false` |
| `energy-cost` | `5` | 0 to 10,000 whole KE |
| `minimum-damage` | `4` | Positive whole damage points after fall-related attributes and before enchantments |
| `reduction-percent` | `50` | 1 to 99 whole percent |

The assist requires all four Ascendant pieces, enabled KE and equipment
perks, and enough KE above the emergency reserve to cover the cost. A cost
of zero makes the assist free in KE-enabled worlds. An invalid edit rejects
the reload and keeps the active settings. Preset changes preserve the file
and apply the new preset's energy and equipment rules.

### Grappling Module

Edit the `grapple.*` rules in `serverconfig/stepforward-abilities.properties`
and run `/stepforward reload`. The module must be held in either hand, and
the world's movement abilities and equipment perks must be enabled.

| Setting | Default |
| --- | --- |
| `grapple.enabled` | `true` |
| `grapple.multiplayer` | `true` |
| `grapple.range` | 12 blocks |
| `grapple.strength` | 0.95 |
| `grapple.duration` | 12 ticks |
| `grapple.cooldown` | 50 ticks |
| `grapple.energy-cost` | 8 KE before equipment discounts |
| `grapple.required-item` | Empty, with no extra item required |

The server spends KE above the emergency reserve after finding a valid
anchor and a clear pull. The anchor must be a visible sturdy block face
within range. Sneaking or releasing the held module ends the pull.
