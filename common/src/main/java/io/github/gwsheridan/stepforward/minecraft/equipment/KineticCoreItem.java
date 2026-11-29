package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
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

public final class KineticCoreItem extends Item {
    static final int CAPACITY = 50 * EnergyProfile.UNITS_PER_KE;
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
        return transfer(serverPlayer, stack, player.isShiftKeyDown())
            ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    public boolean transfer(ServerPlayer player, ItemStack stack, boolean charging) {
        if (!StepServer.technologyEnabled(player, Feature.CORE)) {
            player.displayClientMessage(Component.translatable("stepforward.technology.core_disabled"), true);
            return false;
        }
        var policy = KineticEnergy.policy(player);
        if (!policy.enabled()) {
            return false;
        }
        var energy = ((StepPlayer) player).stepforward$energy();
        int transferred;
        if (charging) {
            transferred = chargeFromPlayer(stack, energy, policy, MAXIMUM_TRANSFER);
        } else {
            int stored = charge(stack);
            transferred = energy.transferIn(Math.min(MAXIMUM_TRANSFER, stored), policy);
            if (transferred > 0) {
                setCharge(stack, stored - transferred);
            }
        }
        if (transferred == 0) {
            return false;
        }
        player.getCooldowns().addCooldown(this, 5);
        player.displayClientMessage(Component.translatable(charging ? "item.stepforward.kinetic_core.charged"
            : "item.stepforward.kinetic_core.discharged", format(transferred)), true);
        return true;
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

    static int chargeFromPlayer(ItemStack stack, KineticEnergy energy, EnergyProfile policy, int limit) {
        if (!policy.enabled()) {
            return 0;
        }
        int stored = charge(stack);
        int transferred = energy.transferOut(Math.min(limit, CAPACITY - stored), policy);
        if (transferred > 0) {
            setCharge(stack, stored + transferred);
        }
        return transferred;
    }

    static int charge(ItemStack stack) {
        int stored = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(STORED_ENERGY);
        return Math.clamp(stored, 0, CAPACITY);
    }

    private static void setCharge(ItemStack stack, int units) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(STORED_ENERGY, units));
    }

    static String format(int units) {
        return String.format(Locale.ROOT, "%.2f", units / (double) EnergyProfile.UNITS_PER_KE);
    }
}
