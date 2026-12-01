# Step Forward

Step Forward is a movement mod for Minecraft Java Edition 1.21.1. Its default
Adaptive mode lets a new Survival player walk and sprint up full blocks from
first spawn. Step Assist works with an empty inventory and requires no
equipment, Kinetic Energy, progression, or activation key.

Step height follows Minecraft’s collision shapes. First-person camera smoothing
can be disabled in the client settings. Each world controls its own movement
policy, including the height limit, sprint and sneak behaviour, and whether
players can choose their own movement mode. Use `/stepforward status` to see your
current mode and effective height.

Craft **Mechanical Boots** with two copper ingots above two leather pieces in
the outer columns of a crafting table. Craft **Padded Soles** from leather and
any wool, then combine the soles with the boots in either crafting grid. The
upgrade reduces fall damage by 15% while worn and costs zero KE. The boots
keep their damage, enchantments, and name.

Combine Mechanical Boots and two iron ingots to make **Reinforced Boots**.
They provide two armor points and have 208 durability. The conversion keeps
Padded Soles and saved item data, including the boots' current wear. Craft
a **Jump Spring** from two iron nuggets and a copper ingot, then combine it
with Reinforced Boots for +0.05 Jump Strength while worn. The spring uses
zero KE, and both boot tiers accept Padded Soles.

Worlds can also enable Momentum, movement abilities, and Kinetic Energy.
Kinetic Boots add step height and reduce fall damage. A Kinetic Core can store
and return energy earned by the player.

Craft Reinforced Boots with an empty Kinetic Core to convert them into Kinetic
Boots. The conversion keeps wear, names, enchantments, Padded Soles, and the
Jump Spring. Padded Soles and the default Impact Absorption module work
together and multiply the fall damage by 0.68 before vanilla rounding.

Craft Kinetic Boots with an echo shard and an ender pearl to make
**Quantum Boots**. Conversion carries the fitted upgrades, calibrated step
height, and saved item data forward. The Workbench and Calibration Station
accept Quantum Boots.

With Momentum enabled, Quantum Boots increase aerial steering grip by 50%,
up to the normal maximum. With KE enabled, they provide a 30% cost discount
for Air Dash, Double Jump, and Wall Jump. The strongest applicable discount
takes precedence. The world's equipment setting controls both Quantum perks.

The Kinetic Workbench installs and removes three modules on Kinetic Boots. By default,
Step Height adds 0.25 blocks, Impact Absorption reduces fall damage by 20%, and
Energy Efficiency reduces movement ability KE costs by 20%.
The Workbench charges for installation only in worlds with Kinetic Energy
enabled. Datapacks can change each module's cost and strength or disable its
installation. Installed modules retain the values saved on the boots.

The Kinetic Charger transfers your available KE into a Kinetic Core, up to
the core's 50 KE capacity. It preserves your emergency reserve and stores
the charge on the core so you can carry or trade it.

The Momentum Analyser records a three-second movement sample. It reports
average speed, directional momentum, KE generated, and effective step height
with your current equipment.

The Kinetic Calibration Station lets you set an installed Step Height
module in five equal steps from zero to its installed maximum. The default
maximum is +0.25 blocks. Each choice is saved on the boots in the station.

The Ascendant Assembly Station makes an Ascendant Matrix and an Ascendant
Chestplate from late-game materials. The chestplate provides armour and
reduces movement ability costs by 25% in worlds with Kinetic Energy enabled.
Combine Quantum Boots and an Ascendant Matrix in the station to make
**Ascendant Boots**. They carry forward the Quantum aerial perks, fitted
upgrades, calibration, and saved item data. With equipment and KE enabled,
a surviving wearer recovers 1 KE per point of health lost to a landing, up
to 4 KE per landing. Harmless landings yield zero KE.

Assemble **Ascendant Leggings** from an Ascendant Matrix, a piston, and a
netherite ingot. In worlds with Momentum and equipment perks enabled, the
leggings increase forward acceleration by 25% when sprinting on the ground.
They use zero KE.

Assemble an **Ascendant Helmet** from an Ascendant Matrix, a spyglass,
and a netherite ingot. With KE and equipment perks enabled, the helmet
boosts energy earned from eligible movement by up to 25%. The world's
generation limit, capacity, and equipment requirements still apply.

