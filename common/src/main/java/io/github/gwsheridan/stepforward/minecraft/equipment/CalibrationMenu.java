package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;

public final class CalibrationMenu extends SingleInputStationMenu {
    public static final MenuType<CalibrationMenu> TYPE = new MenuType<>(CalibrationMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int BOOTS = INPUT;

    private CalibrationMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    CalibrationMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id, inventory, access, KineticUpgrade::supports);
    }

    public int stepHeightBonus() {
        return KineticUpgrade.stepHeightBonus(getSlot(BOOTS).getItem());
    }

    public int maximumBonus() {
        return KineticUpgrade.STEP_HEIGHT.installedStrength(getSlot(BOOTS).getItem());
    }

    @Override
    public boolean stillValid(Player player) {
        return StepServer.technologyEnabled(player, Feature.CALIBRATION)
            && stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.CALIBRATION));
    }

    @Override
    public boolean clickMenuButton(Player player, int bonus) {
        if (!KineticUpgrade.validStepHeightBonus(bonus, maximumBonus()) || player != owner || !(player instanceof ServerPlayer)
            || player.containerMenu != this || !player.isAlive() || player.isSpectator() || !stillValid(player)) {
            return false;
        }
        var boots = getSlot(BOOTS);
        int current = stepHeightBonus();
        if (boots.getItem().getCount() != 1 || current < 0 || bonus == current) {
            return false;
        }
        boots.set(KineticUpgrade.calibrateStepHeight(boots.getItem(), bonus));
        access.execute((level, position) -> {
            var state = level.getBlockState(position);
            if (state.getBlock() instanceof CalibrationStationBlock calibration) {
                calibration.pulse(level, position, state);
            }
        });
        return true;
    }
}
