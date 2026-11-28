package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.client.WorkbenchScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class WorkbenchPlaytest {
    private static final KineticUpgrade[] UPGRADES = KineticUpgrade.values();
    private static final ResourceLocation EXTRA_ATTRIBUTE = ResourceLocation.fromNamespaceAndPath("fixture", "boots_luck");
    private static final Component MARK = Component.literal("Workbench fixture boots");

    private final boolean disabled = Boolean.getBoolean("stepforward.disableWorkbench");
    private BlockPos position;
    private Stage stage = Stage.OPEN;
    private int ticks;
    private int waitTicks;
    private int installed;
    private int removed;

    public WorkbenchPlaytest(Minecraft game, LocalPlayer player) {
        position = player.blockPosition().east(2);
        server(game, player, serverPlayer -> {
            require(StepServer.configuredSettings(serverPlayer.server).workbenchEnabled() != disabled,
                "Workbench policy did not load");
            serverPlayer.serverLevel().setBlockAndUpdate(position, BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH).defaultBlockState());
            verifyRecipes(serverPlayer);
            if (!disabled) {
                ItemStack boots = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS));
                boots.set(DataComponents.CUSTOM_NAME, MARK);
                boots.setDamageValue(12);
                boots.set(DataComponents.ATTRIBUTE_MODIFIERS, boots.getItem().getDefaultAttributeModifiers().withModifierAdded(
                    Attributes.LUCK, new AttributeModifier(EXTRA_ATTRIBUTE, 0.3, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.FEET));
                serverPlayer.getInventory().setItem(9, boots);
                for (int index = 0; index < UPGRADES.length; index++) {
                    serverPlayer.getInventory().setItem(10 + index,
                        new ItemStack(BuiltInRegistries.ITEM.get(UPGRADES[index].itemId()), index == 0 ? 2 : 1));
                }
                energy(serverPlayer).restore(5000);
            }
        });
    }

    public void tick(Minecraft game, LocalPlayer player) {
        if (++ticks > 400) {
            throw new IllegalStateException("Workbench test stalled at " + stage + " with " + installed
                + " installs and " + removed + " removals");
        }
        if (stage == Stage.OPEN) {
            if (player.level().getBlockState(position).is(BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH))) {
                game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(position), Direction.WEST, position, false));
                stage = Stage.WAIT_FOR_SCREEN;
            }
            return;
        }
        if (stage == Stage.CLOSED) {
            verifyReturns(game, player);
            return;
        }
        if (disabled) {
            require(!(game.screen instanceof WorkbenchScreen), "The disabled Workbench opened");
            if (++waitTicks >= 20) {
                server(game, player, serverPlayer -> require(serverPlayer.containerMenu == serverPlayer.inventoryMenu,
                    "A disabled Workbench menu opened on the server"));
                System.out.println("STEP_FORWARD_TEST PASS disabled_workbench_and_default_step_assist");
                game.stop();
            }
            return;
        }
        if (!(game.screen instanceof WorkbenchScreen screen)) {
            return;
        }
        WorkbenchMenu menu = screen.getMenu();
        ItemStack boots = menu.getSlot(WorkbenchMenu.BOOTS).getItem();
        ItemStack module = menu.getSlot(WorkbenchMenu.MODULE).getItem();
        ItemStack returned = menu.getSlot(WorkbenchMenu.RETURNED).getItem();

        switch (stage) {
            case WAIT_FOR_SCREEN -> {
                move(game, player, menu, 3);
                move(game, player, menu, 4);
                stage = Stage.INPUTS;
            }
            case INPUTS -> {
                if (KineticUpgrade.supports(boots) && module.getCount() == 2 && menu.availableKe() == 3) {
                    click(game, menu, WorkbenchMenu.INSTALL);
                    stage = Stage.INSUFFICIENT;
                }
            }
            case INSUFFICIENT -> {
                if (feedback(menu, "low_energy")) {
                    require(!UPGRADES[0].isInstalled(boots) && module.getCount() == 2, "A failed install changed its inputs");
                    server(game, player, p -> {
                        require(energy(p).units() == 5000, "A failed install took reserved energy");
                        energy(p).restore(20_000);
                    });
                    click(game, menu, WorkbenchMenu.INSTALL);
                    stage = Stage.STEP;
                }
            }
            case STEP -> {
                if (UPGRADES[0].isInstalled(boots) && module.getCount() == 1 && menu.availableKe() == 14) {
                    click(game, menu, WorkbenchMenu.INSTALL);
                    stage = Stage.DUPLICATE;
                }
            }
            case DUPLICATE -> {
                if (feedback(menu, "already_installed")) {
                    require(module.getCount() == 1 && menu.availableKe() == 14, "A duplicate install spent resources");
                    move(game, player, menu, WorkbenchMenu.MODULE);
                    installed = 1;
                    stage = Stage.NEXT_MODULE;
                }
            }
            case NEXT_MODULE -> {
                if (module.isEmpty()) {
                    move(game, player, menu, 4 + installed);
                    stage = Stage.PAY_MODULE;
                }
            }
            case PAY_MODULE -> {
                if (KineticUpgrade.fromModule(module) == UPGRADES[installed]) {
                    click(game, menu, WorkbenchMenu.INSTALL);
                    stage = Stage.WAIT_FOR_INSTALL;
                }
            }
            case WAIT_FOR_INSTALL -> {
                if (UPGRADES[installed].isInstalled(boots) && module.isEmpty()) {
                    if (++installed < UPGRADES.length) {
                        stage = Stage.NEXT_MODULE;
                    } else {
                        server(game, player, p -> verifyInstalled(p, menu.containerId));
                        if (Boolean.getBoolean("stepforward.captureProof")) {
                            game.getToasts().clear();
                            GLFW.glfwSetCursorPos(game.getWindow().getWindow(), 4, 4);
                        }
                        stage = Stage.WEAR;
                        waitTicks = 0;
                    }
                }
            }
            case WEAR -> {
                if (++waitTicks >= 8) {
                    server(game, player, WorkbenchPlaytest::verifyEffects);
                    if (Boolean.getBoolean("stepforward.captureProof")) {
                        Screenshot.grab(game.gameDirectory, "04-kinetic-workbench.png", game.getMainRenderTarget(),
                            message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
                    }
                    click(game, menu, WorkbenchMenu.FIRST_REMOVE);
                    stage = Stage.RETURN_BLOCKED;
                }
            }
            case RETURN_BLOCKED -> {
                if (KineticUpgrade.fromModule(returned) == UPGRADES[0]) {
                    require(!UPGRADES[0].isInstalled(boots), "Step Height remained after removal");
                    click(game, menu, WorkbenchMenu.FIRST_REMOVE + 1);
                    stage = Stage.WAIT_BLOCKED;
                }
            }
            case WAIT_BLOCKED -> {
                if (feedback(menu, "clear_return")) {
                    require(UPGRADES[1].isInstalled(boots), "Removal overwrote a module in the return slot");
                    move(game, player, menu, WorkbenchMenu.RETURNED);
                    removed = 1;
                    stage = Stage.NEXT_REMOVE;
                }
            }
            case NEXT_REMOVE -> {
                if (returned.isEmpty()) {
                    click(game, menu, WorkbenchMenu.FIRST_REMOVE + removed);
                    stage = Stage.WAIT_REMOVE;
                }
            }
            case WAIT_REMOVE -> {
                if (KineticUpgrade.fromModule(returned) == UPGRADES[removed]) {
                    require(!UPGRADES[removed].isInstalled(boots), "A returned module remained installed");
                    if (++removed < UPGRADES.length) {
                        move(game, player, menu, WorkbenchMenu.RETURNED);
                        stage = Stage.NEXT_REMOVE;
                    } else {
                        player.closeContainer();
                        waitTicks = 0;
                        stage = Stage.CLOSED;
                    }
                }
            }
            default -> throw new IllegalStateException("Unexpected Workbench stage " + stage);
        }
    }

    private static void verifyInstalled(ServerPlayer player, int id) {
        require(energy(player).units() == 8000, "The three installations did not charge exactly 12 KE");
        require(player.containerMenu.containerId == id, "Server and client Workbench ids differed");
        var boots = player.containerMenu.getSlot(WorkbenchMenu.BOOTS).getItem();
        var decoded = ItemStack.parse(player.registryAccess(), boots.save(player.registryAccess())).orElseThrow();
        for (KineticUpgrade upgrade : UPGRADES) {
            require(upgrade.isInstalled(decoded), "The installed upgrade did not survive item serialization");
        }
        require(decoded.getDamageValue() == 12 && MARK.equals(decoded.get(DataComponents.CUSTOM_NAME)),
            "Installation changed the existing boot data");
        player.setItemSlot(EquipmentSlot.FEET, decoded);
    }

    private static void verifyEffects(ServerPlayer player) {
        require(Math.abs(player.maxUpStep() - 1.75) < 0.00001, "Step Height did not reach 1.75 blocks");
        require(Math.abs(player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) - 0.8) < 0.00001,
            "Impact Absorption did not reduce the fall damage multiplier");
        require(Math.abs(player.getAttributeValue(Attributes.LUCK) - 0.3) < 0.00001, "A pre-existing attribute was lost");
        require(energy(player).tryPower(player, 6, false, 5) && energy(player).units() == 3200,
            "Energy Efficiency did not discount 6 KE to 4.8 KE");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        System.out.println("STEP_FORWARD_TEST PASS workbench_upgrade_attributes_and_energy_efficiency");
    }

    private void verifyReturns(Minecraft game, LocalPlayer player) {
        if (++waitTicks < 8) {
            return;
        }
        server(game, player, serverPlayer -> {
            require(serverPlayer.containerMenu == serverPlayer.inventoryMenu, "Workbench was not closed on the server");
            for (KineticUpgrade upgrade : UPGRADES) {
                int count = serverPlayer.getInventory().countItem(BuiltInRegistries.ITEM.get(upgrade.itemId()));
                require(count == (upgrade == UPGRADES[0] ? 2 : 1), "A module was duplicated or lost");
            }
            var boots = serverPlayer.getInventory().items.stream().filter(KineticUpgrade::supports).findFirst().orElseThrow();
            for (KineticUpgrade upgrade : UPGRADES) {
                require(!upgrade.isInstalled(boots), "The returned boots kept an upgrade after removal");
            }
            var attributes = boots.get(DataComponents.ATTRIBUTE_MODIFIERS);
            require(attributes.modifiers().stream().anyMatch(entry -> entry.modifier().id().equals(EXTRA_ATTRIBUTE))
                    && attributes.modifiers().stream().noneMatch(entry -> entry.modifier().id().getPath().startsWith("workbench/")),
                "Removing modules did not restore the original attribute set");
            require(boots.getDamageValue() == 12 && MARK.equals(boots.get(DataComponents.CUSTOM_NAME)),
                "Removal changed the boot data");
            require(energy(serverPlayer).units() == 3200, "Module removal unexpectedly changed KE");
        });
        System.out.println("STEP_FORWARD_TEST PASS workbench_recipes_install_remove_and_return");
        game.stop();
    }

    private static void verifyRecipes(ServerPlayer player) {
        var copper = Items.COPPER_INGOT;
        var deepslate = Items.POLISHED_DEEPSLATE;
        recipe(player, StepEquipment.WORKBENCH, copper, Items.CRAFTING_TABLE, copper, deepslate,
            BuiltInRegistries.ITEM.get(StepEquipment.CORE), deepslate, deepslate, deepslate, deepslate);
        Item[] bases = {Items.PISTON, Items.SLIME_BALL, Items.GOLD_INGOT};
        for (int index = 0; index < bases.length; index++) {
            recipe(player, UPGRADES[index].itemId(), Items.AIR, copper, Items.AIR, bases[index], Items.REDSTONE,
                Items.AMETHYST_SHARD, Items.AIR, copper, Items.AIR);
        }
    }

    private static void recipe(ServerPlayer player, ResourceLocation id, Item... ingredients) {
        List<ItemStack> inputs = java.util.Arrays.stream(ingredients).map(ItemStack::new).toList();
        var recipe = player.server.getRecipeManager().byKey(id).orElseThrow().value();
        var grid = CraftingInput.of(3, 3, inputs);
        require(recipe instanceof CraftingRecipe craft && craft.matches(grid, player.level())
                && craft.assemble(grid, player.registryAccess()).is(BuiltInRegistries.ITEM.get(id)),
            "The crafting grid did not produce " + id);
    }

    private static KineticEnergy energy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$energy();
    }

    private static void server(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> action) {
        var server = game.getSingleplayerServer();
        var id = player.getUUID();
        server.submit(() -> action.accept(server.getPlayerList().getPlayer(id))).join();
    }

    private static boolean feedback(WorkbenchMenu menu, String id) {
        return menu.feedback().getContents() instanceof TranslatableContents key
            && key.getKey().equals("workbench.stepforward.feedback." + id);
    }

    private static void click(Minecraft game, WorkbenchMenu menu, int action) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private static void move(Minecraft game, LocalPlayer player, WorkbenchMenu menu, int slot) {
        game.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, player);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private enum Stage {
        OPEN, WAIT_FOR_SCREEN, INPUTS, INSUFFICIENT, STEP, DUPLICATE, NEXT_MODULE, PAY_MODULE, WAIT_FOR_INSTALL,
        WEAR, RETURN_BLOCKED, WAIT_BLOCKED, NEXT_REMOVE, WAIT_REMOVE, CLOSED
    }
}
