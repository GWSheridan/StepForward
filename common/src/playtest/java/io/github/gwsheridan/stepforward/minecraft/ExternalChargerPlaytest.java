package io.github.gwsheridan.stepforward.minecraft;

import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.require;

import io.github.gwsheridan.stepforward.minecraft.client.ChargerScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticChargerEntity;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;

public abstract class ExternalChargerPlaytest implements Runnable {
    private final Minecraft game;
    private final UUID playerId;
    private final String world;
    private final BlockPos position;
    private Stage stage = Stage.PREPARE;
    private int stageTicks;

    protected ExternalChargerPlaytest(Minecraft game) {
        this.game = game;
        playerId = game.player.getUUID();
        world = game.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString();
        position = game.player.blockPosition().east(2);
    }

    protected interface Port {
        boolean accepts();
        long stored();
        long capacity();
        int offer(int offered, boolean simulate);
        boolean blocksExtraction();
    }

    protected abstract Port port(ServerLevel level, BlockPos position, Direction side);

    protected void verifyRollback(ServerLevel level, BlockPos position) {}

    @Override
    public final void run() {
        require(++stageTicks < 1200, "External Charger playtest timed out at " + stage);
        switch (stage) {
            case PREPARE -> prepare();
            case REJOIN -> {
                if (joined()) {
                    onServer(player -> {
                        require(saved(player) == 49_500 && port(player.serverLevel(), position, Direction.UP).stored() == 49,
                            "buffer persisted across an actual world reopen and rate change");
                        player.getInventory().setItem(9, core(47_750));
                        player.getInventory().setItem(10, core(0));
                        energy(player).restore(2_000);
                    });
                    pass("buffer_persisted_after_reload");
                    advance(Stage.OPEN);
                }
            }
            case OPEN -> {
                if (ChargerPlaytest.open(game, game.player, position)) {
                    advance(Stage.INSERT_FIRST);
                }
            }
            case INSERT_FIRST, CHARGE_FIRST, CHECK_FIRST, INSERT_SECOND, CHARGE_SECOND, CHECK_SECOND -> useMenu();
            case CLOSE -> {
                if (game.screen == null && coreCount(game.player) == 2) {
                    reopen(Stage.VERIFY);
                }
            }
            case VERIFY -> {
                if (joined()) {
                    onServer(player -> {
                        require(saved(player) == 0 && coreCount(player) == 2 && energy(player).units() == 2_000
                            && player.getInventory().contains(stack -> ChargerPlaytest.units(stack) == 50_000)
                            && player.getInventory().contains(stack -> ChargerPlaytest.units(stack) == 47_250),
                            "saved cores contain exactly the previously transferred energy");
                        var stale = port(player.serverLevel(), position, Direction.UP);
                        player.serverLevel().removeBlock(position, false);
                        require(!stale.accepts() && stale.offer(100, false) == 0, "a removed Charger rejects stale inputs");
                    });
                    pass("charged_cores_and_empty_buffer_persisted");
                    advance(Stage.DONE);
                    game.stop();
                }
            }
            case DONE -> { }
        }
    }

