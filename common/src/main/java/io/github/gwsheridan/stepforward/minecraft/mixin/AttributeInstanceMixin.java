package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.minecraft.AttributeRevision;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AttributeInstance.class)
abstract class AttributeInstanceMixin implements AttributeRevision {
    @Unique
    private int stepforward$revision;

    @Override
    public int stepforward$revision() {
        return stepforward$revision;
    }

    @Inject(method = "setDirty", at = @At("HEAD"))
    private void stepforward$recordChange(CallbackInfo callback) {
        stepforward$revision++;
    }
}