Wear all four Ascendant pieces to enable powered landings in worlds with KE
and equipment perks enabled. By default, the full set halves fall damage
when an ordinary fall would deal at least 4 damage before enchantments. It
draws 5 KE from above the emergency reserve. The boots recover KE on unpowered
falls. A powered landing that deals no damage costs zero KE. Use
`/stepforward landing` to see the world's rules.
Operators can [tune powered landings](docs/modpack-support.md#powered-ascendant-landings).

Assemble a **Grappling Module** from an Ascendant Matrix, a chain, and a
tripwire hook. In worlds with movement abilities and equipment perks enabled,
aim at a solid block and use the module to pull toward it. Sneak to release
the pull. You can also bind **Grapple** in Controls and use it while holding
the module. By default, an anchor can be up to 12 blocks away and a successful
pull costs 8 KE before equipment discounts in KE-enabled worlds.

The optional Kinetic HUD displays your KE balance and capacity, movement mode,
and active ability cooldowns. Press **F7** in a world to turn it on, choose a
corner and scale, or switch on Reduced HUD Motion for immediate gauge updates.
Your HUD preferences are saved on the client.

Kinetic Dash, the Charger, and the Workbench give a sound and a short visual
cue when an action succeeds. Open **F7 → Kinetic Effects** to set the volume
or mute each cue. Turn on **Reduced Effects** to hide the visual cues.
The bundled sounds are by Kenney and are licensed under CC0 1.0. [Sound credits](common/src/main/resources/META-INF/stepforward-sound-credits.txt)
[Sci-Fi Sounds](https://kenney.nl/assets/sci-fi-sounds) ·
[Interface Sounds](https://kenney.nl/assets/interface-sounds)

## Modpack support

Datapacks can override crafting and Assembly Station recipes and extend the
shared ingredient tags. World settings in
`serverconfig/stepforward-technology.properties` control the five stations,
held Kinetic Cores, and equipment perks. Use `/stepforward reload` to apply
world settings and `/reload` to apply datapack changes.

Operators can set the world's defaults with `/stepforward preset classic`,
`/stepforward preset vanilla-plus`, or `/stepforward preset technology`.
Explicit world settings keep precedence when switching presets.
Optional JEI, REI, and EMI integrations show the world's Assembly Station recipes and Workbench
installation costs and effects. REI and EMI support are available on NeoForge and Fabric. [Modpack support guide](docs/modpack-support.md)

Add-ons can read player state and register custom Momentum surfaces. [Developer API guide](docs/developer-api.md)

NeoForge modpacks can use optional KubeJS scripts to register traction and read player state. [KubeJS guide](docs/kubejs.md)

NeoForge and Fabric packs can script Assembly Station recipes and Workbench upgrades with CraftTweaker. [CraftTweaker guide](docs/crafttweaker.md)

NeoForge and Fabric packs can import an FTB Quests chapter for Kinetic and Ascendant gear. [FTB Quests guide](docs/ftb-quests.md)

NeoForge players can charge and discharge a Kinetic Core equipped in a Curios Charm slot. [Curios controls](docs/modpack-support.md#curios)

NeoForge and Fabric players can use the same equipped Core controls in an Accessories Charm slot. [Accessories controls](docs/modpack-support.md#accessories)

Fabric players can also equip a Kinetic Core in a Trinkets Necklace slot. [Trinkets controls](docs/modpack-support.md#trinkets)

Modpacks can opt in to charging Kinetic Cores from external power. [External Charger setup](docs/modpack-support.md#external-charger-power)

## Install

Use Java 21 and a Minecraft 1.21.1 installation with NeoForge, Forge, or Fabric.
Put the JAR for your loader in the `mods` directory. Fabric also requires
Fabric API for Minecraft 1.21.1. For multiplayer, install the matching mod on
the server and each client.

[GitHub Releases](https://github.com/GWSheridan/StepForward/releases) ·
[Wiki](https://github.com/GWSheridan/StepForward/wiki)

## Build from source

Install JDK 21 and JDK 25. Start the Gradle wrapper with JDK 25 for the pinned
Fabric Loom version. Gradle uses the JDK 21 toolchain for compilation, tests,
and Minecraft development runs.

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`. Loader JARs are written to
`neoforge/build/libs`, `forge/build/libs`, and `fabric/build/libs`.

Run the Survival playtest with `./gradlew -I gradle/first-spawn-test.gradle :neoforge:runClient`.
Use `:forge:runClient` or `:fabric:runClient` for the other loaders. Add `-PtestMomentum`
to enable Momentum in the test world or `-PtestAbilities -PtestEnergy` to test a
paid dash and a Kinetic Core transfer.
Use `-PtestWorkbench` to test the recipes, menu transactions, and installed
effects, or `-PdisableWorkbench` to verify first-spawn stepping with the
station disabled.
Use `-PtestCharger` to test the Charger recipe, reserve protection, charge
capacity, and saving the charged core.
Use `-PtestAnalyser` to test stationary and moving samples, KE accounting,
teleport cancellation, and the effective step height with Kinetic Boots.
Use `-PtestCalibration` to test per-pair calibration and compare the
Momentum Analyser reports for calibrated and full-bonus boots.
Use `-PtestAssembly` to craft the station and chestplate through their
real menus, then verify the worn chestplate.
Use `-PtestHud` to check the displayed energy balance, a paid dash and its
cooldown, and saving and applying the HUD display options.
Use `-PtestEffects` to verify cue counts for successful and rejected actions,
volume and mute settings, and reduced effects.
Use `-PtestModpack` to test recipe overrides, ingredient tags, module values,
live reloads, and server-enforced technology settings.
Add `-PwithJei` to that run to check the JEI categories, including updated
ingredients, installation costs and effects, and disabled upgrades.
Use `-PtestPresets` to test preset switching, permissions, and preservation of
explicit overrides. Use `-PtestTechnologySpawn` to run the first-spawn route
in a separate fresh world with the Technology preset.
Use `-PtestDeveloperApi` to load the API test add-on and check player readings,
server settings, and custom surface traction after the first-spawn route.

Original creator and developer **GWSHERIDAN**. Released under the [MIT licence](LICENSE).
