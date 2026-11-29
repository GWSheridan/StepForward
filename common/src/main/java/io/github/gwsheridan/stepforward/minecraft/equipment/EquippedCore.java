package io.github.gwsheridan.stepforward.minecraft.equipment;

import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class EquippedCore {
    public static final String CHARM = "charm";

    private EquippedCore() {}

    public static boolean isCore(ItemStack stack) {
        return stack.getCount() == 1 && stack.getItem() instanceof KineticCoreItem;
    }

    public static void use(ServerPlayer player, boolean charge, Function<ServerPlayer, Slot> findSlot) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        var slot = findSlot.apply(player);
        if (slot == null) {
            player.displayClientMessage(Component.translatable("item.stepforward.kinetic_core.curios_missing"), true);
            return;
        }
        var core = (KineticCoreItem) slot.stack().getItem();
        if (!player.getCooldowns().isOnCooldown(core)) {
            var updated = slot.stack().copy();
            if (core.transfer(player, updated, charge)) {
                slot.replace().accept(updated);
            }
        }
    }

    public record Slot(ItemStack stack, Consumer<ItemStack> replace) {}
}
