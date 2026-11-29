package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;
import org.lwjgl.glfw.GLFW;

public abstract class EquippedCorePlaytest implements Runnable {
    static final String CHARGE_DATA = "stepforward_energy_milli";
    private static final Component CORE_NAME = Component.literal("Equipped Core fixture");
    private static final List<Transfer> TRANSFERS = List.of(
        new Transfer("charge", true, Settings.ENABLED, 7432, 2000, 9432),
        new Transfer("reserve", true, Settings.ENABLED, 2000, 2000, 9432),
        new Transfer("player_capacity", false, Settings.ENABLED, 98_000, 100_000, 7432),
        new Transfer("discharge", false, Settings.ENABLED, 20_000, 27_432, 0),
        new Transfer("transfer_limit", true, Settings.ENABLED, 27_432, 17_432, 10_000),
        new Transfer("core_toggle", false, Settings.CORE_OFF, 17_432, 17_432, 10_000),
        new Transfer("technology_toggle", true, Settings.TECHNOLOGY_OFF, 17_432, 17_432, 10_000),
        new Transfer("energy_toggle", false, Settings.ENERGY_OFF, 17_432, 17_432, 10_000),
        new Transfer("reenabled", true, Settings.ENABLED, 17_432, 7432, 20_000)
    );

    private final Minecraft game;
    private final String integration;
    private final String slotName;
    private final String world;
    private final java.util.UUID playerId;
    private Stage stage = Stage.PREPARE;
    private Settings settings = Settings.ENABLED;
    private int stageTicks;
    private int transferIndex;

    protected EquippedCorePlaytest(Minecraft game, String integration, String slotName) {
        this.game = game;
        this.integration = integration;
        this.slotName = slotName;
        playerId = game.player.getUUID();
        world = game.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString();
    }

    protected abstract void validateSlot(ServerPlayer player, ItemStack core);

    protected abstract ItemStack equipped(Player player);

    protected abstract boolean isEquipmentMenu(AbstractContainerMenu menu);

    protected abstract void openEquipment(Minecraft game);

    private void prepare() {
        verifySingleKey(game);
        onServer(player -> {
            applySettings(player, settings);
            var core = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
            core.set(DataComponents.CUSTOM_NAME, CORE_NAME);
            CustomData.update(DataComponents.CUSTOM_DATA, core, tag -> {
                tag.putInt(CHARGE_DATA, 4000);
                tag.putString("fixture", "preserved");
            });
            validateSlot(player, core);
            player.getInventory().setItem(9, core);
        });
        openEquipment(game);
        advanceTo(Stage.OPEN);
    }

    @Override
    public void run() {
        require(++stageTicks < 1200, "timed out at " + stage + " for " + integration + " transfer " + transferIndex);
        switch (stage) {
            case PREPARE -> prepare();
            case OPEN -> equip();
            case EQUIP -> {
                if (isFixture(equipped(game.player))) {
                    onServer(player -> require(charge(equipped(player)) == 4000 && inventoryCore(player).isEmpty(),
                        "equip moved the original stack out of inventory"));
                    game.player.closeContainer();
                    pass("equip_in_" + slotName);
                    advanceTo(Stage.TRANSFER);
                }
            }
            case TRANSFER -> startTransfer();
            case CHECK_TRANSFER -> checkTransfer();
            case REJOIN -> checkSavedWorld();
            case OPEN_TO_UNEQUIP -> unequip();
            case UNEQUIP -> {
                if (equipped(game.player).isEmpty() && isFixture(inventoryCore(game.player))) {
                    onServer(this::checkUnequippedCore);
                    game.player.closeContainer();
                    advanceTo(Stage.EMPTY_SLOT);
                }
            }
            case EMPTY_SLOT -> {
                if (game.screen == null) {
                    pressCoreKey(game, true);
                    advanceTo(Stage.CHECK_EMPTY_SLOT);
                }
            }
            case CHECK_EMPTY_SLOT -> {
                if (stageTicks >= 10) {
                    onServer(this::checkUnequippedCore);
                    pass("unequip_and_empty_slot");
                    advanceTo(Stage.DONE);
                    game.stop();
                }
            }
            case DONE -> { }
        }
    }

    private void equip() {
        var menu = game.player.containerMenu;
        if (isEquipmentMenu(menu)) {
            var slot = menu.slots.stream().filter(entry -> entry.container == game.player.getInventory() && isFixture(entry.getItem()))
                .findFirst().orElse(null);
            if (slot != null) {
                quickMove(menu, slot);
                advanceTo(Stage.EQUIP);
            }
        }
    }

    private void startTransfer() {
        if (game.screen != null) {
            return;
        }
        var transfer = TRANSFERS.get(transferIndex);
        onServer(player -> {
            if (settings != transfer.settings()) {
                applySettings(player, transfer.settings());
            }
            energy(player).restore(transfer.before());
        });
        settings = transfer.settings();
        pressCoreKey(game, transfer.charge());
        advanceTo(Stage.CHECK_TRANSFER);
    }

