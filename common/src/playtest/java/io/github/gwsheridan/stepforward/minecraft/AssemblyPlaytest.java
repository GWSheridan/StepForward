package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.client.AssemblyScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class AssemblyPlaytest {
    private final BlockPos table;
    private final BlockPos station;
    private final boolean integrated;
    private Stage stage = Stage.OPEN_TABLE;
    private int age;
    private int ticks;
    private boolean equipped;

    public AssemblyPlaytest(Minecraft game, LocalPlayer player) {
        var server = game.getSingleplayerServer();
        integrated = server != null;
        table = integrated ? new BlockPos(2, -60, -13) : new BlockPos(2, -59, 4);
        station = table.south();
        if (integrated) {
            var id = player.getUUID();
            server.submit(() -> {
                var actor = server.getPlayerList().getPlayer(id);
                actor.connection.teleport(0.5, -60.0, -12.5, 0.0F, 0.0F);
                actor.serverLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                ItemStack[] materials = {
                    new ItemStack(Items.COPPER_INGOT, 4), new ItemStack(Items.GOLD_INGOT),
                    new ItemStack(Items.REDSTONE), new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.OBSIDIAN, 4),
                    new ItemStack(Items.END_ROD, 2), new ItemStack(Items.NETHERITE_INGOT, 2),
                    new ItemStack(Items.ECHO_SHARD), new ItemStack(Items.NETHERITE_SCRAP, 2),
                    new ItemStack(Items.DIAMOND_BLOCK)
                };
                for (int slot = 0; slot < materials.length; slot++) {
                    actor.getInventory().setItem(slot, materials[slot]);
                }
            }).join();
        } else {
            System.out.println("ASSEMBLY_TEST dedicated ready");
        }
    }

    public void tick(Minecraft game, LocalPlayer player) {
        ++ticks;
        require(++age < 580, "Assembly test timed out at " + stage);
        if (game.screen instanceof CraftingScreen screen) {
            craft(game, player, screen.getMenu());
        } else if (game.screen instanceof AssemblyScreen screen) {
            assemble(game, player, screen.getMenu());
        } else if (game.screen == null) {
            moveBetweenStations(game, player);
        }
    }

    private void craft(Minecraft game, LocalPlayer player, AbstractContainerMenu menu) {
        switch (stage) {
            case MODULE_INPUTS -> {
                distribute(game, player, menu, Items.COPPER_INGOT, 2, 8);
                distribute(game, player, menu, Items.GOLD_INGOT, 4);
                distribute(game, player, menu, Items.REDSTONE, 5);
                distribute(game, player, menu, Items.AMETHYST_SHARD, 6);
                next(Stage.GET_MODULE);
            }
            case GET_MODULE -> {
                if (menu.getSlot(0).getItem().is(item(KineticUpgrade.ENERGY_EFFICIENCY.itemId()))) {
                    click(game, player, menu, 0, 0, ClickType.QUICK_MOVE);
                    next(Stage.STATION_INPUTS);
                }
            }
            case STATION_INPUTS -> {
                if (player.getInventory().contains(stack -> stack.is(item(KineticUpgrade.ENERGY_EFFICIENCY.itemId())))
                    && !menu.getSlot(0).hasItem()) {
                    distribute(game, player, menu, Items.OBSIDIAN, 1, 3, 7, 9);
                    distribute(game, player, menu, Items.END_ROD, 2, 8);
                    distribute(game, player, menu, Items.COPPER_INGOT, 4, 6);
                    distribute(game, player, menu, Items.NETHERITE_INGOT, 5);
                    next(Stage.GET_STATION);
                }
            }
            case GET_STATION -> {
                if (menu.getSlot(0).getItem().is(item(StepEquipment.ASSEMBLY))) {
                    click(game, player, menu, 0, 0, ClickType.QUICK_MOVE);
                    player.closeContainer();
                    next(Stage.PLACE_STATION);
                }
            }
            default -> { }
        }
    }

    private void assemble(Minecraft game, LocalPlayer player, AssemblyMenu menu) {
        var preview = menu.getSlot(AssemblyMenu.PREVIEW);
        var output = menu.getSlot(AssemblyMenu.OUTPUT);
        switch (stage) {
            case MATRIX_INPUTS -> {
                putStack(game, player, menu, Items.NETHERITE_SCRAP, 2);
                craftButton(game, menu);
                next(Stage.COMPLETE_MATRIX_INPUTS);
            }
            case COMPLETE_MATRIX_INPUTS -> {
                if (ticks >= 5) {
                    require(!preview.hasItem() && !output.hasItem() && menu.getSlot(2).getItem().getCount() == 2,
                        "The assembly station changed an incomplete recipe");
                    putStack(game, player, menu, Items.ECHO_SHARD, 0);
                    putStack(game, player, menu, item(KineticUpgrade.ENERGY_EFFICIENCY.itemId()), 1);
                    next(Stage.MATRIX_PREVIEW);
                }
            }
            case MATRIX_PREVIEW -> {
                if (preview.getItem().is(item(StepEquipment.MATRIX))) {
                    click(game, player, menu, AssemblyMenu.PREVIEW, 0, ClickType.QUICK_MOVE);
                    click(game, player, menu, AssemblyMenu.PREVIEW, 0, ClickType.PICKUP);
                    next(Stage.ASSEMBLE_MATRIX);
                }
            }
            case ASSEMBLE_MATRIX -> {
                if (ticks >= 5) {
                    require(menu.getCarried().isEmpty() && player.getInventory().countItem(item(StepEquipment.MATRIX)) == 0,
                        "The recipe preview could be taken like a crafted item");
                    craftButton(game, menu);
                    craftButton(game, menu);
                    next(Stage.USE_MATRIX);
                }
            }
            case USE_MATRIX -> {
                if (output.getItem().is(item(StepEquipment.MATRIX))) {
                    require(output.getItem().getCount() == 1 && !menu.getSlot(0).hasItem()
                        && !menu.getSlot(1).hasItem() && menu.getSlot(2).getItem().getCount() == 1,
                        "Assembly consumed the wrong materials or duplicated the matrix");
                    click(game, player, menu, 2, 0, ClickType.QUICK_MOVE);
                    click(game, player, menu, AssemblyMenu.OUTPUT, 0, ClickType.PICKUP);
                    click(game, player, menu, 1, 0, ClickType.PICKUP);
                    putStack(game, player, menu, Items.DIAMOND_BLOCK, 0);
                    putStack(game, player, menu, Items.NETHERITE_INGOT, 2);
                    next(Stage.CHEST_PREVIEW);
                }
            }
            case CHEST_PREVIEW -> {
                if (preview.getItem().is(item(StepEquipment.CHESTPLATE))) {
                    prepareCapture(game);
                    if (ticks >= 9) {
                        capture(game, "09-ascendant-assembly-station.png");
                        craftButton(game, menu);
                        next(Stage.COLLECT_CHEST);
                    }
                }
            }
            case COLLECT_CHEST -> {
                if (output.getItem().is(item(StepEquipment.CHESTPLATE))) {
                    require(output.getItem().getCount() == 1 && !menu.getSlot(0).hasItem()
                        && !menu.getSlot(1).hasItem() && !menu.getSlot(2).hasItem(), "Chestplate assembly did not consume its inputs");
                    player.closeContainer();
                    next(Stage.EQUIP);
                }
            }
            default -> { }
        }
    }

    private void moveBetweenStations(Minecraft game, LocalPlayer player) {
        switch (stage) {
            case OPEN_TABLE -> {
                if (player.getInventory().countItem(Items.COPPER_INGOT) == 4
                    && player.level().getBlockState(table).is(Blocks.CRAFTING_TABLE) && ready(player, table)) {
                    useBlock(game, player, table, Direction.WEST, Vec3.atCenterOf(table));
                    next(Stage.MODULE_INPUTS);
                }
            }
            case PLACE_STATION -> {
                int slot = hotbar(player, item(StepEquipment.ASSEMBLY));
                if (slot >= 0) {
                    player.getInventory().selected = slot;
                    useBlock(game, player, station.below(), Direction.UP, Vec3.atBottomCenterOf(station));
                    next(Stage.OPEN_ASSEMBLY);
                }
            }
            case OPEN_ASSEMBLY -> {
                if (player.level().getBlockState(station).is(BuiltInRegistries.BLOCK.get(StepEquipment.ASSEMBLY))) {
                    require(player.getInventory().countItem(item(StepEquipment.ASSEMBLY)) == 0,
                        "Placing the station did not consume the crafted block item");
                    useBlock(game, player, station, Direction.WEST, Vec3.atCenterOf(station));
                    next(Stage.MATRIX_INPUTS);
                }
            }
            case EQUIP -> {
                int slot = hotbar(player, item(StepEquipment.CHESTPLATE));
                if (slot >= 0) {
                    require(player.getInventory().countItem(item(StepEquipment.CHESTPLATE)) == 1,
                        "Closing the station lost or duplicated the chestplate");
                    player.getInventory().selected = slot;
                    game.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    next(Stage.WEAR);
                }
            }
            case WEAR -> {
                if (player.getItemBySlot(EquipmentSlot.CHEST).is(item(StepEquipment.CHESTPLATE)) && ticks >= 6) {
                    if (!equipped) {
                        equipped = true;
                        System.out.println("ASSEMBLY_TEST chestplate equipped");
                    }
                    double armor = player.getAttributeValue(Attributes.ARMOR);
                    double toughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                    float height = player.maxUpStep();
                    if (Math.abs(armor - 8.0) >= 0.001 || Math.abs(toughness - 2.0) >= 0.001 || Math.abs(height - 1.25) >= 0.001) {
                        require(ticks < 90, "Chestplate attributes did not sync: armor=" + armor + ", toughness=" + toughness
                            + ", step=" + height);
                        return;
                    }
                    if (integrated) {
                        var server = game.getSingleplayerServer();
                        var id = player.getUUID();
                        server.submit(() -> {
                            var actor = server.getPlayerList().getPlayer(id);
                            var energy = ((StepPlayer) actor).stepforward$energy();
                            energy.restore(20_000);
                            require(energy.tryPower(actor, 6, false, 5) && energy.units() == 15_500,
                                "The Ascendant Chestplate did not reduce a 6 KE ability to 4.5 KE");
                        }).join();
                    }
                    if (Boolean.getBoolean("stepforward.captureProof")) {
                        prepareCapture(game);
                        player.setXRot(0.0F);
                        player.setYRot(0.0F);
                        game.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    }
                    next(Stage.DONE);
                }
            }
            case DONE -> {
                if (ticks >= 9) {
                    capture(game, "10-ascendant-chestplate.png");
                    game.options.setCameraType(CameraType.FIRST_PERSON);
                    System.out.println("STEP_FORWARD_TEST PASS ascendant_crafting_equipping_and_first_spawn");
                    game.stop();
                }
            }
            default -> { }
        }
    }

    private void next(Stage next) {
        stage = next;
        ticks = 0;
    }

    private static void distribute(Minecraft game, LocalPlayer player, AbstractContainerMenu menu, Item item, int... cells) {
        int source = findInventorySlot(player, menu, item);
        click(game, player, menu, source, 0, ClickType.PICKUP);
        for (int cell : cells) {
            click(game, player, menu, cell, 1, ClickType.PICKUP);
        }
        if (!menu.getCarried().isEmpty()) {
            click(game, player, menu, source, 0, ClickType.PICKUP);
        }
    }

    private static void putStack(Minecraft game, LocalPlayer player, AbstractContainerMenu menu, Item item, int target) {
        click(game, player, menu, findInventorySlot(player, menu, item), 0, ClickType.PICKUP);
        click(game, player, menu, target, 0, ClickType.PICKUP);
    }

    private static int findInventorySlot(LocalPlayer player, AbstractContainerMenu menu, Item item) {
        return menu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem().is(item))
            .findFirst().orElseThrow(() -> new IllegalStateException("Missing assembly fixture ingredient " + item)).index;
    }

    private static int hotbar(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }

    private static Item item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }

    private static boolean ready(LocalPlayer player, BlockPos pos) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) < 12;
    }

    private static void useBlock(Minecraft game, LocalPlayer player, BlockPos block, Direction direction, Vec3 hit) {
        game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, direction, block, false));
    }

    private static void click(Minecraft game, LocalPlayer player, AbstractContainerMenu menu, int slot, int button, ClickType type) {
        game.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, type, player);
    }

    private static void craftButton(Minecraft game, AssemblyMenu menu) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, AssemblyMenu.ASSEMBLE);
    }

    private static void prepareCapture(Minecraft game) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            game.getToasts().clear();
            GLFW.glfwSetCursorPos(game.getWindow().getWindow(), 4, 4);
        }
    }

    private static void capture(Minecraft game, String file) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            Screenshot.grab(game.gameDirectory, file, game.getMainRenderTarget(),
                message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private enum Stage {
        OPEN_TABLE, MODULE_INPUTS, GET_MODULE, STATION_INPUTS, GET_STATION, PLACE_STATION, OPEN_ASSEMBLY,
        MATRIX_INPUTS, COMPLETE_MATRIX_INPUTS, MATRIX_PREVIEW, ASSEMBLE_MATRIX, USE_MATRIX, CHEST_PREVIEW,
        COLLECT_CHEST, EQUIP, WEAR, DONE
    }
}
