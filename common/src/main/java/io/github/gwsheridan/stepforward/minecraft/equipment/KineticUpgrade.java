package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.RecipeManager;

public enum KineticUpgrade implements StringRepresentable {
    STEP_HEIGHT("step_height", 1, 25),
    IMPACT_ABSORPTION("impact_absorption", 2, 20),
    ENERGY_EFFICIENCY("energy_efficiency", 4, 20);

    public static final int MAX_STEP_HEIGHT_BONUS = STEP_HEIGHT.defaultStrength;
    public static final int CALIBRATION_STEPS = 5;
    private static final String INSTALLED = "stepforward:workbench_upgrades";
    private static final String STEP_HEIGHT_BONUS = "stepforward:step_height_bonus";

    private final String name;
    private final int bit;
    private final int defaultStrength;
    private final ResourceLocation itemId;
    private final ResourceLocation recipeId;
    private final ResourceLocation modifierId;
    private final ResourceLocation icon;
    private final String storedStrength;

    KineticUpgrade(String name, int bit, int defaultStrength) {
        this.name = name;
        this.bit = bit;
        this.defaultStrength = defaultStrength;
        this.itemId = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, name + "_module");
        this.recipeId = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "workbench/" + name);
        this.modifierId = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "workbench/" + name);
        this.icon = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "textures/item/upgrade/" + name + ".png");
        this.storedStrength = "stepforward:workbench_strength/" + name;
    }

    public ResourceLocation itemId() {
        return itemId;
    }

    public ResourceLocation recipeId() {
        return recipeId;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public Component displayName() {
        return Component.translatable("upgrade.stepforward." + name);
    }

    public Component description() {
        return Component.translatable("upgrade.stepforward." + name + ".effect");
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    ResourceLocation modifierId() {
        return modifierId;
    }

    public WorkbenchUpgradeRecipe recipe(RecipeManager recipes) {
        var holder = recipes.byKey(recipeId).orElse(null);
        return holder != null && holder.value() instanceof WorkbenchUpgradeRecipe recipe && recipe.upgrade() == this
            ? recipe : null;
    }

    public Component description(int strength) {
        return this == STEP_HEIGHT
            ? Component.translatable("upgrade.stepforward.step_height.calibrated", formatStepHeightBonus(strength))
            : Component.translatable("upgrade.stepforward." + name + ".strength", strength);
    }

    public Item createModule() {
        return new UpgradeModuleItem(this);
    }

    ItemStack moduleStack() {
        return new ItemStack(BuiltInRegistries.ITEM.get(itemId));
    }

    public static KineticUpgrade fromModule(ItemStack stack) {
        return stack.getItem() instanceof UpgradeModuleItem module ? module.upgrade() : null;
    }

    public static boolean supports(ItemStack stack) {
        return stack.getItem() instanceof KineticBootsItem;
    }

    public boolean isInstalled(ItemStack stack) {
        if (!supports(stack)) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && (data.copyTag().getInt(INSTALLED) & bit) != 0;
    }

    public int installedStrength(ItemStack stack) {
        if (!isInstalled(stack)) {
            return 0;
        }
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int strength = tag.contains(storedStrength, Tag.TAG_INT) ? tag.getInt(storedStrength) : defaultStrength;
        return validStrength(strength) ? strength : defaultStrength;
    }

    boolean validStrength(int strength) {
        return strength >= 0 && strength <= 100
            && (this != STEP_HEIGHT || strength > 0 && strength % CALIBRATION_STEPS == 0);
    }

    public static int stepHeightBonus(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (!supports(stack) || data == null) {
            return -1;
        }
        var tag = data.copyTag();
        if ((tag.getInt(INSTALLED) & STEP_HEIGHT.bit) == 0) {
            return -1;
        }
        int max = STEP_HEIGHT.installedStrength(stack);
        int bonus = tag.contains(STEP_HEIGHT_BONUS, Tag.TAG_INT) ? tag.getInt(STEP_HEIGHT_BONUS) : max;
        return validStepHeightBonus(bonus, max) ? bonus : max;
    }

    public static String formatStepHeightBonus(int bonus) {
        return String.format(Locale.ROOT, "+%.2f", bonus / 100.0);
    }

    static boolean validStepHeightBonus(int bonus, int max) {
        return max >= CALIBRATION_STEPS && bonus >= 0 && bonus <= max && bonus % (max / CALIBRATION_STEPS) == 0;
    }

    static ItemStack calibrateStepHeight(ItemStack boots, int bonus) {
        ItemStack updated = boots.copy();
        int max = STEP_HEIGHT.installedStrength(boots);
        CustomData.update(DataComponents.CUSTOM_DATA, updated, tag -> {
            if (bonus == max) {
                tag.remove(STEP_HEIGHT_BONUS);
            } else {
                tag.putInt(STEP_HEIGHT_BONUS, bonus);
            }
        });
        STEP_HEIGHT.changeAttribute(updated, true, Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE, bonus / 100.0);
        return updated;
    }

    ItemStack remove(ItemStack stack) {
        return change(stack, false, defaultStrength);
    }

    ItemStack install(ItemStack stack, int strength) {
        return change(stack, true, strength);
    }

    private ItemStack change(ItemStack stack, boolean install, int strength) {
        ItemStack updated = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, updated, tag -> {
            int prior = tag.getInt(INSTALLED);
            int flags = install ? prior | bit : prior & ~bit;
            if (flags == 0) {
                tag.remove(INSTALLED);
            } else {
                tag.putInt(INSTALLED, flags);
            }
            if (this == STEP_HEIGHT) {
                tag.remove(STEP_HEIGHT_BONUS);
            }
            if (install && strength != defaultStrength) {
                tag.putInt(storedStrength, strength);
            } else {
                tag.remove(storedStrength);
            }
        });

        switch (this) {
            case STEP_HEIGHT -> changeAttribute(updated, install, Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE,
                strength / 100.0);
            case IMPACT_ABSORPTION -> changeAttribute(updated, install, Attributes.FALL_DAMAGE_MULTIPLIER,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, -strength / 100.0);
            case ENERGY_EFFICIENCY -> { }
        }
        return updated;
    }

    private void changeAttribute(ItemStack stack, boolean install, Holder<Attribute> attribute,
                                 AttributeModifier.Operation operation, double amount) {
        ItemAttributeModifiers current = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (install) {
            ItemAttributeModifiers effective = current.modifiers().isEmpty()
                ? stack.getItem().getDefaultAttributeModifiers().withTooltip(current.showInTooltip()) : current;
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, effective.withModifierAdded(attribute,
                new AttributeModifier(modifierId, amount, operation), EquipmentSlotGroup.FEET));
            return;
        }
        var remaining = current.modifiers().stream()
            .filter(entry -> !(entry.attribute().equals(attribute) && entry.modifier().id().equals(modifierId)))
            .toList();
        var updated = new ItemAttributeModifiers(remaining, current.showInTooltip());
        var defaults = stack.getItem().getDefaultAttributeModifiers();
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, updated.equals(defaults) ? ItemAttributeModifiers.EMPTY : updated);
    }
}
