# Modpack Support

Step Forward uses Minecraft 1.21.1 datapacks for crafting, the Ascendant Assembly Station, and Workbench upgrade definitions. Install your pack in the world's `datapacks` directory. Use data pack format 48 and run `/reload` after editing the pack.

## Recipes and ingredient tags

Replace a recipe using the same namespace and path, such as `data/stepforward/recipe/kinetic_boots.json`. Assembly Station recipes use the `stepforward:ascendant_assembly` type with the same ingredient and result format as a shapeless recipe. The station accepts up to three ingredients.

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

## Server feature settings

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
| `equipment.enabled` | Kinetic gear's step-height, fall protection, and energy perks. |

All entries default to `true`. The switches govern gameplay access and perks. Crafting recipes remain available to datapacks, and equipment keeps its ordinary armour attributes. Setting `technology.enabled=false` with the default movement settings gives players basic Step Assist from first spawn without the technology systems.
