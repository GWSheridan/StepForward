package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.config.EffectPreferences;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class CuePlaytest {
    private static final KineticCue DASH = KineticCue.DASH;
    private static final KineticCue CHARGER = KineticCue.CHARGER;
    private static final KineticCue WORKBENCH = KineticCue.WORKBENCH;
    private static final int SEEDED_ENERGY = 45_000;
    private static final int DASH_COST = 6_000;
    private static final int CORE_START = 40_000;
    private static final int PAUSE = 10;
    private static CuePlaytest active;

    private final EnumMap<KineticCue, Integer> network = new EnumMap<>(KineticCue.class);
    private final EnumMap<KineticCue, Integer> sounds = new EnumMap<>(KineticCue.class);
    private final EnumMap<KineticCue, Integer> gains = new EnumMap<>(KineticCue.class);
    private final EnumMap<KineticCue, Integer> chosenVolumes = new EnumMap<>(KineticCue.class);
    private final SoundEventListener soundListener = (sound, event, range) -> observeSound(sound);
    private final EffectPreferences original;
    private final boolean hideGui;
    private final double masterVolume;
    private final double playersVolume;
    private final InputConstants.Key settingsKey;
    private final InputConstants.Key dashKey = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8);
    private Stage stage = Stage.SETTINGS;
    private BlockPos charger;
    private BlockPos workbench;
    private int ticks;
    private int particles;
    private double dashStart;
    private int beforeQuietDash;

    public CuePlaytest(Minecraft game) {
        active = this;
        original = KineticEffects.preferences(game);
        hideGui = game.options.hideGui;
        masterVolume = game.options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
        playersVolume = game.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).get();
        game.options.hideGui = false;
        game.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1D);
        game.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(1D);
        game.getSoundManager().addListener(soundListener);
        save(game, EffectPreferences.DEFAULT);
        settingsKey = InputConstants.getKey(binding(game, "key.stepforward.kinetic_hud").saveString());
        binding(game, "key.stepforward.kinetic_dash").setKey(dashKey);
        KeyMapping.resetMapping();
    }

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks < 350, "stalled at " + stage + " position=" + player.position() + " energy=" + energy());
        switch (stage) {
            case SETTINGS -> {
                require(network.isEmpty() && sounds.isEmpty() && particles == 0, "first-spawn stepping emitted a cue");
                require(energy() == 0, "fresh Survival balance must be zero");
                if (Boolean.getBoolean("stepforward.captureProof")) {
                    game.getToasts().clear();
                    game.gui.getChat().clearMessages(false);
                }
                KeyMapping.click(settingsKey);
                advance(Stage.OPEN_OPTIONS);
            }
            case OPEN_OPTIONS, OPEN_QUIET_OPTIONS -> {
                if (game.screen instanceof HudSettingsScreen) {
                    clickWidget(game, 4, 0.5);
                    advance(stage == Stage.OPEN_OPTIONS ? Stage.SET_VOLUMES : Stage.SET_QUIET_OPTIONS);
                }
            }
            case SET_VOLUMES -> {
                if (game.screen instanceof EffectSettingsScreen) {
                    setVolume(game, DASH, 0, 0.30);
                    setVolume(game, CHARGER, 2, 0.63);
                    setVolume(game, WORKBENCH, 4, 0.42);
                    closeOptions(game);
                    assertSettings(game, false);
                    prepareArena(game, player);
                    advance(Stage.EMPTY_DASH);
                }
            }
            case EMPTY_DASH -> {
                if (player.onGround() && player.getZ() < -4.2) {
                    require(energy() == 0, "test dash starts empty");
                    KeyMapping.click(dashKey);
                    advance(Stage.SEED_ENERGY);
                }
            }
            case SEED_ENERGY -> {
                if (ticks == PAUSE) {
                    require(network.isEmpty() && sounds.isEmpty() && particles == 0, "unfunded dash emitted a cue");
                    if (game.hasSingleplayerServer()) {
                        runServer(game, player, p -> ((StepPlayer) p).stepforward$energy().restore(SEEDED_ENERGY));
                    } else {
                        signal(game, "seed");
                    }
                    advance(Stage.DASH);
                }
            }
            case DASH -> {
                if (!game.hasSingleplayerServer() && ticks % 8 == 0 && energy() < SEEDED_ENERGY
                    && player.getOffhandItem().is(BuiltInRegistries.ITEM.get(StepEquipment.CORE))) {
                    game.gameMode.useItem(player, InteractionHand.OFF_HAND);
                }
                if (energy() == SEEDED_ENERGY && player.onGround()) {
                    dashStart = player.getZ();
                    KeyMapping.click(dashKey);
                    advance(Stage.REPEAT_DASH);
                }
            }
            case REPEAT_DASH -> {
                if (energy() == SEEDED_ENERGY - DASH_COST && player.getZ() < dashStart - 0.4 && heard(DASH) == 1) {
                    require(particles == 1, "normal dash did not add one ImageGen particle");
                    assertCue(DASH, 1, 1);
                    clearToasts(game);
                    advance(Stage.DASH_VISUAL);
                }
            }
            case DASH_VISUAL -> {
                if (!Boolean.getBoolean("stepforward.captureProof") || dashVisible(game)) {
                    capture(game, "17-kinetic-dash-effect.png");
                    KeyMapping.click(dashKey);
                    advance(Stage.OPEN_CHARGER);
                } else if (ticks >= 7) {
                    throw new IllegalStateException("Dash sprite never appeared in the captured gameplay frames");
                }
            }
            case OPEN_CHARGER -> {
                if (ticks == PAUSE) {
                    assertCue(DASH, 1, 1);
                    require(particles == 1 && energy() == SEEDED_ENERGY - DASH_COST, "cooldown dash was not silent");
                }
                if (ticks >= PAUSE) {
                    if (game.screen instanceof ChargerScreen screen) {
                        press(game, screen.getMenu(), ChargerMenu.CHARGE);
                        advance(Stage.LOAD_CHARGER);
                    } else if (ticks % 8 == 2) {
                        open(game, player, charger);
                    }
                }
            }
            case LOAD_CHARGER -> {
                if (game.screen instanceof ChargerScreen screen && ticks >= PAUSE) {
                    assertCue(CHARGER, 0, 0);
                    require(KineticEffects.stationAge(screen, CHARGER) < 0, "empty Charger displayed a cue");
                    if (move(game, player, screen.getMenu(), 1, StepEquipment.CORE)) {
                        advance(Stage.CHARGE);
                    }
                }
            }
            case CHARGE -> {
                if (game.screen instanceof ChargerScreen screen && screen.getMenu().coreCharge() == CORE_START
                    && screen.getMenu().transferableUnits() == ChargerMenu.CAPACITY_UNITS - CORE_START && clickAction(game)) {
                    advance(Stage.CHECK_CHARGE);
                }
            }
            case CHECK_CHARGE -> {
                if (game.screen instanceof ChargerScreen screen && screen.getMenu().coreCharge() == ChargerMenu.CAPACITY_UNITS
                    && heard(CHARGER) == 1) {
                    assertCue(CHARGER, 1, 1);
                    require(KineticEffects.stationAge(screen, CHARGER) >= 0, "Charger success lacked a visual cue");
                    clearToasts(game);
                    advance(Stage.REPEAT_CHARGE);
                }
            }
            case REPEAT_CHARGE -> {
                if (ticks == 2 && game.screen instanceof ChargerScreen screen) {
                    capture(game, "14-kinetic-charger-effect.png");
                    press(game, screen.getMenu(), ChargerMenu.CHARGE);
                }
                if (ticks == PAUSE) {
                    assertCue(CHARGER, 1, 1);
                    require(energy() == SEEDED_ENERGY - DASH_COST - (ChargerMenu.CAPACITY_UNITS - CORE_START),
                        "a full Core changed the player's balance");
                    player.closeContainer();
                    advance(Stage.OPEN_BENCH);
                }
            }
            case OPEN_BENCH -> {
                if (game.screen instanceof WorkbenchScreen screen) {
                    press(game, screen.getMenu(), WorkbenchMenu.INSTALL);
                    advance(Stage.LOAD_BENCH);
                } else if (ticks % 8 == 2) {
                    open(game, player, workbench);
                }
            }
            case LOAD_BENCH, LOAD_QUIET_BENCH -> {
                if (ticks >= PAUSE && game.screen instanceof WorkbenchScreen screen) {
                    boolean quiet = stage == Stage.LOAD_QUIET_BENCH;
                    assertCue(WORKBENCH, quiet ? 1 : 0, quiet ? 1 : 0);
                    require(KineticEffects.stationAge(screen, WORKBENCH) < 0, "invalid install displayed a cue");
                    WorkbenchMenu menu = screen.getMenu();
                    if (!menu.getSlot(WorkbenchMenu.BOOTS).hasItem()) {
                        move(game, player, menu, 3, StepEquipment.BOOTS);
                    } else if (move(game, player, menu, 3, upgrade(quiet).itemId())) {
                        advance(quiet ? Stage.QUIET_INSTALL : Stage.INSTALL);
                    }
                }
            }
            case INSTALL, QUIET_INSTALL -> {
                boolean quiet = stage == Stage.QUIET_INSTALL;
                if (game.screen instanceof WorkbenchScreen screen
                    && upgrade(quiet) == KineticUpgrade.fromModule(screen.getMenu().getSlot(WorkbenchMenu.MODULE).getItem())
                    && clickAction(game)) {
                    advance(quiet ? Stage.CHECK_QUIET_INSTALL : Stage.CHECK_INSTALL);
                }
            }
            case CHECK_INSTALL -> {
                if (game.screen instanceof WorkbenchScreen screen && installed(screen, KineticUpgrade.STEP_HEIGHT)
                    && heard(WORKBENCH) == 1) {
                    assertCue(WORKBENCH, 1, 1);
                    require(KineticEffects.stationAge(screen, WORKBENCH) >= 0, "Workbench success lacked a visual cue");
                    clearToasts(game);
                    advance(Stage.DUPLICATE_INSTALL);
                }
            }
            case DUPLICATE_INSTALL -> {
                if (ticks == 2 && game.screen instanceof WorkbenchScreen screen) {
                    capture(game, "15-kinetic-workbench-effect.png");
                    require(screen.getMenu().getSlot(WorkbenchMenu.MODULE).getItem().getCount() == 1,
                        "a duplicate module must be available for the failure test");
                    press(game, screen.getMenu(), WorkbenchMenu.INSTALL);
                }
                if (ticks == PAUSE) {
                    assertCue(WORKBENCH, 1, 1);
                    player.closeContainer();
                    KeyMapping.click(settingsKey);
                    advance(Stage.OPEN_QUIET_OPTIONS);
                }
            }
            case SET_QUIET_OPTIONS -> {
                if (game.screen instanceof EffectSettingsScreen) {
                    clickWidget(game, 5, 0.5);
                    clickWidget(game, 6, 0.5);
                    clearToasts(game);
                    advance(Stage.SAVE_QUIET_OPTIONS);
                }
            }
            case SAVE_QUIET_OPTIONS -> {
                if (ticks == 4) {
                    capture(game, "16-kinetic-effect-settings.png");
                    closeOptions(game);
                    assertSettings(game, true);
                    advance(Stage.OPEN_QUIET_BENCH);
                }
            }
            case OPEN_QUIET_BENCH -> {
                if (game.screen instanceof WorkbenchScreen) {
                    advance(Stage.LOAD_QUIET_BENCH);
                } else if (ticks % 8 == 2) {
                    open(game, player, workbench);
                }
            }
            case CHECK_QUIET_INSTALL -> {
                if (game.screen instanceof WorkbenchScreen screen && installed(screen, KineticUpgrade.IMPACT_ABSORPTION)
                    && received(WORKBENCH) == 2 && ticks >= PAUSE) {
                    assertCue(WORKBENCH, 2, 1);
                    require(KineticEffects.stationAge(screen, WORKBENCH) < 0 && particles == 1,
                        "reduced effects still drew the Workbench cue");
                    player.closeContainer();
                    advance(Stage.QUIET_DASH);
                }
            }
            case QUIET_DASH -> {
                var hud = StepAssist.clientHud();
                if (hud != null && hud.cooldownTicks().get(0) == 0 && player.onGround() && game.screen == null && ticks >= 5) {
                    player.setYRot(180F);
                    beforeQuietDash = energy();
                    KeyMapping.click(dashKey);
                    advance(Stage.FINISH);
                }
            }
            case FINISH -> {
                if (energy() == beforeQuietDash - DASH_COST && heard(DASH) == 2 && ticks >= PAUSE) {
                    assertCue(DASH, 2, 2);
                    assertCue(CHARGER, 1, 1);
                    assertCue(WORKBENCH, 2, 1);
                    require(particles == 1, "reduced effects still displayed the dash particle");
                    finish(game);
                }
            }
            case DONE -> {}
        }
    }

    public static void observeCue(KineticCue cue) {
        if (active != null) {
            active.network.merge(cue, 1, Integer::sum);
        }
    }

    public static void observeParticle(Particle particle) {
        if (active != null && particle instanceof KineticCueParticle) {
            active.particles++;
        }
    }

    private void observeSound(SoundInstance sound) {
        ResourceLocation id = sound.getLocation();
        if (stage == Stage.CHARGE || stage == Stage.INSTALL || stage == Stage.QUIET_INSTALL) {
            require(!id.equals(SoundEvents.UI_BUTTON_CLICK.value().getLocation()), "request button played a premature cue");
        }
        if (!id.getNamespace().equals("stepforward")) {
            return;
        }
        for (KineticCue cue : KineticCue.values()) {
            if (id.getPath().equals(cue.id())) {
                sounds.merge(cue, 1, Integer::sum);
                gains.put(cue, Math.round(sound.getVolume() * 100));
            }
        }
    }

    private void setVolume(Minecraft game, KineticCue cue, int index, double ratio) {
        var widget = (AbstractWidget) game.screen.children().get(index);
        double x = widget.getX() + 4 + (widget.getWidth() - 8) * ratio;
        double y = widget.getY() + 10;
        require(game.screen.mouseClicked(x, y, 0), "volume slider accepted mouse click");
        game.screen.mouseReleased(x, y, 0);
        chosenVolumes.put(cue, (int) Math.round(ratio * 100));
    }

    private void assertSettings(Minecraft game, boolean quiet) {
        try {
            var saved = StepConfig.effects(game.gameDirectory.toPath().resolve("config/stepforward-effects.properties"));
            require(saved.reducedEffects() == quiet, "reduced effects selection persisted");
            for (KineticCue cue : KineticCue.values()) {
                var sound = saved.sound(cue);
                require(sound.volume() == chosenVolumes.get(cue) && sound.muted() == (quiet && cue == WORKBENCH),
                    "saved volume and mute for " + cue + " actual=" + sound);
            }
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void closeOptions(Minecraft game) {
        clickWidget(game, 7, 0.5);
        require(game.screen instanceof HudSettingsScreen, "Done returned to HUD settings");
        game.screen.onClose();
    }

    private void prepareArena(Minecraft game, LocalPlayer player) {
        int floor = player.level().getMinBuildHeight() + 4;
        charger = new BlockPos(2, floor, -7);
        workbench = new BlockPos(-2, floor, -7);
        if (!game.hasSingleplayerServer()) {
            signal(game, "ready");
            return;
        }
        runServer(game, player, p -> {
            var level = p.serverLevel();
            level.setBlockAndUpdate(charger, BuiltInRegistries.BLOCK.get(StepEquipment.CHARGER).defaultBlockState());
            level.setBlockAndUpdate(workbench, BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH).defaultBlockState());
            var core = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
            CustomData.update(DataComponents.CUSTOM_DATA, core, tag -> tag.putInt("stepforward_energy_milli", CORE_START));
            p.getInventory().setItem(9, core);
            p.getInventory().setItem(10, new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)));
            p.getInventory().setItem(11, new ItemStack(BuiltInRegistries.ITEM.get(KineticUpgrade.STEP_HEIGHT.itemId()), 2));
            p.getInventory().setItem(12, new ItemStack(BuiltInRegistries.ITEM.get(KineticUpgrade.IMPACT_ABSORPTION.itemId())));
            p.connection.teleport(0.5, floor, -4.5, 180, 0);
        });
    }

    private static void runServer(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> action) {
        var server = game.getSingleplayerServer();
        var uuid = player.getUUID();
        server.submit(() -> action.accept(server.getPlayerList().getPlayer(uuid))).join();
    }

    private static void signal(Minecraft game, String stage) {
        try {
            Files.writeString(game.gameDirectory.toPath().resolve("stepforward-effects-playtest.stage"), stage);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not signal the dedicated effects fixture", exception);
        }
        System.out.println("EFFECTS_TEST dedicated " + stage);
    }

    private static KineticUpgrade upgrade(boolean quiet) {
        return quiet ? KineticUpgrade.IMPACT_ABSORPTION : KineticUpgrade.STEP_HEIGHT;
    }

    private static boolean installed(WorkbenchScreen screen, KineticUpgrade upgrade) {
        return upgrade.isInstalled(screen.getMenu().getSlot(WorkbenchMenu.BOOTS).getItem());
    }

    private static boolean move(Minecraft game, LocalPlayer player, AbstractContainerMenu menu, int start, ResourceLocation itemId) {
        var item = BuiltInRegistries.ITEM.get(itemId);
        for (int i = start; i < menu.slots.size(); i++) {
            if (menu.getSlot(i).getItem().is(item)) {
                game.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, player);
                return true;
            }
        }
        return false;
    }

    private static void open(Minecraft game, LocalPlayer player, BlockPos pos) {
        Vec3 hit = Vec3.atCenterOf(pos).add(0, 0.5, 0);
        game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, pos, false));
    }

    private static void press(Minecraft game, AbstractContainerMenu menu, int button) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private static KeyMapping binding(Minecraft game, String name) {
        return Arrays.stream(game.options.keyMappings).filter(key -> name.equals(key.getName())).findFirst().orElseThrow();
    }

    private static void clickWidget(Minecraft game, int index, double horizontal) {
        var widget = (AbstractWidget) game.screen.children().get(index);
        require(game.screen.mouseClicked(widget.getX() + widget.getWidth() * horizontal, widget.getY() + 10, 0),
            "widget " + index + " accepted click");
    }

    private static boolean clickAction(Minecraft game) {
        var button = game.screen.children().stream().filter(ConfirmedActionButton.class::isInstance)
            .map(ConfirmedActionButton.class::cast).findFirst().orElseThrow();
        return button.active && game.screen.mouseClicked(button.getX() + button.getWidth() / 2F, button.getY() + 10, 0);
    }

    private static int energy() {
        var state = StepAssist.clientHud();
        return state == null ? -1 : state.energyUnits();
    }

    private int received(KineticCue cue) {
        return network.getOrDefault(cue, 0);
    }

    private int heard(KineticCue cue) {
        return sounds.getOrDefault(cue, 0);
    }

    private void assertCue(KineticCue cue, int packets, int audio) {
        require(received(cue) == packets && heard(cue) == audio,
            cue + " cue count expected " + packets + "/" + audio + " actual " + received(cue) + "/" + heard(cue));
        if (audio > 0) {
            require(gains.get(cue).equals(chosenVolumes.get(cue)), "sound manager received the configured gain for " + cue);
        }
    }

    private void finish(Minecraft game) {
        game.getSoundManager().removeListener(soundListener);
        game.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(masterVolume);
        game.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(playersVolume);
        game.options.hideGui = hideGui;
        save(game, original);
        active = null;
        System.out.println("STEP_FORWARD_TEST PASS kinetic_effects_" + (game.hasSingleplayerServer() ? "integrated" : "dedicated")
            + " cues=" + network + " sounds=" + sounds + " gain=" + gains + " particles=" + particles
            + " first_spawn_and_failures=silent settings=per_effect_volume/mute/reduced");
        game.stop();
        advance(Stage.DONE);
    }

    private static void capture(Minecraft game, String file) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            Screenshot.grab(game.gameDirectory, file, game.getMainRenderTarget(),
                message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
        }
    }

    private static void clearToasts(Minecraft game) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            game.getToasts().clear();
        }
    }

    private static boolean dashVisible(Minecraft game) {
        try (var frame = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            int cyanPixels = 0;
            for (int y = frame.getHeight() / 5; y < frame.getHeight() * 3 / 4; y++) {
                for (int x = frame.getWidth() / 4; x < frame.getWidth() * 3 / 4; x++) {
                    int rgba = frame.getPixelRGBA(x, y);
                    int red = rgba & 255;
                    int green = rgba >> 8 & 255;
                    int blue = rgba >> 16 & 255;
                    if (red < 100 && green > 185 && blue > 205 && ++cyanPixels >= 10) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private static void save(Minecraft game, EffectPreferences settings) {
        try {
            KineticEffects.save(game, settings);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void advance(Stage next) {
        stage = next;
        ticks = 0;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new IllegalStateException("Kinetic Effects test: " + reason);
        }
    }

    private enum Stage {
        SETTINGS, OPEN_OPTIONS, SET_VOLUMES, EMPTY_DASH, SEED_ENERGY, DASH, REPEAT_DASH, DASH_VISUAL, OPEN_CHARGER, LOAD_CHARGER,
        CHARGE, CHECK_CHARGE, REPEAT_CHARGE, OPEN_BENCH, LOAD_BENCH, INSTALL, CHECK_INSTALL, DUPLICATE_INSTALL,
        OPEN_QUIET_OPTIONS, SET_QUIET_OPTIONS, SAVE_QUIET_OPTIONS, OPEN_QUIET_BENCH, LOAD_QUIET_BENCH, QUIET_INSTALL, CHECK_QUIET_INSTALL,
        QUIET_DASH, FINISH, DONE
    }
}
