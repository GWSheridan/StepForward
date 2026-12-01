package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.gwsheridan.stepforward.config.AscendantLandingSettings;
import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticGear;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.EnergyStore;
import io.github.gwsheridan.stepforward.movement.MovementEnergyWindow;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class KineticEnergy {
    private static final int MAX_LANDING_RECOVERY = 4 * EnergyProfile.UNITS_PER_KE;
    private static final TagKey<Item> GENERATION_EQUIPMENT = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "energy_generation_equipment"));
    private static final TagKey<Item> EFFICIENT_BOOTS = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "efficient_boots"));

    private final EnergyStore store = new EnergyStore();
    private final MovementEnergyWindow window = new MovementEnergyWindow();
    private Vec3 lastPosition;
    private ResourceKey<Level> lastDimension;
    private long suppressUntil;

    public int units() {
        return store.units();
    }

    public void restore(int units) {
        store.restore(units);
        resetMovement();
    }

    public int tick(ServerPlayer player) {
        EnergyProfile profile = policy(player);
        var dimension = player.level().dimension();
        Vec3 position = player.position();
        if (!profile.enabled() || player.server.getTickCount() < suppressUntil || !player.isAlive()
            || player.isSpectator() || player.isCreative() || player.getAbilities().flying || player.isFallFlying()
            || player.isPassenger() || player.isSleeping() || player.isInLava()
            || !profile.allowUnequipped() && !hasGenerationEquipment(player)) {
            resetMovement();
            return 0;
        }
        store.normalise(profile);
        Vec3 previous = lastPosition;
        lastPosition = position;
        if (lastDimension != dimension || previous == null || previous.distanceToSqr(position) > 2.6) {
            lastDimension = dimension;
            window.reset();
            return 0;
        }
        Vec3 displacement = position.subtract(previous);
        boolean aquatic = player.isInWater();
        boolean climbing = player.onClimbable();
        boolean movedHorizontally = displacement.horizontalDistanceSqr() > 0.0002;
        double vertical = aquatic || climbing ? displacement.y : 0.0;
        double effort = aquatic ? 1.1 : climbing ? 1.2 : player.isSprinting() ? 1.4 : 1.0;
        if (!aquatic && !climbing && movedHorizontally && displacement.y > 0.3) {
            effort *= 1.18;
        }
        if (StepServer.technologyEnabled(player, Feature.EQUIPMENT)) {
            if (player.getItemBySlot(EquipmentSlot.FEET).is(EFFICIENT_BOOTS)) {
                effort *= 1.15;
            }
            if (KineticGear.isAscendantHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) {
                effort *= 1.25;
            }
        }
        return store.credit(window.sample(displacement.x, vertical, displacement.z, effort, profile), profile);
    }

    public boolean tryPower(ServerPlayer player, int cost, boolean emergency, int duration) {
        return tryPower(player, cost, emergency, duration, false);
    }

    boolean tryPower(ServerPlayer player, int cost, boolean emergency, int duration, boolean aerial) {
        EnergyProfile profile = policy(player);
        if (!profile.enabled()) {
            return true;
        }
        int discount = 0;
        if (StepServer.technologyEnabled(player, Feature.EQUIPMENT)) {
            var boots = player.getItemBySlot(EquipmentSlot.FEET);
            discount = KineticUpgrade.ENERGY_EFFICIENCY.installedStrength(boots);
            if (aerial && KineticGear.hasAerialPerks(boots)) {
                discount = Math.max(discount, 30);
            }
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(BuiltInRegistries.ITEM.get(StepEquipment.CHESTPLATE))) {
                discount = Math.max(discount, 25);
            }
        }
        int unitsPerKe = EnergyProfile.UNITS_PER_KE * (100 - discount) / 100;
        if (!store.pay(cost * unitsPerKe, emergency, profile)) {
            return false;
        }
        suppressUntil = Math.max(suppressUntil, (long) player.server.getTickCount() + duration + 10L);
        resetMovement();
        return true;
    }

    public boolean payInstallation(int cost, EnergyProfile profile) {
        return !profile.enabled() || store.pay(cost * EnergyProfile.UNITS_PER_KE, false, profile);
    }

    public int transferOut(int requested, EnergyProfile profile) {
        store.normalise(profile);
        int amount = Math.clamp(requested, 0, Math.max(0, store.units() - profile.reserveUnits()));
        return store.pay(amount, false, profile) ? amount : 0;
    }

    public int transferIn(int requested, EnergyProfile profile) {
        return store.credit(requested, profile);
    }

    public static AscendantLandingSettings tryLandingProtection(ServerPlayer player, float damage) {
        var settings = StepServer.ascendantLanding(player.server);
        if (!settings.enabled() || damage < settings.minimumDamage() || player.isCreative()
            || player.isSpectator() || !KineticGear.wearsFullAscendantSet(player)) {
            return null;
        }
        var energy = ((StepPlayer) player).stepforward$energy();
        return energy.store.pay(settings.costUnits(), false, policy(player)) ? settings : null;
    }

    public static void finishLandingProtection(ServerPlayer player, AscendantLandingSettings settings, boolean damageTaken) {
        if (damageTaken) {
            player.displayClientMessage(Component.translatableWithFallback("stepforward.ascendant.landing_charge",
                "Ascendant landing assist used %s KE", settings.energyCost()), true);
        } else if (settings.costUnits() > 0) {
            ((StepPlayer) player).stepforward$energy().transferIn(settings.costUnits(), policy(player));
        }
    }

    public static void recoverLanding(ServerPlayer player, float healthLost) {
        if (healthLost > 0 && player.isAlive() && !player.isCreative() && !player.isSpectator()
            && KineticGear.isAscendantBoots(player.getItemBySlot(EquipmentSlot.FEET))
            && StepServer.technologyEnabled(player, Feature.EQUIPMENT)) {
            EnergyProfile profile = policy(player);
            if (profile.enabled()) {
                int units = Math.min(MAX_LANDING_RECOVERY, Math.round(healthLost * EnergyProfile.UNITS_PER_KE));
                ((StepPlayer) player).stepforward$energy().transferIn(units, profile);
            }
        }
    }

    public void resetMovement() {
        lastPosition = null;
        lastDimension = null;
        window.reset();
    }

    static int report(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        EnergyProfile profile = policy(player);
        var energy = ((StepPlayer) player).stepforward$energy();
        if (profile.enabled()) {
            energy.store.normalise(profile);
        }
        String amount = String.format(Locale.ROOT, "%.2f", energy.units() / (double) EnergyProfile.UNITS_PER_KE);
        source.sendSuccess(() -> profile.enabled()
            ? Component.translatable("stepforward.command.energy", amount, profile.capacity(), profile.emergencyReserve())
            : Component.translatable("stepforward.command.energy_disabled"), false);
        return 1;
    }

    public static EnergyProfile policy(ServerPlayer player) {
        return StepServer.configuredSettings(player.server).energy();
    }

    public static int visibleUnits(ServerPlayer player, EnergyProfile profile) {
        return profile.enabled() ? Math.min(((StepPlayer) player).stepforward$energy().units(), profile.capacityUnits()) : 0;
    }

    private static boolean hasGenerationEquipment(ServerPlayer player) {
        if (!StepServer.technologyEnabled(player, Feature.EQUIPMENT)) {
            return false;
        }
        for (var stack : player.getArmorSlots()) {
            if (stack.is(GENERATION_EQUIPMENT)) {
                return true;
            }
        }
        return false;
    }
}
