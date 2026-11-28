package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.client.AnalyserScreen;
import io.github.gwsheridan.stepforward.minecraft.client.CalibrationScreen;
import io.github.gwsheridan.stepforward.minecraft.client.WorkbenchScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.AnalyserMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.CalibrationMenu;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class CalibrationPlaytest {
    private static final int MAX = KineticUpgrade.MAX_STEP_HEIGHT_BONUS;
    private static final int TUNED = 15;
    private static final Component LABEL = Component.literal("Fixture boots A");
    private static final ResourceLocation LUCK = ResourceLocation.fromNamespaceAndPath("fixture", "boot_luck");
    private static final ResourceLocation STEP = ResourceLocation.fromNamespaceAndPath("stepforward", "workbench/step_height");

    private final boolean integrated;
    private final BlockPos workbench;
    private final BlockPos calibration;
    private final BlockPos analyser;
    private Stage stage = Stage.OPEN_PLAIN;
    private int age;
    private int ticks;
    private int pair;
    private int hotbar;

    public CalibrationPlaytest(Minecraft game, LocalPlayer player) {
        integrated = game.getSingleplayerServer() != null;
        calibration = integrated ? new BlockPos(2, -60, -13) : new BlockPos(2, -59, 4);
        workbench = calibration.north();
        analyser = calibration.south();
        if (integrated) {
            server(game, player, p -> {
                verifyRecipe(p);
                p.connection.teleport(0.5, -60.0, -12.5, 0.0F, 0.0F);
                place(p, workbench, StepEquipment.WORKBENCH);
                place(p, calibration, StepEquipment.CALIBRATION);
                place(p, analyser, StepEquipment.ANALYSER);
                var item = BuiltInRegistries.ITEM.get(StepEquipment.BOOTS);
                var a = new ItemStack(item);
                a.set(DataComponents.CUSTOM_NAME, LABEL);
                a.setDamageValue(12);
                CustomData.update(DataComponents.CUSTOM_DATA, a, tag -> tag.putString("fixture", "preserved"));
                a.set(DataComponents.ATTRIBUTE_MODIFIERS, item.getDefaultAttributeModifiers().withModifierAdded(
                    Attributes.LUCK, new AttributeModifier(LUCK, 0.25, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.FEET));
                p.getInventory().setItem(0, a);
                p.getInventory().setItem(1, new ItemStack(item));
                p.getInventory().setItem(2, new ItemStack(BuiltInRegistries.ITEM.get(KineticUpgrade.STEP_HEIGHT.itemId()), 2));
            });
        } else {
            System.out.println("CALIBRATION_TEST dedicated ready");
        }
    }

    public void tick(Minecraft game, LocalPlayer player) {
        ++ticks;
        require(++age < 920, "Calibration test timed out at " + stage + " pair " + pair);
        if (stage == Stage.OPEN_PLAIN && KineticUpgrade.supports(player.getInventory().getItem(0))
            && open(game, player, calibration, StepEquipment.CALIBRATION)) {
            next(Stage.INSERT_PLAIN);
        } else if (game.screen instanceof CalibrationScreen screen) {
            calibration(game, player, screen.getMenu());
        } else if (game.screen instanceof WorkbenchScreen screen) {
            workbench(game, player, screen.getMenu());
        } else if (game.screen instanceof AnalyserScreen screen) {
            analyser(game, player, screen.getMenu());
        } else if (game.screen == null) {
            afterClose(game, player);
        }
    }

    private void calibration(Minecraft game, LocalPlayer player, CalibrationMenu menu) {
        switch (stage) {
            case INSERT_PLAIN -> {
                slot(game, player, menu, CalibrationMenu.BOOTS, 0, ClickType.SWAP);
                next(Stage.REJECT_PLAIN);
            }
            case REJECT_PLAIN -> {
                if (menu.getSlot(CalibrationMenu.BOOTS).hasItem()) {
                    button(game, menu, TUNED);
                    next(Stage.TAKE_PLAIN);
                }
            }
            case TAKE_PLAIN -> {
                if (ticks >= 5) {
                    require(menu.stepHeightBonus() == -1, "The Calibration Station calibrated boots without a module");
                    slot(game, player, menu, CalibrationMenu.BOOTS, 0, ClickType.SWAP);
                    player.closeContainer();
                    next(Stage.OPEN_WORKBENCH);
                }
            }
            case INSERT_UPGRADED -> {
                slot(game, player, menu, CalibrationMenu.BOOTS, 0, ClickType.SWAP);
                next(Stage.ZERO);
            }
            case ZERO -> {
                if (menu.stepHeightBonus() == MAX) {
                    button(game, menu, 0);
                    next(Stage.REJECT_OUT_OF_RANGE);
                }
            }
            case REJECT_OUT_OF_RANGE -> {
                if (menu.stepHeightBonus() == 0) {
                    button(game, menu, 26);
                    button(game, menu, 3);
                    next(Stage.SAVE);
                }
            }
            case SAVE -> {
                if (ticks >= 5) {
                    require(menu.stepHeightBonus() == 0, "An invalid value changed the saved zero bonus");
                    button(game, menu, TUNED);
                    next(Stage.VERIFY_SAVED);
                }
            }
            case VERIFY_SAVED -> {
                if (menu.stepHeightBonus() == TUNED) {
                    if (ticks < 8) {
                        prepareCapture(game);
                    }
                    if (ticks >= 8) {
                        if (integrated) {
                            server(game, player, CalibrationPlaytest::verifyRoundTrip);
                        }
                        capture(game, "07-kinetic-calibration-station.png");
                        player.closeContainer();
                        next(Stage.EQUIP);
                    }
                }
            }
            default -> { }
        }
    }

    private void workbench(Minecraft game, LocalPlayer player, WorkbenchMenu menu) {
        switch (stage) {
            case LOAD_MODULES -> {
                slot(game, player, menu, 32, 0, ClickType.QUICK_MOVE);
                next(Stage.LOAD_BOOTS);
            }
            case LOAD_BOOTS -> {
                if (KineticUpgrade.fromModule(menu.getSlot(WorkbenchMenu.MODULE).getItem()) == KineticUpgrade.STEP_HEIGHT) {
                    slot(game, player, menu, WorkbenchMenu.BOOTS, pair, ClickType.SWAP);
                    next(Stage.INSTALL);
                }
            }
            case INSTALL -> {
                if (menu.getSlot(WorkbenchMenu.BOOTS).hasItem()) {
                    button(game, menu, WorkbenchMenu.INSTALL);
                    next(Stage.TAKE_UPGRADED);
                }
            }
            case TAKE_UPGRADED -> {
                if (KineticUpgrade.stepHeightBonus(menu.getSlot(WorkbenchMenu.BOOTS).getItem()) == MAX) {
                    slot(game, player, menu, WorkbenchMenu.BOOTS, pair, ClickType.SWAP);
                    if (++pair == 2) {
                        player.closeContainer();
                        pair = 0;
                        next(Stage.OPEN_CALIBRATION);
                    } else {
                        next(Stage.LOAD_BOOTS);
                    }
                }
            }
            case INSERT_REMOVE -> {
                slot(game, player, menu, WorkbenchMenu.BOOTS, hotbar, ClickType.SWAP);
                next(Stage.REMOVE);
            }
            case REMOVE -> {
                if (KineticUpgrade.stepHeightBonus(menu.getSlot(WorkbenchMenu.BOOTS).getItem()) == TUNED) {
                    button(game, menu, WorkbenchMenu.FIRST_REMOVE + KineticUpgrade.STEP_HEIGHT.ordinal());
                    next(Stage.RECOVER_MODULE);
                }
            }
            case RECOVER_MODULE -> {
                if (KineticUpgrade.fromModule(menu.getSlot(WorkbenchMenu.RETURNED).getItem()) == KineticUpgrade.STEP_HEIGHT) {
                    ItemStack boots = menu.getSlot(WorkbenchMenu.BOOTS).getItem();
                    require(KineticUpgrade.stepHeightBonus(boots) == -1
                        && !boots.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains("stepforward:step_height_bonus"),
                        "Removing the module left its calibration on the boots");
                    slot(game, player, menu, WorkbenchMenu.RETURNED, 0, ClickType.PICKUP);
                    slot(game, player, menu, WorkbenchMenu.MODULE, 0, ClickType.PICKUP);
                    next(Stage.REINSTALL);
                }
            }
            case REINSTALL -> {
                if (KineticUpgrade.fromModule(menu.getSlot(WorkbenchMenu.MODULE).getItem()) == KineticUpgrade.STEP_HEIGHT) {
                    button(game, menu, WorkbenchMenu.INSTALL);
                    next(Stage.CHECK_RESET);
                }
            }
            case CHECK_RESET -> {
                if (KineticUpgrade.stepHeightBonus(menu.getSlot(WorkbenchMenu.BOOTS).getItem()) == MAX) {
                    player.closeContainer();
                    next(Stage.DONE);
                }
            }
            default -> { }
        }
    }

    private void analyser(Minecraft game, LocalPlayer player, AnalyserMenu menu) {
        double expected = pair == 0 ? 1.65 : 1.75;
        if (stage == Stage.START_SAMPLE && ticks >= 5) {
            if (pair == 0) {
                require(menu.reading().stepHeight() == expected, "Calibration did not change the Analyser preview");
            }
            button(game, menu, AnalyserMenu.START);
            next(Stage.WAIT_SAMPLE);
        } else if (stage == Stage.CHECK_REPORT && menu.status() == AnalyserMenu.Status.COMPLETE) {
            require(menu.reading().stepHeight() == expected, "Sample for pair " + pair + " reads " + menu.reading());
            if (pair == 0 && ticks < 8) {
                prepareCapture(game);
                return;
            }
            if (pair == 0) {
                capture(game, "08-calibrated-analyser.png");
            }
            System.out.println("STEP_FORWARD_TEST PASS calibration_analyser pair=" + pair + " height=" + expected);
            player.closeContainer();
            next(++pair == 1 ? Stage.EQUIP : Stage.OPEN_REMOVE);
        }
    }

    private void afterClose(Minecraft game, LocalPlayer player) {
        switch (stage) {
            case OPEN_WORKBENCH -> {
                if (open(game, player, workbench, StepEquipment.WORKBENCH)) {
                    next(Stage.LOAD_MODULES);
                }
            }
            case OPEN_CALIBRATION -> {
                if (findBonus(player, MAX) >= 0 && open(game, player, calibration, StepEquipment.CALIBRATION)) {
                    next(Stage.INSERT_UPGRADED);
                }
            }
            case EQUIP -> {
                int value = pair == 0 ? TUNED : MAX;
                int index = findBonus(player, value);
                if (index >= 0) {
                    player.getInventory().selected = index;
                    game.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    next(Stage.OPEN_ANALYSER);
                }
            }
            case OPEN_ANALYSER -> {
                int bonus = pair == 0 ? TUNED : MAX;
                double expected = pair == 0 ? 1.65 : 1.75;
                if (KineticUpgrade.stepHeightBonus(player.getItemBySlot(EquipmentSlot.FEET)) == bonus
                    && Math.abs(player.maxUpStep() - expected) < 0.001
                    && open(game, player, analyser, StepEquipment.ANALYSER)) {
                    next(Stage.START_SAMPLE);
                }
            }
            case WAIT_SAMPLE -> {
                if (ticks >= 73 && open(game, player, analyser, StepEquipment.ANALYSER)) {
                    next(Stage.CHECK_REPORT);
                }
            }
            case OPEN_REMOVE -> {
                hotbar = findBonus(player, TUNED);
                if (hotbar >= 0 && open(game, player, workbench, StepEquipment.WORKBENCH)) {
                    next(Stage.INSERT_REMOVE);
                }
            }
            case DONE -> {
                if (findBonus(player, MAX) >= 0) {
                    System.out.println("STEP_FORWARD_TEST PASS calibration_saved_per_pair_and_reset");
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

    private static boolean open(Minecraft game, LocalPlayer player, BlockPos target, ResourceLocation block) {
        if (player.distanceToSqr(Vec3.atCenterOf(target)) >= 12
            || !player.level().getBlockState(target).is(BuiltInRegistries.BLOCK.get(block))) {
            return false;
        }
        game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(target), Direction.WEST, target, false));
        return true;
    }

    private static int findBonus(LocalPlayer player, int bonus) {
        for (int index = 0; index < 9; index++) {
            if (KineticUpgrade.stepHeightBonus(player.getInventory().getItem(index)) == bonus) {
                return index;
            }
        }
        return -1;
    }

    private static void button(Minecraft game, AbstractContainerMenu menu, int button) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private static void slot(Minecraft game, LocalPlayer player, AbstractContainerMenu menu, int slot, int button, ClickType type) {
        game.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, type, player);
    }

    private static void verifyRoundTrip(ServerPlayer player) {
        var slot = player.containerMenu.getSlot(CalibrationMenu.BOOTS);
        var parsed = ItemStack.parse(player.registryAccess(), slot.getItem().save(player.registryAccess())).orElseThrow();
        var data = parsed.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var modifiers = parsed.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers();
        require(KineticUpgrade.stepHeightBonus(parsed) == TUNED && LABEL.equals(parsed.get(DataComponents.CUSTOM_NAME))
            && parsed.getDamageValue() == 12 && "preserved".equals(data.getString("fixture")), "Saved boot data did not round-trip");
        require(modifiers.stream().anyMatch(entry -> entry.attribute().equals(Attributes.LUCK) && entry.modifier().id().equals(LUCK))
            && modifiers.stream().filter(entry -> entry.modifier().id().equals(STEP)).count() == 1,
            "Calibration removed an unrelated modifier or duplicated the module modifier");
        slot.set(parsed);
    }

    private static void verifyRecipe(ServerPlayer player) {
        var recipe = (CraftingRecipe) player.server.getRecipeManager().byKey(StepEquipment.CALIBRATION).orElseThrow().value();
        var copper = new ItemStack(Items.COPPER_INGOT);
        var stone = new ItemStack(Items.POLISHED_DEEPSLATE);
        var input = CraftingInput.of(3, 3, List.of(copper, new ItemStack(Items.QUARTZ), copper,
            stone, new ItemStack(Items.AMETHYST_SHARD), stone, stone, new ItemStack(Items.COMPARATOR), stone));
        require(recipe.matches(input, player.level())
            && recipe.assemble(input, player.registryAccess()).is(BuiltInRegistries.ITEM.get(StepEquipment.CALIBRATION)),
            "The Calibration Station recipe did not match its ingredients");
    }

    private static void place(ServerPlayer player, BlockPos pos, ResourceLocation block) {
        player.serverLevel().setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(block).defaultBlockState());
    }

    private static void server(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        var id = player.getUUID();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(id))).join();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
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

    private enum Stage {
        OPEN_PLAIN, INSERT_PLAIN, REJECT_PLAIN, TAKE_PLAIN, OPEN_WORKBENCH, LOAD_MODULES, LOAD_BOOTS,
        INSTALL, TAKE_UPGRADED, OPEN_CALIBRATION, INSERT_UPGRADED, ZERO, REJECT_OUT_OF_RANGE, SAVE,
        VERIFY_SAVED, EQUIP, OPEN_ANALYSER, START_SAMPLE, WAIT_SAMPLE, CHECK_REPORT, OPEN_REMOVE, INSERT_REMOVE,
        REMOVE, RECOVER_MODULE, REINSTALL, CHECK_RESET, DONE
    }
}