    private void checkTransfer() {
        var expected = TRANSFERS.get(transferIndex);
        if (stageTicks == 2) {
            game.options.keyShift.setDown(false);
        }
        if (stageTicks < 10 || charge(equipped(game.player)) != expected.stored()) {
            return;
        }
        onServer(player -> {
            require(energy(player).units() == expected.after() && charge(equipped(player)) == expected.stored(),
                "server energy and core charge for " + expected.name());
            require(inventoryCore(player).isEmpty(), "a transfer did not duplicate the equipped Core");
        });
        pass(expected.name() + " core=" + expected.stored() + " player=" + expected.after());
        if (++transferIndex < TRANSFERS.size()) {
            advanceTo(Stage.TRANSFER);
            return;
        }
        advanceTo(Stage.REJOIN);
        game.level.disconnect();
        game.disconnect();
        game.createWorldOpenFlows().openWorld(world, () -> { throw new IllegalStateException("Could not reopen " + world); });
    }

    private void checkSavedWorld() {
        if (game.player == null || game.getSingleplayerServer() == null || !isFixture(equipped(game.player))) {
            return;
        }
        require(game.player.getUUID().equals(playerId) && charge(equipped(game.player)) == 20_000, "equipped charge resynced on relog");
        onServer(player -> {
            require(energy(player).units() == 7432 && inventoryCore(player).isEmpty(), "saved player energy and equipped slot persisted");
            checkSavedCore(equipped(player));
        });
        pass("saved_charge_after_relog core=20000 player=7432");
        openEquipment(game);
        advanceTo(Stage.OPEN_TO_UNEQUIP);
    }

    private void unequip() {
        var menu = game.player.containerMenu;
        if (isEquipmentMenu(menu)) {
            var slot = menu.slots.stream().filter(entry -> entry.container != game.player.getInventory() && isFixture(entry.getItem()))
                .findFirst().orElse(null);
            if (slot != null) {
                quickMove(menu, slot);
                advanceTo(Stage.UNEQUIP);
            }
        }
    }

    private void checkUnequippedCore(ServerPlayer player) {
        require(equipped(player).isEmpty() && energy(player).units() == 7432 && player.getInventory().countItem(
            BuiltInRegistries.ITEM.get(StepEquipment.CORE)) == 1, "unequipped Core was returned exactly once");
        checkSavedCore(inventoryCore(player));
    }

    static void verifySingleKey(Minecraft game) {
        require(Arrays.stream(game.options.keyMappings).filter(key -> key.getName().equals("key.stepforward.curios_core")).count() == 1,
            "one equipped Core binding was registered");
    }

    static void pressCoreKey(Minecraft game, boolean charge) {
        game.options.keyShift.setDown(charge);
        KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V));
    }

    private static void checkSavedCore(ItemStack core) {
        require(isFixture(core) && charge(core) == 20_000 && "preserved".equals(
            core.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("fixture")),
            "charge, display name, and custom data persisted on the original Core");
    }

    static void applySettings(ServerPlayer player, Settings settings) {
        var directory = player.server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
        try {
            Files.writeString(directory.resolve("stepforward-technology.properties"), "technology.enabled="
                + (settings != Settings.TECHNOLOGY_OFF) + "\ncore.enabled=" + (settings != Settings.CORE_OFF) + "\n");
            Files.writeString(directory.resolve("stepforward-energy.properties"), "enabled=" + (settings != Settings.ENERGY_OFF)
                + "\ncapacity=100\nenergy-per-block=0\nemergency-reserve=2\n");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not configure the equipped Core playtest", exception);
        }
        player.server.getCommands().performPrefixedCommand(player.server.createCommandSourceStack(), "stepforward reload");
    }

    private static ItemStack inventoryCore(Player player) {
        return player.getInventory().items.stream().filter(EquippedCorePlaytest::isFixture).findFirst().orElse(ItemStack.EMPTY);
    }

    private static boolean isFixture(ItemStack stack) {
        return stack.is(BuiltInRegistries.ITEM.get(StepEquipment.CORE)) && CORE_NAME.equals(stack.get(DataComponents.CUSTOM_NAME));
    }

    static int charge(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(CHARGE_DATA);
    }

    static KineticEnergy energy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$energy();
    }

    private void quickMove(AbstractContainerMenu menu, Slot slot) {
        game.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.QUICK_MOVE, game.player);
    }

    private void onServer(Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(playerId))).join();
    }

    private void advanceTo(Stage next) {
        stage = next;
        stageTicks = 0;
    }

    protected static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException("Equipped Core playtest: " + message);
        }
    }

    private void pass(String result) {
        System.out.println("STEP_FORWARD_TEST PASS " + integration + "_" + result);
    }

    private record Transfer(String name, boolean charge, Settings settings, int before, int after, int stored) {}

    enum Settings { ENABLED, CORE_OFF, TECHNOLOGY_OFF, ENERGY_OFF }

    private enum Stage { PREPARE, OPEN, EQUIP, TRANSFER, CHECK_TRANSFER, REJOIN, OPEN_TO_UNEQUIP, UNEQUIP, EMPTY_SLOT, CHECK_EMPTY_SLOT, DONE }
}
