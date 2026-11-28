package io.github.gwsheridan.stepforward.minecraft;

import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.click;
import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.isCore;
import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.move;
import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.require;
import static io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest.units;

import io.github.gwsheridan.stepforward.minecraft.client.ChargerScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ChargerMultiplayerPlaytest {
    private static final BlockPos STATION = new BlockPos(2, -59, 4);
    private static final int HOTBAR_FIRST = 28;
    private static final int TRANSFER = 40_321;

    private final String role;
    private final Path signals = Path.of(System.getProperty("stepforward.chargerSignals"));
    private Stage stage;
    private int ticks;

    public ChargerMultiplayerPlaytest(String role) {
        this.role = role;
        stage = role.equals("reload") ? Stage.RESTORED : Stage.PREPARE;
        report("ready");
    }

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks < 4000, role + " timed out in " + stage);
        switch (stage) {
            case PREPARE -> {
                if (find(player, role.equals("sender") ? "shared" : "own") < 0) {
                    return;
                }
                if (role.equals("sender")) {
                    ItemStack seed = player.getOffhandItem();
                    if (!isCore(seed)) {
                        return;
                    }
                    if (units(seed) > 0) {
                        if (ticks % 8 == 0) {
                            game.gameMode.useItem(player, InteractionHand.OFF_HAND);
                        }
                        return;
                    }
                }
                if (ChargerPlaytest.open(game, player, STATION)) {
                    stage = Stage.INSERT;
                }
            }
            case INSERT -> {
                if (game.screen instanceof ChargerScreen screen && isCore(screen.getMenu().getSlot(HOTBAR_FIRST).getItem())) {
                    move(game, player, screen.getMenu(), HOTBAR_FIRST);
                    stage = Stage.SLOT_READY;
                }
            }
            case SLOT_READY -> {
                if (game.screen instanceof ChargerScreen screen && screen.getMenu().getSlot(0).hasItem()) {
                    int expected = role.equals("sender") ? TRANSFER : 0;
                    if (screen.getMenu().transferableUnits() == expected) {
                        require(screen.getMenu().coreCharge() == 0, "The Charger started with charge in the target slot");
                        report("slot_ready");
                        stage = Stage.WAIT_TO_CHARGE;
                    }
                }
            }
            case WAIT_TO_CHARGE -> {
                if (signal("charge") && game.screen instanceof ChargerScreen screen) {
                    click(game, screen.getMenu());
                    stage = Stage.CHECK_MENU;
                }
            }
            case CHECK_MENU -> {
                if (game.screen instanceof ChargerScreen screen) {
                    if (role.equals("receiver")) {
                        require(screen.getMenu().coreCharge() == 0 && screen.getMenu().transferableUnits() == 0,
                            "The receiver could charge with the sender's energy");
                        if (signal("drop")) {
                            player.closeContainer();
                            report("pickup_ready");
                            stage = Stage.PICK_UP;
                        }
                    } else if (screen.getMenu().coreCharge() == TRANSFER && screen.getMenu().transferableUnits() == 0) {
                        click(game, screen.getMenu());
                        report("charged");
                        stage = Stage.WAIT_TO_DROP;
                    }
                }
            }
            case WAIT_TO_DROP -> {
                if (signal("drop")) {
                    require(game.screen instanceof ChargerScreen screen && screen.getMenu().coreCharge() == TRANSFER,
                        "A second charge at the reserve changed the core");
                    player.closeContainer();
                    stage = Stage.DROP;
                }
            }
            case DROP -> {
                int slot = find(player, "shared");
                if (slot >= 0) {
                    require(slot == player.getInventory().selected && units(player.getMainHandItem()) == TRANSFER,
                        "The charged core did not return to the sender with its charge intact");
                    require(player.drop(false), "The sender could not drop the charged core");
                    report("dropped");
                    stage = Stage.DONE;
                }
            }
            case PICK_UP -> {
                int slot = find(player, "shared");
                if (slot >= 0) {
                    require(units(player.getInventory().getItem(slot)) == TRANSFER,
                        "The transferred core lost charge");
                    require(find(player, "own") >= 0 && units(player.getInventory().getItem(find(player, "own"))) == 0,
                        "The receiver's original core changed");
                    report("received");
                    stage = Stage.DONE;
                }
            }
            case RESTORED -> {
                int slot = find(player, "shared");
                if (slot >= 0) {
                    require(slot < 9 && units(player.getInventory().getItem(slot)) == TRANSFER,
                        "The shared core did not retain its charge across a server restart");
                    report("restored");
                    player.getInventory().selected = slot;
                    game.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    stage = Stage.DISCHARGED;
                }
            }
            case DISCHARGED -> {
                if (units(player.getMainHandItem()) == TRANSFER - 10_000) {
                    report("discharged");
                    stage = Stage.DONE;
                }
            }
            case DONE -> {
                if (signal(role.equals("reload") ? "restart-done" : "done")) {
                    game.stop();
                }
            }
        }
    }

    private boolean signal(String name) {
        return Files.exists(signals.resolve(name));
    }

    private void report(String message) {
        System.out.println("CHARGER_TEST " + role + " " + message);
    }

    private static int find(LocalPlayer player, String mark) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (isCore(stack) && mark.equals(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getString("fixture_charger"))) {
                return slot;
            }
        }
        return -1;
    }

    private enum Stage {
        PREPARE, INSERT, SLOT_READY, WAIT_TO_CHARGE, CHECK_MENU, WAIT_TO_DROP, DROP, PICK_UP,
        RESTORED, DISCHARGED, DONE
    }
}
