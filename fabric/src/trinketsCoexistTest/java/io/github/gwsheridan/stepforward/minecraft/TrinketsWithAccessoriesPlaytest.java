package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.wispforest.accessories.api.AccessoriesCapability;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class TrinketsWithAccessoriesPlaytest implements Runnable {
    private final Minecraft game;
    private final UUID playerId;
    private int ticks;

    public TrinketsWithAccessoriesPlaytest(Minecraft game) {
        this.game = game;
        playerId = game.player.getUUID();
        EquippedCorePlaytest.verifySingleKey(game);
        onServer(player -> {
            EquippedCorePlaytest.applySettings(player, EquippedCorePlaytest.Settings.ENABLED);
            EquippedCorePlaytest.energy(player).restore(20_000);
            accessories(player).setItem(0, core(25_000));
            TrinketsPlaytest.necklace(player).setItem(0, core(30_000));
        });
    }

    @Override
    public void run() {
        switch (++ticks) {
            case 5, 35 -> EquippedCorePlaytest.pressCoreKey(game, false);
            case 20 -> EquippedCorePlaytest.pressCoreKey(game, true);
            case 22 -> game.options.keyShift.setDown(false);
            case 16 -> {
                onServer(player -> check(player, 30_000, 15_000, 30_000));
                System.out.println("STEP_FORWARD_TEST PASS trinkets_accessories_one_discharge");
            }
            case 31 -> {
                onServer(player -> {
                    check(player, 20_000, 25_000, 30_000);
                    var charm = accessories(player);
                    player.getInventory().setItem(9, charm.getItem(0));
                    charm.setItem(0, ItemStack.EMPTY);
                });
                System.out.println("STEP_FORWARD_TEST PASS trinkets_accessories_one_charge");
            }
            case 46 -> {
                onServer(player -> {
                    check(player, 30_000, 0, 20_000);
                    EquippedCorePlaytest.require(EquippedCorePlaytest.charge(player.getInventory().getItem(9)) == 25_000,
                        "the unequipped Accessories Core kept its charge");
                });
                System.out.println("STEP_FORWARD_TEST PASS trinkets_accessories_fallback");
                game.stop();
            }
            default -> { }
        }
    }

    private static void check(ServerPlayer player, int energy, int charmCharge, int necklaceCharge) {
        EquippedCorePlaytest.require(EquippedCorePlaytest.energy(player).units() == energy
            && EquippedCorePlaytest.charge(accessories(player).getItem(0)) == charmCharge
            && EquippedCorePlaytest.charge(TrinketsPlaytest.necklace(player).getItem(0)) == necklaceCharge,
            "one keypress transferred through exactly one equipped Core");
    }

    private static SimpleContainer accessories(ServerPlayer player) {
        return AccessoriesCapability.getOptionally(player).orElseThrow().getContainers().get(EquippedCore.CHARM).getAccessories();
    }

    private static ItemStack core(int charge) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(EquippedCorePlaytest.CHARGE_DATA, charge));
        return stack;
    }

    private void onServer(Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(playerId))).join();
    }
}