    private void prepare() {
        onServer(player -> {
            var level = player.serverLevel();
            level.setBlockAndUpdate(position, BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER).defaultBlockState());
            var original = level.getBlockEntity(position);
            level.removeBlockEntity(position);
            require(level.getBlockEntity(position) instanceof KineticChargerEntity replacement && replacement != original,
                "an existing Charger block gains its storage when its position is first queried");
            setting(player, "energy", energySettings(true));
            setting(player, "technology", technologySettings(true, true));
            reload(player);
            var north = port(level, position, Direction.NORTH);
            var south = port(level, position, Direction.SOUTH);
            require(!north.accepts() && north.offer(100, false) == 0 && north.blocksExtraction(), "default is input disabled");
            pass("disabled_by_default");

            setting(player, "external-energy", externalSettings(true, 1_500, 10));
            reload(player);
            require(north.accepts() && south.accepts() && north.capacity() == 33 && north.stored() == 0 && north.blocksExtraction(),
                "both faces expose an input-only port");
            verifyRollback(level, position);
            var async = java.util.concurrent.CompletableFuture.supplyAsync(() -> south.offer(1, false)).join();
            require(async == 0 && north.stored() == 0, "off-thread energy offers are rejected");
            require(north.offer(50, true) == 10 && north.stored() == 0, "simulation leaves the buffer and tick budget unchanged");
            require(north.offer(6, false) == 6 && south.offer(20, false) == 4 && north.offer(1, false) == 0
                && saved(player) == 15_000, "same-tick inputs on two sides share one rate limit");
            pass("shared_tick_limit_and_simulation");

            setting(player, "external-energy", externalSettings(true, 1_500, 100));
            reload(player);
            require(south.offer(100, false) == 23 && north.offer(1, false) == 0 && saved(player) == 49_500 && north.blocksExtraction(),
                "the cable is debited only for whole units that fit");
            pass("partial_receipt_conserves_energy");

            setting(player, "external-energy", externalSettings(false, 1_500, 100));
            reload(player);
            require(!north.accepts() && north.offer(1, false) == 0, "reload disables the cached port");
            setting(player, "external-energy", externalSettings(true, 1_500, 100));
            setting(player, "technology", technologySettings(true, false));
            reload(player);
            require(!north.accepts(), "Core toggle gates external charging");
            setting(player, "technology", technologySettings(false, true));
            reload(player);
            require(!north.accepts(), "Charger toggle gates external charging");
            setting(player, "technology", technologySettings(true, true));
            setting(player, "energy", energySettings(false));
            reload(player);
            require(!north.accepts(), "KE toggle gates external charging");
            setting(player, "energy", energySettings(true));
            setting(player, "external-energy", externalSettings(true, 1_000, 100));
            reload(player);
            require(north.accepts() && saved(player) == 49_500, "reconfiguring preserves credited KE");
            pass("server_settings_and_rate_change");
        });
        reopen(Stage.REJOIN);
    }

    private void useMenu() {
        if (!(game.screen instanceof ChargerScreen screen)) {
            return;
        }
        var menu = screen.getMenu();
        switch (stage) {
            case INSERT_FIRST -> insert(menu, 1, Stage.CHARGE_FIRST);
            case CHARGE_FIRST -> {
                if (menu.coreCharge() == 47_750 && menu.externalTransferableUnits() == 2_250 && press(screen)) {
                    advance(Stage.CHECK_FIRST);
                }
            }
            case CHECK_FIRST -> {
                if (menu.coreCharge() == 50_000 && menu.externalTransferableUnits() == 0) {
                    onServer(player -> require(saved(player) == 47_250 && energy(player).units() == 2_000,
                        "charging debits the buffer by exactly the Core's available space"));
                    game.gameMode.handleInventoryButtonClick(menu.containerId, ChargerMenu.EXTERNAL_CHARGE);
                    ChargerPlaytest.move(game, game.player, menu, ChargerMenu.CORE);
                    pass("partial_core_charge_preserves_reserve");
                    advance(Stage.INSERT_SECOND);
                }
            }
            case INSERT_SECOND -> insert(menu, 2, Stage.CHARGE_SECOND);
            case CHARGE_SECOND -> {
                if (menu.getSlot(ChargerMenu.CORE).hasItem() && menu.externalTransferableUnits() == 47_250 && press(screen)) {
                    advance(Stage.CHECK_SECOND);
                }
            }
            case CHECK_SECOND -> {
                if (menu.coreCharge() == 47_250 && menu.externalTransferableUnits() == 0) {
                    onServer(player -> require(saved(player) == 0 && energy(player).units() == 2_000,
                        "the next Core receives the remainder without spending player KE"));
                    game.gameMode.handleInventoryButtonClick(menu.containerId, ChargerMenu.EXTERNAL_CHARGE);
                    game.player.closeContainer();
                    pass("remaining_transfer_and_empty_input");
                    advance(Stage.CLOSE);
                }
            }
            default -> throw new IllegalStateException("Unexpected external Charger stage " + stage);
        }
    }

    private void insert(ChargerMenu menu, int slot, Stage next) {
        if (!menu.getSlot(ChargerMenu.CORE).hasItem() && ChargerPlaytest.isCore(menu.getSlot(slot).getItem())) {
            ChargerPlaytest.move(game, game.player, menu, slot);
            advance(next);
        }
    }

    private static boolean press(ChargerScreen screen) {
        var button = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(candidate -> candidate.getMessage().equals(Component.translatable("charger.stepforward.external")))
            .findFirst().orElseThrow();
        if (button.visible && button.active) {
            button.onPress();
            return true;
        }
        return false;
    }

    private int saved(ServerPlayer player) {
        return ((KineticChargerEntity) player.serverLevel().getBlockEntity(position)).externalSnapshot().units();
    }

    private static ItemStack core(int units) {
        var item = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
        CustomData.update(DataComponents.CUSTOM_DATA, item, tag -> tag.putInt(ChargerPlaytest.CHARGE_DATA, units));
        return item;
    }

    private static int coreCount(net.minecraft.world.entity.player.Player player) {
        return player.getInventory().countItem(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
    }

    private static KineticEnergy energy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$energy();
    }

    private static String externalSettings(boolean enabled, int rate, int limit) {
        return "enabled=" + enabled + "\nmilli-ke-per-unit=" + rate + "\ninput-per-tick=" + limit + "\n";
    }

    private static String technologySettings(boolean charger, boolean core) {
        return "technology.enabled=true\ncharger.enabled=" + charger + "\ncore.enabled=" + core + "\n";
    }

    private static String energySettings(boolean enabled) {
        return "enabled=" + enabled + "\nemergency-reserve=2\ncapacity=100\nenergy-per-block=0\n";
    }

    private static void setting(ServerPlayer player, String file, String value) {
        try {
            Files.writeString(player.server.getWorldPath(LevelResource.ROOT)
                .resolve("serverconfig/stepforward-" + file + ".properties"), value);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write the external Charger playtest policy", exception);
        }
    }

    private static void reload(ServerPlayer player) {
        player.server.getCommands().performPrefixedCommand(player.server.createCommandSourceStack(), "stepforward reload");
    }

    private boolean joined() {
        return game.player != null && game.getSingleplayerServer() != null && game.screen == null;
    }

    private void reopen(Stage next) {
        advance(next);
        game.level.disconnect();
        game.disconnect();
        game.createWorldOpenFlows().openWorld(world, () -> { throw new IllegalStateException("Could not reopen " + world); });
    }

    private void onServer(Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(playerId))).join();
    }

    private void advance(Stage next) {
        stage = next;
        stageTicks = 0;
    }

    private static void pass(String test) {
        System.out.println("STEP_FORWARD_TEST PASS external_charger_" + test);
    }

    private enum Stage { PREPARE, REJOIN, OPEN, INSERT_FIRST, CHARGE_FIRST, CHECK_FIRST, INSERT_SECOND,
        CHARGE_SECOND, CHECK_SECOND, CLOSE, VERIFY, DONE }
}
