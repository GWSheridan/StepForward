package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.movement.AttributeCalculation;
import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StepAttributes {
    public static final ResourceLocation STEP_ASSIST =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "step_assist");
    private static final double MAXIMUM_SAFE_MODIFIER = 16.0;

    private AttributeInstance instance;
    private StepPolicy policy = StepPolicy.DISABLED;
    private int revision;
    private float externalHeight;
    private float targetHeight;
    private boolean fallback;

    public void reconcile(AttributeInstance attribute, StepPolicy currentPolicy) {
        AttributeRevision tracker = (AttributeRevision) attribute;
        if (attribute == instance && policy == currentPolicy && tracker.stepforward$revision() == revision) {
            return;
        }
        policy = currentPolicy;
        instance = attribute;
        AttributeCalculation calculation = calculateExternal(attribute);
        externalHeight = (float) Attributes.STEP_HEIGHT.value().sanitizeValue(calculation.value());
        targetHeight = (float) Attributes.STEP_HEIGHT.value().sanitizeValue(policy.effectiveHeight(externalHeight));
        fallback = false;

        double amount = 0.0;
        if (policy.enabled() && targetHeight > externalHeight && policy.attributeMode() != AttributeMode.INDEPENDENT) {
            var desired = calculation.additiveModifierFor(targetHeight);
            if (desired.isPresent() && desired.getAsDouble() <= MAXIMUM_SAFE_MODIFIER) {
                amount = desired.getAsDouble();
            } else {
                fallback = true;
            }
        }
        AttributeModifier ownedModifier = attribute.getModifier(STEP_ASSIST);
        if (amount == 0.0) {
            if (ownedModifier != null) {
                attribute.removeModifier(STEP_ASSIST);
            }
        } else if (ownedModifier == null || ownedModifier.operation() != AttributeModifier.Operation.ADD_VALUE
            || ownedModifier.amount() != amount) {
            if (ownedModifier != null && ownedModifier.operation() != AttributeModifier.Operation.ADD_VALUE) {
                attribute.removeModifier(STEP_ASSIST);
            }
            attribute.addOrUpdateTransientModifier(new AttributeModifier(
                STEP_ASSIST, amount, AttributeModifier.Operation.ADD_VALUE));
        }
        revision = tracker.stepforward$revision();
    }

    public float effectiveHeight(float resolvedHeight) {
        if (!policy.enabled()) {
            return resolvedHeight;
        }
        return policy.preserveExternalHeight() ? Math.max(resolvedHeight, targetHeight) : targetHeight;
    }

    public float externalHeight() {
        return externalHeight;
    }

    public boolean fallback() {
        return fallback;
    }

    private static AttributeCalculation calculateExternal(AttributeInstance attribute) {
        double base = attribute.getBaseValue();
        double multipliedBase = 0.0;
        double multipliedTotal = 1.0;
        for (AttributeModifier modifier : attribute.getModifiers()) {
            if (!modifier.id().equals(STEP_ASSIST)) {
                switch (modifier.operation()) {
                    case ADD_VALUE -> base += modifier.amount();
                    case ADD_MULTIPLIED_BASE -> multipliedBase += modifier.amount();
                    case ADD_MULTIPLIED_TOTAL -> multipliedTotal *= 1.0 + modifier.amount();
                }
            }
        }
        return new AttributeCalculation(base, multipliedBase, multipliedTotal);
    }
}
