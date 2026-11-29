# Optional CraftTweaker support

Step Forward 0.4.5-dev supports CraftTweaker 21.0.38 for Minecraft 1.21.1 on NeoForge and Fabric. Install the CraftTweaker build for your loader and copy the two examples into your game's or server's `scripts/` folder. Forge packs can use the existing recipe datapacks. [CraftTweaker releases](https://www.curseforge.com/minecraft/mc-mods/crafttweaker/files/all?version=1.21.1) · [Datapack guide](modpack-support.md)

Run `/reload` as an operator to apply script edits while a world is running.

## Assembly Station recipes

Import `mods.stepforward.StepForwardRecipes` and call `setAssemblyRecipe(id, definition)`. Use an existing recipe ID to replace that Assembly Station recipe, or use a new ID to add one. The definition uses the station's shapeless recipe format and accepts up to three ingredients. The example replaces the Ascendant Matrix recipe so either one quartz or one raw gold produces a Matrix. [Assembly script](../examples/crafttweaker/stepforward_assembly.zs)

## Workbench upgrades

Call `setWorkbenchUpgrade(definition)` with an `upgrade` ID, `installation_ke`, `strength`, and optional `enabled`. Step Forward uses the same values and limits as its datapack recipes. The example sets Step Height to 7 KE and +0.50 blocks, sets Energy Efficiency to 3 KE and a 40% reduction, and disables new Impact Absorption installations. Existing boots keep their saved upgrades. [Workbench script](../examples/crafttweaker/stepforward_workbench.zs)

The modpack guide lists the strength units and ranges for each upgrade. The server controls station access and whether installations charge KE. JEI shows the active recipes sent by the server and omits disabled upgrade installations. [Modpack guide](modpack-support.md)

## Run the playtests

```sh
./gradlew -PtestCraftTweaker -PwithJei -I gradle/first-spawn-test.gradle :neoforge:runClient
```

Use `:fabric:runClient` for Fabric. These runs stage the example scripts in an isolated game directory and check real station transactions and the JEI screens. Use `-PtestModpack` in place of `-PtestCraftTweaker -PwithJei` for the datapack and first-spawn checks without CraftTweaker on any of the three loaders.
