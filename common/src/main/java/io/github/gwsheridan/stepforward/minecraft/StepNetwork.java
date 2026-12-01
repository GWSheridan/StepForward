package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.config.AbilitySettings;
import io.github.gwsheridan.stepforward.config.TechnologySettings;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.config.WorldMovementSettings;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class StepNetwork {
    public static final String MOD_ID = "stepforward";
    public static final int PROTOCOL = 9;
    private static final int ABILITY_COUNT = KineticAbility.values().length;

    private StepNetwork() {}

    public record Cue(KineticCue effect, int containerId, Vec3 origin) implements CustomPacketPayload {
        public static final Type<Cue> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "kinetic_cue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cue> CODEC = StreamCodec.ofMember(Cue::write, Cue::read);

        @Override
        public Type<Cue> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(effect);
            buffer.writeVarInt(containerId);
            buffer.writeDouble(origin.x);
            buffer.writeDouble(origin.y);
            buffer.writeDouble(origin.z);
        }

        private static Cue read(FriendlyByteBuf buffer) {
            return new Cue(buffer.readEnum(KineticCue.class), buffer.readVarInt(),
                new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        }
    }

    public record HudState(int energyUnits, int capacityUnits, List<Integer> cooldownTicks) implements CustomPacketPayload {
        public static final Type<HudState> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "hud_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HudState> CODEC =
            StreamCodec.ofMember(HudState::write, HudState::read);

        public HudState {
            cooldownTicks = List.copyOf(cooldownTicks);
        }

        @Override
        public Type<HudState> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(energyUnits);
            buffer.writeVarInt(capacityUnits);
            for (int ticks : cooldownTicks) {
                buffer.writeVarInt(ticks);
            }
        }

        private static HudState read(FriendlyByteBuf buffer) {
            int energy = buffer.readVarInt();
            int capacity = buffer.readVarInt();
            List<Integer> cooldowns = new ArrayList<>(ABILITY_COUNT);
            for (int index = 0; index < ABILITY_COUNT; index++) {
                cooldowns.add(buffer.readVarInt());
            }
            return new HudState(energy, capacity, cooldowns);
        }
    }

    public record Policy(WorldMovementSettings value, int abilityMask, Map<ResourceLocation, Float> surfaces)
        implements CustomPacketPayload {
        public static final Type<Policy> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "movement_policy_v5"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Policy> CODEC = StreamCodec.ofMember(
            Policy::write, Policy::read);
        private static final StreamCodec<FriendlyByteBuf, Map<ResourceLocation, Float>> SURFACES = ByteBufCodecs.map(
            HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.FLOAT, MomentumSurfaces.MAX_REGISTRATIONS);

        public Policy {
            surfaces = Map.copyOf(surfaces);
            surfaces.values().forEach(MomentumSurfaces::validateTraction);
        }

        @Override
        public Type<Policy> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buffer) {
            StepPolicy stepping = value.stepping();
            buffer.writeUtf(stepping.mode().id(), 16);
            buffer.writeFloat(stepping.height());
            buffer.writeFloat(stepping.limit());
            buffer.writeBoolean(stepping.sprinting());
            buffer.writeBoolean(stepping.sneaking());
            buffer.writeBoolean(stepping.edgeProtection());
            buffer.writeBoolean(stepping.preserveExternalHeight());
            buffer.writeBoolean(stepping.suppressAutoJump());
            buffer.writeBoolean(stepping.allowPlayerModes());
            buffer.writeUtf(stepping.attributeMode().id(), 16);
            MomentumProfile momentum = value.momentum();
            buffer.writeBoolean(momentum.enabled());
            buffer.writeFloat(momentum.acceleration());
            buffer.writeFloat(momentum.braking());
            buffer.writeFloat(momentum.turning());
            buffer.writeFloat(momentum.sprintGrip());
            buffer.writeFloat(momentum.airControl());
            buffer.writeFloat(momentum.swimControl());
            buffer.writeFloat(momentum.climbControl());
            buffer.writeFloat(momentum.landingRetention());
            buffer.writeVarInt(value.technology().enabledMask());
            buffer.writeVarInt(abilityMask);
            SURFACES.encode(buffer, surfaces);
        }

        private static Policy read(FriendlyByteBuf buffer) {
            MovementMode mode = MovementMode.byId(buffer.readUtf(16)).orElseThrow();
            StepPolicy stepping = new StepPolicy(mode, buffer.readFloat(), buffer.readFloat(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                AttributeMode.byId(buffer.readUtf(16)).orElseThrow());
            MomentumProfile momentum = new MomentumProfile(buffer.readBoolean(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
            return new Policy(new WorldMovementSettings(stepping, momentum, AbilitySettings.DISABLED, EnergyProfile.DEFAULT,
                new TechnologySettings(buffer.readVarInt())),
                buffer.readVarInt(), SURFACES.decode(buffer));
        }
    }

    public record EquippedCoreIntent(boolean charge) implements CustomPacketPayload {
        // Preserve the wire identifier used by the Curios integration.
        public static final Type<EquippedCoreIntent> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "curios_core"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EquippedCoreIntent> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, EquippedCoreIntent::charge, EquippedCoreIntent::new);

        @Override
        public Type<EquippedCoreIntent> type() {
            return TYPE;
        }
    }

    public record AbilityIntent(KineticAbility ability) implements CustomPacketPayload {
        public static final Type<AbilityIntent> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "ability_intent"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AbilityIntent> CODEC = StreamCodec.ofMember(
            AbilityIntent::write, buffer -> new AbilityIntent(KineticAbility.byId(buffer.readUtf(32)).orElseThrow()));

        @Override
        public Type<AbilityIntent> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(ability.id(), 32);
        }
    }
}
