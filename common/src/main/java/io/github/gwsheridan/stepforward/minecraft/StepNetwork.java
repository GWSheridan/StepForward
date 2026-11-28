package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class StepNetwork {
    public static final String MOD_ID = "stepforward";

    private StepNetwork() {}

    public record Policy(StepPolicy value) implements CustomPacketPayload {
        public static final Type<Policy> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "policy"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Policy> CODEC = StreamCodec.ofMember(
            Policy::write, Policy::read);

        @Override
        public Type<Policy> type() {
            return TYPE;
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(value.mode().id(), 16);
            buffer.writeFloat(value.height());
            buffer.writeFloat(value.limit());
            buffer.writeBoolean(value.sprinting());
            buffer.writeBoolean(value.sneaking());
            buffer.writeBoolean(value.edgeProtection());
            buffer.writeBoolean(value.preserveExternalHeight());
            buffer.writeBoolean(value.suppressAutoJump());
            buffer.writeBoolean(value.allowPlayerModes());
            buffer.writeUtf(value.attributeMode().id(), 16);
        }

        private static Policy read(FriendlyByteBuf buffer) {
            MovementMode mode = MovementMode.byId(buffer.readUtf(16)).orElseThrow();
            return new Policy(new StepPolicy(mode, buffer.readFloat(), buffer.readFloat(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                AttributeMode.byId(buffer.readUtf(16)).orElseThrow()));
        }
    }
}
