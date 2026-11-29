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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import top.theillusivec4.curios.api.CuriosApi;

public final class AccessoriesWithCuriosPlaytest implements Runnable {
    private final Minecraft game;
    private final UUID playerId;
    private int ticks;

    public AccessoriesWithCuriosPlaytest(Minecraft game) {
        this.game = game;
        playerId = game.player.getUUID();
        EquippedCorePlaytest.verifySingleKey(game);
        onServer(player -> {
            EquippedCorePlaytest.applySettings(player, EquippedCorePlaytest.Settings.ENABLED);
            EquippedCorePlaytest.energy(player).restore(20_000);
            CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio(EquippedCore.CHARM, 0, core(25_000));
            accessories(player).setItem(0, core(30_000));
        });
    }

    @Override
    public void run() {
        switch (++ticks) {
            case 5, 20 -> EquippedCorePlaytest.pressCoreKey(game, false);
            case 16 -> {
                onServer(player -> {
                    var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
                    var curio = curios.findCurio(EquippedCore.CHARM, 0).orElseThrow().stack();
                    EquippedCorePlaytest.require(EquippedCorePlaytest.energy(player).units() == 30_000
                        && EquippedCorePlaytest.charge(curio) == 15_000
                        && EquippedCorePlaytest.charge(accessories(player).getItem(0)) == 30_000,
                        "one keypress discharged only the Curios Core when both were equipped");
                    player.getInventory().setItem(9, curio);
                    curios.setEquippedCurio(EquippedCore.CHARM, 0, ItemStack.EMPTY);
                });
                System.out.println("STEP_FORWARD_TEST PASS accessories_curios_one_transfer");
            }
            case 31 -> {
                onServer(player -> EquippedCorePlaytest.require(EquippedCorePlaytest.energy(player).units() == 40_000
                    && EquippedCorePlaytest.charge(accessories(player).getItem(0)) == 20_000
                    && EquippedCorePlaytest.charge(player.getInventory().getItem(9)) == 15_000,
                    "the same key reached Accessories after unequipping the Curios Core"));
                System.out.println("STEP_FORWARD_TEST PASS accessories_curios_fallback");
                game.stop();
            }
            default -> { }
        }
    }

    private static net.minecraft.world.SimpleContainer accessories(ServerPlayer player) {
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
