package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

final class KineticCoreItem extends Item {
    private static final int CAPACITY = 50 * EnergyProfile.UNITS_PER_KE;
    private static final int MAXIMUM_TRANSFER = 10 * EnergyProfile.UNITS_PER_KE;
    private static final String STORED_ENERGY = "stepforward_energy_milli";

    KineticCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        var policy = KineticEnergy.policy(serverPlayer);
        if (!policy.enabled()) {
            return InteractionResultHolder.fail(stack);
        }
        int stored = charge(stack);
        var energy = ((StepPlayer) player).stepforward$energy();
        int transferred;
        boolean charging = player.isShiftKeyDown();
        if (charging) {
            transferred = energy.transferOut(Math.min(MAXIMUM_TRANSFER, CAPACITY - stored), policy);
            stored += transferred;
        } else {
            transferred = energy.transferIn(Math.min(MAXIMUM_TRANSFER, stored), policy);
            stored -= transferred;
        }
        if (transferred == 0) {
            return InteractionResultHolder.fail(stack);
        }
        int balance = stored;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(STORED_ENERGY, balance));
        player.getCooldowns().addCooldown(this, 5);
        player.displayClientMessage(Component.translatable(charging ? "item.stepforward.kinetic_core.charged"
            : "item.stepforward.kinetic_core.discharged", format(transferred)), true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * charge(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x19D8E1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stepforward.kinetic_core.storage", format(charge(stack)),
            CAPACITY / EnergyProfile.UNITS_PER_KE));
        tooltip.add(Component.translatable("item.stepforward.kinetic_core.controls"));
    }

    private static int charge(ItemStack stack) {
        int stored = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(STORED_ENERGY);
        return Math.clamp(stored, 0, CAPACITY);
    }

    private static String format(int units) {
        return String.format(Locale.ROOT, "%.2f", units / (double) EnergyProfile.UNITS_PER_KE);
    }
}
