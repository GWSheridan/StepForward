package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.client.WorkbenchScreen;
import io.github.gwsheridan.stepforward.minecraft.client.jei.JeiPlaytest;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.CalibrationMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ModpackPlaytest {
    private static final boolean CRAFT_TWEAKER = Boolean.getBoolean("stepforward.craftTweakerTest");
    private static final String PACK = "file/stepforward-pack-test";
    private static final String STRENGTH_PATH = "data/stepforward/recipe/workbench/step_height.json";
    private static final String ASSEMBLY_TAG_PATH = "data/stepforward/tags/item/assembly_test_materials.json";
    private static final KineticUpgrade STEP = KineticUpgrade.STEP_HEIGHT;
    private static final KineticUpgrade IMPACT = KineticUpgrade.IMPACT_ABSORPTION;
    private static final KineticUpgrade EFFICIENCY = KineticUpgrade.ENERGY_EFFICIENCY;
    private static final List<Station> STATIONS = List.of(
        new Station(Feature.WORKBENCH, StepEquipment.WORKBENCH, 2, -6),
        new Station(Feature.CHARGER, StepEquipment.CHARGER, 2, -7),
        new Station(Feature.ANALYSER, StepEquipment.ANALYSER, 2, -5),
        new Station(Feature.CALIBRATION, StepEquipment.CALIBRATION, -2, -5),
        new Station(Feature.ASSEMBLY, StepEquipment.ASSEMBLY, -2, -7)
    );
    private static final BlockPos DEDICATED_BENCH = new BlockPos(2, -59, 4);

    private final MinecraftServer server;
    private final int floor;
    private final ViewerPlaytest viewer;
    private CompletableFuture<Void> reload;
    private int stage;
    private int ticks;
    private boolean finished;
    private ItemStack installed;

    public ModpackPlaytest(Minecraft game, LocalPlayer player) {
        if (!CRAFT_TWEAKER) {
            try {
                Class.forName("com.blamejared.crafttweaker.api.CraftTweakerAPI", false, getClass().getClassLoader());
                throw new IllegalStateException("CraftTweaker was present in the datapack test profile");
            } catch (ClassNotFoundException expected) {
                System.out.println("STEP_FORWARD_TEST PASS crafttweaker_absent");
            }
        }
        if (!Boolean.getBoolean("stepforward.jeiTest")) {
            try {
                Class.forName("mezz.jei.api.IModPlugin", false, getClass().getClassLoader());
                throw new IllegalStateException("JEI was present in the no-JEI test profile");
            } catch (ClassNotFoundException expected) {
                System.out.println("STEP_FORWARD_TEST PASS jei_absent");
            }
        }
        server = game.getSingleplayerServer();
        floor = player.level().getMinBuildHeight() + 4;
        viewer = loadViewerPlaytest();
        if (server != null && viewer == null) {
            startIntegrated(player);
        }
    }

    private void startIntegrated(LocalPlayer player) {
        reload = server.submit(() -> {
            if (!CRAFT_TWEAKER) {
                copyPack();
            }
            write(config("stepforward-energy.properties"), "enabled=true\nenergy-per-block=0\nemergency-reserve=2\n");
            var joining = server.getPlayerList().getPlayer(player.getUUID());
            int initialCost = STEP.recipe(server.getRecipeManager()).installationKe();
            require(initialCost == (CRAFT_TWEAKER ? 7 : 4), "initial installation cost was " + initialCost);
            reloadSettings();
            for (Station station : STATIONS) {
                joining.serverLevel().setBlockAndUpdate(station.position(floor),
                    BuiltInRegistries.BLOCK.get(station.block()).defaultBlockState());
            }
            joining.connection.teleport(0.5, floor, -6, 180, 0);
            return CRAFT_TWEAKER ? CompletableFuture.<Void>completedFuture(null) : reloadPack();
        }).thenCompose(Function.identity());
    }

    public void tick(Minecraft game, LocalPlayer player) {
        if (finished) {
            return;
        }
        require(++ticks < 540, "timed out at stage " + stage);
        if (server == null) {
            dedicated(game, player);
            return;
        }
        if (reload == null) {
            if (viewer.checkDefaults()) {
                startIntegrated(player);
                ticks = 0;
            }
            return;
        }
        if (!reload.isDone()) {
            return;
        }
        reload.join();
        var clientRecipe = STEP.recipe(player.level().getRecipeManager());
        int expectedCost = stage == 0 ? 7 : 9;
        int expectedStrength = stage == 0 ? 50 : 30;
        if (clientRecipe == null || clientRecipe.installationKe() != expectedCost || clientRecipe.strength() != expectedStrength) {
            return;
        }
        if (stage == 1 && ticks < 10) {
            return;
        }
        if (Boolean.getBoolean("stepforward.jeiTest") && !JeiPlaytest.check(game, expectedCost, expectedStrength)) {
            return;
        }
        if (viewer != null && !viewer.check(game, stage, expectedCost, expectedStrength)) {
            return;
        }
        var playerId = player.getUUID();
        if (stage == 0) {
            reload = server.submit(() -> {
                var live = server.getPlayerList().getPlayer(playerId);
                if (!CRAFT_TWEAKER) {
                    checkVanillaRecipes(live);
                }
                checkAssembly(live, Items.QUARTZ);
                if (CRAFT_TWEAKER) {
                    checkAssembly(live, Items.RAW_GOLD);
                }
                installed = installAndCalibrate(live);
                live.setItemSlot(EquipmentSlot.FEET, installed);
                if (CRAFT_TWEAKER) {
                    return reloadScript(game.gameDirectory.toPath().resolve("scripts/stepforward_workbench.zs"));
                }
                write(packPath().resolve(STRENGTH_PATH), """
                    {"type":"stepforward:workbench_upgrade","upgrade":"step_height","installation_ke":9,"strength":30}
                    """);
                if (viewer != null) {
                    write(packPath().resolve(ASSEMBLY_TAG_PATH), """
                        {"replace":true,"values":["minecraft:echo_shard"]}
                        """);
                }
                return reloadPack();
            }).thenCompose(Function.identity());
            stage = 1;
            ticks = 0;
        } else {
            server.submit(() -> checkReloadAndToggles(server.getPlayerList().getPlayer(playerId))).join();
            String source = CRAFT_TWEAKER ? "crafttweaker recipes=assembly/quartz/raw_gold" : "integrated recipes=vanilla/tag/assembly";
            finish(game, source + " reload=7/50->9/30 calibration=20/50 "
                + "legacy=true station_toggles=5 held_core=true equipment_reversible=true");
        }
    }

    private static ViewerPlaytest loadViewerPlaytest() {
        String type = System.getProperty("stepforward.viewerPlaytest");
        if (type == null) {
            return null;
        }
        try {
            return Class.forName(type).asSubclass(ViewerPlaytest.class).getConstructor().newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not start the recipe viewer playtest", exception);
        }
    }

    public interface ViewerPlaytest {
        boolean checkDefaults();

        boolean check(Minecraft game, int stage, int expectedCost, int expectedStrength);
    }

    private void dedicated(Minecraft game, LocalPlayer player) {
        var recipe = STEP.recipe(player.level().getRecipeManager());
        if (recipe == null || recipe.strength() != 50 || recipe.installationKe() != 7) {
            return;
        }
        require(Math.abs(player.maxUpStep() - 1.25F) < 0.001F, "master toggle preserved Step Assist");
        if (stage == 0 && ticks >= 4) {
            if (Boolean.getBoolean("stepforward.jeiTest") && !JeiPlaytest.check(game, 7, 50)) {
                return;
            }
            require(player.level().getBlockState(DEDICATED_BENCH).is(BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH)),
                "dedicated Workbench fixture placed");
            game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit(DEDICATED_BENCH));
            stage = 1;
            ticks = 0;
        } else if (stage == 1 && ticks == 20) {
            require(!(game.screen instanceof WorkbenchScreen), "server allowed the disabled Workbench to open");
            write(game.gameDirectory.toPath().resolve("stepforward-modpack-playtest.stage"), "enable");
            stage = 2;
            ticks = 0;
        } else if (stage == 2) {
            if (game.screen instanceof WorkbenchScreen screen) {
                require(screen.getMenu().installationRecipe(STEP).installationKe() == 7, "server sent custom recipes");
                player.closeContainer();
                finish(game, "dedicated joined_master_disabled=true workbench_locked_then_enabled=true client_recipe=7/50");
            } else if (ticks % 10 == 0) {
                game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit(DEDICATED_BENCH));
            }
        }
    }

    private void checkVanillaRecipes(ServerPlayer player) {
        var recipes = server.getRecipeManager();
        var moduleInput = CraftingInput.of(1, 1, List.of(new ItemStack(Items.POISONOUS_POTATO)));
        var module = recipes.getRecipeFor(RecipeType.CRAFTING, moduleInput, player.level()).orElseThrow();
        var result = module.value().assemble(moduleInput, player.registryAccess());
        require(result.is(BuiltInRegistries.ITEM.get(STEP.itemId())) && result.getCount() == 2, "overridden vanilla recipe");

        var iron = new ItemStack(Items.IRON_INGOT);
        var gold = new ItemStack(Items.GOLD_INGOT);
        var bootsInput = CraftingInput.of(3, 3, List.of(iron, ItemStack.EMPTY, iron, iron, item(StepEquipment.CORE),
            iron, gold, ItemStack.EMPTY, gold));
        var boots = recipes.getRecipeFor(RecipeType.CRAFTING, bootsInput, player.level()).orElseThrow();
        require(boots.value().assemble(bootsInput, player.registryAccess()).is(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)),
            "tag addition supplied a shared recipe ingredient");
    }

    private void checkAssembly(ServerPlayer player, Item ingredient) {
        open(player, station(Feature.ASSEMBLY));
        var assembly = (AssemblyMenu) player.containerMenu;
        assembly.getSlot(1).set(new ItemStack(ingredient));
        assembly.broadcastChanges();
        require(assembly.getSlot(AssemblyMenu.PREVIEW).getItem().is(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX))
            && assembly.clickMenuButton(player, AssemblyMenu.ASSEMBLE)
            && assembly.getSlot(AssemblyMenu.OUTPUT).getItem().is(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX))
            && assembly.getSlot(1).getItem().isEmpty(), "assembly recipe override consumed its replacement ingredient");
        player.closeContainer();
    }

    private ItemStack installAndCalibrate(ServerPlayer player) {
        var energy = ((StepPlayer) player).stepforward$energy();
        energy.restore(25_000);
        open(player, station(Feature.WORKBENCH));
        var bench = (WorkbenchMenu) player.containerMenu;
        bench.getSlot(WorkbenchMenu.BOOTS).set(item(StepEquipment.BOOTS));
        bench.getSlot(WorkbenchMenu.MODULE).set(item(STEP.itemId()));
        require(bench.clickMenuButton(player, WorkbenchMenu.INSTALL), "custom installation accepted");
        require(energy.units() == 18_000 && KineticUpgrade.stepHeightBonus(bench.getSlot(WorkbenchMenu.BOOTS).getItem()) == 50,
            "custom install applied 7 KE and +0.50 blocks");
        bench.getSlot(WorkbenchMenu.MODULE).set(item(IMPACT.itemId()));
        bench.clickMenuButton(player, WorkbenchMenu.INSTALL);
        require(!IMPACT.isInstalled(bench.getSlot(WorkbenchMenu.BOOTS).getItem()) && energy.units() == 18_000
            && bench.getSlot(WorkbenchMenu.MODULE).getItem().is(BuiltInRegistries.ITEM.get(IMPACT.itemId())),
            "disabled recipe preserved the module and KE");
        bench.getSlot(WorkbenchMenu.MODULE).set(item(EFFICIENCY.itemId()));
        require(bench.clickMenuButton(player, WorkbenchMenu.INSTALL) && energy.units() == 15_000
            && EFFICIENCY.installedStrength(bench.getSlot(WorkbenchMenu.BOOTS).getItem()) == 40, "custom efficiency installed");
        ItemStack upgraded = bench.getSlot(WorkbenchMenu.BOOTS).remove(1);
        player.closeContainer();

        open(player, station(Feature.CALIBRATION));
        var calibration = (CalibrationMenu) player.containerMenu;
        calibration.getSlot(CalibrationMenu.BOOTS).set(upgraded);
        require(calibration.maximumBonus() == 50 && !calibration.clickMenuButton(player, 25)
            && calibration.clickMenuButton(player, 20), "calibration limits followed the installed maximum");
        var calibrated = calibration.getSlot(CalibrationMenu.BOOTS).remove(1);
        player.closeContainer();
        return ItemStack.parse(player.registryAccess(), calibrated.save(player.registryAccess())).orElseThrow();
    }

    private void checkReloadAndToggles(ServerPlayer player) {
        var energy = ((StepPlayer) player).stepforward$energy();
        require(STEP.installedStrength(installed) == 50 && KineticUpgrade.stepHeightBonus(installed) == 20
            && EFFICIENCY.installedStrength(installed) == 40, "saved calibrated and efficiency values survived reload");
        require(Math.abs(player.maxUpStep() - 1.70F) < 0.001F, "calibrated boots applied their real attribute");
        energy.restore(30_000);
        require(energy.tryPower(player, 6, false, 1) && energy.units() == 26_400, "installed discount charged 3.6 KE for 6 KE");

        open(player, station(Feature.WORKBENCH));
        var bench = (WorkbenchMenu) player.containerMenu;
        bench.getSlot(WorkbenchMenu.BOOTS).set(item(StepEquipment.BOOTS));
        bench.getSlot(WorkbenchMenu.MODULE).set(item(STEP.itemId()));
        require(bench.clickMenuButton(player, WorkbenchMenu.INSTALL) && energy.units() == 17_400
            && KineticUpgrade.stepHeightBonus(bench.getSlot(WorkbenchMenu.BOOTS).getItem()) == 30,
            "reloaded recipe applied the new cost and strength to a fresh installation");
        player.closeContainer();

        var legacy = item(StepEquipment.BOOTS);
        CustomData.update(DataComponents.CUSTOM_DATA, legacy, data -> {
            data.putInt("stepforward:workbench_upgrades", 7);
            data.putInt("stepforward:step_height_bonus", 15);
        });
        require(STEP.installedStrength(legacy) == 25 && IMPACT.installedStrength(legacy) == 20
            && EFFICIENCY.installedStrength(legacy) == 20 && KineticUpgrade.stepHeightBonus(legacy) == 15,
            "legacy saved modules used their original values");

        for (Station station : STATIONS) {
            open(player, station);
            var oldMenu = player.containerMenu;
            require(oldMenu != player.inventoryMenu && oldMenu.stillValid(player), "enabled station opened " + station.feature());
            technology(station.feature().property() + "=false");
            require(!oldMenu.stillValid(player) && !oldMenu.clickMenuButton(player, 0), "stale menu denied " + station.feature());
            player.closeContainer();
            open(player, station);
            require(player.containerMenu == player.inventoryMenu, "disabled station could not reopen " + station.feature());
            for (Feature feature : Feature.values()) {
                require(StepServer.technologyEnabled(player, feature) == (feature != station.feature()), "toggle isolation " + feature);
            }
            technology("technology.enabled=true");
        }

        var core = item(StepEquipment.CORE);
        CustomData.update(DataComponents.CUSTOM_DATA, core, data -> data.putInt("stepforward_energy_milli", 12_000));
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        technology("core.enabled=false");
        int balance = energy.units();
        require(!player.gameMode.useItem(player, player.level(), core, InteractionHand.MAIN_HAND).consumesAction()
            && energy.units() == balance, "held core toggle denied the transfer");
        technology("technology.enabled=false");
        require(player.getAttributeValue(Attributes.ARMOR) > 0 && Math.abs(player.maxUpStep() - 1.25F) < 0.001F
            && player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == 3.0, "master toggle suppressed kinetic perks but kept basic step");
        require(energy.tryPower(player, 6, false, 1) && energy.units() == balance - 6_000, "disabled equipment charged the full KE cost");
        technology("technology.enabled=true");
        require(Math.abs(player.maxUpStep() - 1.70F) < 0.001F && player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == 3.75,
            "re-enable restored the perks of the same saved boot stack");
    }

    private void open(ServerPlayer player, Station station) {
        player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(station.position(floor)));
    }

    private static BlockHitResult hit(BlockPos position) {
        return new BlockHitResult(Vec3.atCenterOf(position).add(0, 0.5, 0), Direction.UP, position, false);
    }

    private static Station station(Feature feature) {
        return STATIONS.stream().filter(station -> station.feature() == feature).findFirst().orElseThrow();
    }

    private static ItemStack item(ResourceLocation id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    private Path config(String name) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(name);
    }

    private Path packPath() {
        return server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("stepforward-pack-test");
    }

    private void copyPack() {
        Path source = Path.of(System.getProperty("stepforward.modpackFixture"));
        try (var files = Files.walk(source)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Path target = packPath().resolve(source.relativize(file));
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not prepare modpack fixture", exception);
        }
    }

    private CompletableFuture<Void> reloadPack() {
        var repo = server.getPackRepository();
        repo.reload();
        var selected = new ArrayList<>(repo.getSelectedIds());
        if (!selected.contains(PACK)) {
            selected.add(PACK);
        }
        return server.reloadResources(selected);
    }

    private CompletableFuture<Void> reloadScript(Path script) {
        try {
            String current = Files.readString(script);
            require(current.contains("\"installation_ke\": 7") && current.contains("\"strength\": 50"), "staged Workbench script");
            write(script, current.replace("\"installation_ke\": 7", "\"installation_ke\": 9")
                .replace("\"strength\": 50", "\"strength\": 30"));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not update the CraftTweaker fixture", exception);
        }
        return server.reloadResources(server.getPackRepository().getSelectedIds());
    }

    private void technology(String properties) {
        write(config("stepforward-technology.properties"), properties + "\n");
        reloadSettings();
    }

    private void reloadSettings() {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "stepforward reload");
    }

    private static void write(Path target, String content) {
        try {
            Files.writeString(target, content);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write modpack fixture", exception);
        }
    }

    private void finish(Minecraft game, String description) {
        finished = true;
        System.out.println("STEP_FORWARD_TEST PASS modpack_" + description);
        game.stop();
    }

    private static void require(boolean condition, String label) {
        if (!condition) {
            throw new IllegalStateException("Modpack test: " + label);
        }
    }

    private record Station(Feature feature, ResourceLocation block, int x, int z) {
        BlockPos position(int floor) {
            return new BlockPos(x, floor, z);
        }
    }
}
