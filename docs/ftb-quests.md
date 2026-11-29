# Optional FTB Quests chapter

The **Step Forward** chapter is for Minecraft 1.21.1 packs using FTB Quests on NeoForge or Fabric. Install FTB Quests and its dependencies, then copy `stepforward_gear.snbt` into your instance's or server's `config/ftbquests/quests/chapters/` folder. [NeoForge releases](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge/files/all?version=1.21.1) · [Fabric releases](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-fabric/files/all?version=1.21.1) · [Chapter file](../examples/ftb-quests/config/ftbquests/quests/chapters/stepforward_gear.snbt)

Start the world or run `/ftbquests reload` as an operator, then open the quest book and select **Step Forward**. FTB Quests imports the chapter's English text when it loads the file. [FTB Quests commands](https://docs.feed-the-beast.com/mod-docs/1.21.1/mods/suite/Quests/Developer/Commands/)

The chapter tracks four milestones in order.

1. Obtain a Kinetic Core.
2. Obtain Kinetic Boots.
3. Obtain an Ascendant Matrix.
4. Obtain an Ascendant Chestplate.

Each item task leaves the item in your inventory. Basic Step Assist is available from first spawn, and the chapter tracks equipment progression.

Crafting the Matrix and Chestplate in the Assembly Station requires `technology.enabled` and `assembly.enabled`. Vanilla Plus and Technology enable both by default. [Server settings and presets](modpack-support.md)

## Playtests

The optional test profiles use FTB Quests `2101.1.39`, FTB Library `2101.1.40`, FTB Teams `2101.1.9`, and Architectury `13.0.11`. The first launch imports the chapter into an isolated game directory and completes it through item acquisition. The second launch reopens that world and checks that all four completions were saved.

```sh
./gradlew -PtestFtbQuests :neoforge:runClient
./gradlew -PtestFtbQuests -PverifyFtbQuestSave :neoforge:runClient
```

Use `:fabric:runClient` for both commands to test Fabric. Use `-PverifyFtbQuestsAbsent -I gradle/first-spawn-test.gradle` with any of the three loaders to run the first-spawn baseline without FTB Quests.
