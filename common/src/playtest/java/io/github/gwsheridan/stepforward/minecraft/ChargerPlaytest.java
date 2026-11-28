package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.client.ChargerScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class ChargerPlaytest {
    private static final Component CORE_NAME = Component.literal("Fixture core");
    static final String CHARGE_DATA = "stepforward_energy_milli";

    private final BlockPos charger;
    private Stage stage = Stage.OPEN;
    private int ticks;
    private int captureTicks;

    public ChargerPlaytest(Minecraft game, LocalPlayer player) {
        charger = player.blockPosition().east(2);
        server(game, player, p -> {
            p.serverLevel().setBlockAndUpdate(charger, BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER).defaultBlockState());
            verifyRecipe(p);
            ItemStack core = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
            core.set(DataComponents.CUSTOM_NAME, CORE_NAME);
            CustomData.update(DataComponents.CUSTOM_DATA, core, tag -> {
                tag.putInt(CHARGE_DATA, 4000);
                tag.putString("fixture", "preserved");
            });
            p.getInventory().setItem(9, core);
            energy(p).restore(7432);
        });
    }

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks < 440, "Charger test timed out in " + stage);
        if (stage == Stage.OPEN) {
            if (open(game, player, charger)) {
                stage = Stage.INSERT;
            }
            return;
        }
        if (stage == Stage.CLOSED) {
            if (findCore(player, CORE_NAME) != -1) {
                server(game, player, p -> {
                    require(p.getInventory().countItem(BuiltInRegistries.ITEM.get(StepEquipment.CORE)) == 1
                        && p.getInventory().contains(stack -> units(stack) == ChargerMenu.CAPACITY_UNITS),
                        "Closing the Charger lost or duplicated the charged core");
                });
                System.out.println("STEP_FORWARD_TEST PASS charger_recipe_reserve_capacity_serialization_and_return");
                game.stop();
            }
            return;
        }
        if (!(game.screen instanceof ChargerScreen screen)) {
            return;
        }
        ChargerMenu menu = screen.getMenu();
        switch (stage) {
            case INSERT -> {
                if (isCore(menu.getSlot(1).getItem())) {
                    move(game, player, menu, 1);
                    stage = Stage.PARTIAL;
                }
            }
            case PARTIAL -> {
                if (menu.coreCharge() == 4000 && menu.transferableUnits() == 5432) {
                    click(game, menu);
                    stage = Stage.REACHED_RESERVE;
                }
            }
            case REACHED_RESERVE -> {
                if (menu.coreCharge() == 9432 && menu.transferableUnits() == 0) {
                    click(game, menu);
                    stage = Stage.FUND;
                }
            }
            case FUND -> {
                server(game, player, p -> {
                    ChargerMenu serverMenu = (ChargerMenu) p.containerMenu;
                    require(energy(p).units() == 2000 && serverMenu.coreCharge() == 9432,
                        "A second charge at the reserve altered the budget");
                    require(p.level().getBlockState(charger).getValue(BlockStateProperties.LIT),
                        "Charging did not animate the Charger");
                    energy(p).restore(80_000);
                });
                if (Boolean.getBoolean("stepforward.captureProof")) {
                    game.getToasts().clear();
                    GLFW.glfwSetCursorPos(game.getWindow().getWindow(), 4, 4);
                }
                stage = Stage.FILL;
            }
            case FILL -> {
                if (menu.transferableUnits() == 40_568 && ++captureTicks >= 6) {
                    if (Boolean.getBoolean("stepforward.captureProof")) {
                        Screenshot.grab(game.gameDirectory, "05-kinetic-charger.png", game.getMainRenderTarget(),
                            message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
                    }
                    click(game, menu);
                    stage = Stage.FULL;
                }
            }
            case FULL -> {
                if (menu.coreCharge() == ChargerMenu.CAPACITY_UNITS && menu.transferableUnits() == 0) {
                    click(game, menu);
                    stage = Stage.VERIFY;
                }
            }
            case VERIFY -> {
                server(game, player, p -> {
                    ItemStack charged = p.containerMenu.getSlot(ChargerMenu.CORE).getItem();
                    var decoded = ItemStack.parse(p.registryAccess(), charged.save(p.registryAccess())).orElseThrow();
                    require(energy(p).units() == 39_432 && units(decoded) == ChargerMenu.CAPACITY_UNITS,
                        "A full core was overfilled or charged the player too much");
                    CompoundTag data = decoded.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    require(CORE_NAME.equals(decoded.get(DataComponents.CUSTOM_NAME))
                        && "preserved".equals(data.getString("fixture")), "Charging changed existing item data");
                });
                player.closeContainer();
                stage = Stage.CLOSED;
            }
            default -> throw new IllegalStateException("Unexpected Charger stage " + stage);
        }
    }

    private static void verifyRecipe(ServerPlayer player) {
        var recipe = (CraftingRecipe) player.server.getRecipeManager().byKey(StepEquipment.CHARGER).orElseThrow().value();
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack stone = new ItemStack(Items.POLISHED_DEEPSLATE);
        var input = CraftingInput.of(3, 3, List.of(copper, new ItemStack(Items.REDSTONE_BLOCK), copper,
            stone, new ItemStack(Items.AMETHYST_SHARD), stone, stone, stone, stone));
        require(recipe.matches(input, player.level())
            && recipe.assemble(input, player.registryAccess()).is(BuiltInRegistries.ITEM.get(StepEquipment.CHARGER)),
            "The Charger recipe did not match its ingredients");
    }

    static boolean open(Minecraft game, LocalPlayer player, BlockPos position) {
        if (!player.level().getBlockState(position).is(BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER))) {
            return false;
        }
        game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(position), Direction.WEST, position, false));
        return true;
    }

    static void move(Minecraft game, LocalPlayer player, ChargerMenu menu, int slot) {
        game.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, player);
    }

    static void click(Minecraft game, ChargerMenu menu) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, ChargerMenu.CHARGE);
    }

    static boolean isCore(ItemStack stack) {
        return stack.is(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
    }

    static int findCore(LocalPlayer player, Component name) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (isCore(stack) && name.equals(stack.get(DataComponents.CUSTOM_NAME))) {
                return slot;
            }
        }
        return -1;
    }

    static int units(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(CHARGE_DATA);
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static KineticEnergy energy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$energy();
    }

    private static void server(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        var id = player.getUUID();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(id))).join();
    }

    private enum Stage {
        OPEN, INSERT, PARTIAL, REACHED_RESERVE, FUND, FILL, FULL, VERIFY, CLOSED
    }
}
