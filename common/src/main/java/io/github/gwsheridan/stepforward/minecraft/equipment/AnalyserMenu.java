package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public final class AnalyserMenu extends AbstractContainerMenu {
    public static final MenuType<AnalyserMenu> TYPE = new MenuType<>(AnalyserMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int START = 0;

    private final ContainerLevelAccess access;
    private final GlobalPos station;
    private final Player owner;
    private final DataSlot status = DataSlot.standalone();
    private final DataSlot speed = DataSlot.standalone();
    private final DataSlot momentumX = DataSlot.standalone();
    private final DataSlot momentumZ = DataSlot.standalone();
    private final DataSlot generated = DataSlot.standalone();
    private final DataSlot stepHeight = DataSlot.standalone();
    private final DataSlot engine = DataSlot.standalone();

    private AnalyserMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    AnalyserMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        station = access.evaluate((level, pos) -> GlobalPos.of(level.dimension(), pos)).orElse(null);
        owner = inventory.player;
        addDataSlot(status);
        addDataSlot(speed);
        addDataSlot(momentumX);
        addDataSlot(momentumZ);
        addDataSlot(generated);
        addDataSlot(stepHeight);
        addDataSlot(engine);
        updateReadings();
    }

    public Status status() {
        return Status.values()[status.get()];
    }

    public Display reading() {
        return new Display(speed.get() / 100.0, momentumX.get() / 100.0, momentumZ.get() / 100.0,
            Math.max(0, generated.get()) / 100.0, generated.get() >= 0, stepHeight.get() / 100.0, engine.get() != 0);
    }

    @Override
    public void broadcastChanges() {
        updateReadings();
        super.broadcastChanges();
    }

    private void updateReadings() {
        if (owner instanceof ServerPlayer player && station != null) {
            var analysis = ((StepPlayer) player).stepforward$analysis();
            var snapshot = analysis.readingAt(station);
            status.set((analysis.recording() ? Status.RECORDING : snapshot == null ? Status.IDLE : Status.COMPLETE).ordinal());
            if (snapshot == null) {
                speed.set(0);
                momentumX.set(0);
                momentumZ.set(0);
                generated.set(KineticEnergy.policy(player).enabled() ? 0 : -1);
                stepHeight.set(hundredths(player.maxUpStep()));
                engine.set(StepAssist.momentumPolicy(player).enabled() ? 1 : 0);
                return;
            }
            speed.set(hundredths(snapshot.speed()));
            momentumX.set(hundredths(snapshot.momentumX()));
            momentumZ.set(hundredths(snapshot.momentumZ()));
            generated.set(snapshot.generatedUnits() < 0 ? -1
                : hundredths(snapshot.generatedUnits() / (double) EnergyProfile.UNITS_PER_KE));
            stepHeight.set(hundredths(snapshot.stepHeight()));
            engine.set(snapshot.momentumEnabled() ? 1 : 0);
        }
    }

    private static int hundredths(double value) {
        // Vanilla menu data uses signed shorts on the wire.
        return (int) Math.clamp(Math.round(value * 100.0), Short.MIN_VALUE, Short.MAX_VALUE);
    }

    @Override
    public boolean stillValid(Player player) {
        return StepServer.technologyEnabled(player, Feature.ANALYSER)
            && stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.ANALYSER));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != START || player != owner || !(player instanceof ServerPlayer serverPlayer)
            || station == null || player.containerMenu != this || !player.isAlive() || player.isSpectator()
            || !stillValid(player)) {
            return false;
        }
        var analysis = ((StepPlayer) player).stepforward$analysis();
        if (analysis.recording()) {
            return false;
        }
        analysis.start(station, serverPlayer);
        access.execute((level, position) -> {
            var state = level.getBlockState(position);
            if (state.getBlock() instanceof MomentumAnalyserBlock analyser) {
                analyser.pulse(level, position, state);
            }
        });
        serverPlayer.closeContainer();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public enum Status { IDLE, RECORDING, COMPLETE }

    public record Display(double speed, double momentumX, double momentumZ, double generatedKe,
                          boolean energyEnabled, double stepHeight, boolean momentumEnabled) {}
}
