package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.phys.Vec3;

public final class WorkbenchMenu extends AbstractContainerMenu {
    public static final MenuType<WorkbenchMenu> TYPE = new MenuType<>(WorkbenchMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int INSTALL = 0;
    public static final int FIRST_REMOVE = 1;
    public static final int BOOTS = 0;
    public static final int MODULE = 1;
    public static final int RETURNED = 2;
    private static final int PLAYER_START = 3;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;
    private static final KineticUpgrade[] UPGRADES = KineticUpgrade.values();
    private static final Feedback[] MESSAGES = Feedback.values();

    private final SimpleContainer inputs = new SimpleContainer(PLAYER_START);
    private final ContainerLevelAccess access;
    private final Player owner;
    private final DataSlot availableKe = DataSlot.standalone();
    private final DataSlot feedback = DataSlot.standalone();

    public WorkbenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public WorkbenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        owner = inventory.player;

        addSlot(new Slot(inputs, BOOTS, 24, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return KineticUpgrade.supports(stack);
            }
        });
        addSlot(new Slot(inputs, MODULE, 110, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return KineticUpgrade.fromModule(stack) != null;
            }
        });
        addSlot(new Slot(inputs, RETURNED, 196, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 38 + col * 18, 147 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 38 + col * 18, 205));
        }
        addDataSlot(availableKe);
        addDataSlot(feedback);
        updateEnergy();
    }

    public int availableKe() {
        return availableKe.get();
    }

    public WorkbenchUpgradeRecipe installationRecipe(KineticUpgrade upgrade) {
        return upgrade.recipe(owner.level().getRecipeManager());
    }

    public Component feedback() {
        return Component.translatable("workbench.stepforward.feedback." + MESSAGES[feedback.get()].key);
    }

    @Override
    public void broadcastChanges() {
        updateEnergy();
        super.broadcastChanges();
    }

    private void updateEnergy() {
        if (owner instanceof ServerPlayer player) {
            EnergyProfile profile = KineticEnergy.policy(player);
            var energy = ((StepPlayer) player).stepforward$energy();
            int spendable = Math.min(energy.units(), profile.capacityUnits()) - profile.reserveUnits();
            availableKe.set(profile.enabled() ? Math.max(0, spendable) / EnergyProfile.UNITS_PER_KE : -1);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return StepServer.technologyEnabled(player, Feature.WORKBENCH)
            && stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.containerMenu != this
            || !player.isAlive() || player.isSpectator() || !stillValid(player)) {
            return false;
        }
        if (button < INSTALL || button >= FIRST_REMOVE + UPGRADES.length) {
            return false;
        }
        ItemStack boots = inputs.getItem(BOOTS);
        if (!KineticUpgrade.supports(boots) || boots.getCount() != 1) {
            return reply(Feedback.NEEDS_BOOTS);
        }
        return button == INSTALL ? install(serverPlayer, boots) : remove(boots, UPGRADES[button - FIRST_REMOVE]);
    }

    private boolean install(ServerPlayer player, ItemStack boots) {
        ItemStack module = inputs.getItem(MODULE);
        KineticUpgrade upgrade = KineticUpgrade.fromModule(module);
        if (upgrade == null || module.isEmpty()) {
            return reply(Feedback.NEEDS_MODULE);
        }
        if (upgrade.isInstalled(boots)) {
            return reply(Feedback.ALREADY_INSTALLED);
        }
        var recipe = installationRecipe(upgrade);
        var input = CraftingInput.of(2, 1, List.of(boots, module));
        if (recipe == null || !recipe.matches(input, player.level())) {
            return reply(Feedback.UPGRADE_DISABLED);
        }
        ItemStack upgraded = recipe.assemble(input, player.registryAccess());
        var energy = ((StepPlayer) player).stepforward$energy();
        if (!energy.payInstallation(recipe.installationKe(), KineticEnergy.policy(player))) {
            return reply(Feedback.LOW_ENERGY);
        }
        inputs.setItem(BOOTS, upgraded);
        inputs.removeItem(MODULE, 1);
        pulse();
        access.execute((level, position) -> KineticCues.emit(player, KineticCue.WORKBENCH, containerId,
            Vec3.atCenterOf(position).add(0, 0.65, 0)));
        return reply(Feedback.INSTALLED);
    }

    private boolean remove(ItemStack boots, KineticUpgrade upgrade) {
        if (!upgrade.isInstalled(boots)) {
            return reply(Feedback.NOT_INSTALLED);
        }
        if (!inputs.getItem(RETURNED).isEmpty()) {
            return reply(Feedback.CLEAR_RETURN);
        }
        inputs.setItem(BOOTS, upgrade.remove(boots));
        inputs.setItem(RETURNED, upgrade.moduleStack());
        pulse();
        return reply(Feedback.REMOVED);
    }

    private void pulse() {
        access.execute((level, position) -> {
            var state = level.getBlockState(position);
            if (state.getBlock() instanceof KineticWorkbenchBlock workbench) {
                workbench.pulse(level, position, state);
            }
        });
    }

    private boolean reply(Feedback message) {
        feedback.set(message.ordinal());
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved;
        if (index < PLAYER_START) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, true);
        } else if (KineticUpgrade.supports(stack)) {
            moved = moveItemStackTo(stack, BOOTS, BOOTS + 1, false);
        } else if (KineticUpgrade.fromModule(stack) != null) {
            moved = moveItemStackTo(stack, MODULE, MODULE + 1, false);
        } else if (index < HOTBAR_START) {
            moved = moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false);
        } else {
            moved = moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, position) -> clearContainer(player, inputs));
    }

    private enum Feedback {
        READY("ready"), NEEDS_BOOTS("needs_boots"), NEEDS_MODULE("needs_module"), ALREADY_INSTALLED("already_installed"),
        LOW_ENERGY("low_energy"), INSTALLED("installed"), NOT_INSTALLED("not_installed"), CLEAR_RETURN("clear_return"),
        REMOVED("removed"), UPGRADE_DISABLED("upgrade_disabled");

        private final String key;

        Feedback(String key) {
            this.key = key;
        }
    }
}
