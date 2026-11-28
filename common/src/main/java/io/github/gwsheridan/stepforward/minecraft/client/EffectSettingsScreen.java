package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.EffectPreferences;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import java.io.IOException;
import java.util.EnumMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class EffectSettingsScreen extends Screen {
    private final Screen parent;
    private final EnumMap<KineticCue, EffectPreferences.Sound> sounds = new EnumMap<>(KineticCue.class);
    private boolean reducedEffects;
    private boolean failed;

    EffectSettingsScreen(Screen parent, EffectPreferences saved) {
        super(Component.translatable("effects.stepforward.title"));
        this.parent = parent;
        reducedEffects = saved.reducedEffects();
        for (KineticCue cue : KineticCue.values()) {
            sounds.put(cue, saved.sound(cue));
        }
    }

    @Override
    protected void init() {
        int totalWidth = Math.min(width - 16, 280);
        int muteWidth = 78;
        int sliderWidth = totalWidth - muteWidth - 6;
        int x = (width - totalWidth) / 2;
        int y = height / 2 - 50;
        for (KineticCue cue : KineticCue.values()) {
            Component name = Component.translatable("effects.stepforward." + cue.id());
            var sound = sounds.get(cue);
            addRenderableWidget(new VolumeSlider(cue, name, x, y, sliderWidth, sound.volume()));
            var mute = addRenderableWidget(CycleButton.onOffBuilder(sound.muted()).create(
                x + sliderWidth + 6, y, muteWidth, 20, Component.translatable("effects.stepforward.mute"),
                (button, muted) -> sounds.put(cue, new EffectPreferences.Sound(sounds.get(cue).volume(), muted))));
            mute.setTooltip(Tooltip.create(Component.translatable("effects.stepforward.mute_hint", name)));
            y += 24;
        }
        var reduced = addRenderableWidget(CycleButton.onOffBuilder(reducedEffects)
            .create(x, y + 3, totalWidth, 20, Component.translatable("effects.stepforward.reduced"),
                (button, value) -> reducedEffects = value));
        reduced.setTooltip(Tooltip.create(Component.translatable("effects.stepforward.reduced_hint")));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> save())
            .bounds(x, y + 31, totalWidth, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 71, 0xFFE5F6FF);
        if (failed) {
            graphics.drawCenteredString(font, Component.translatable("effects.stepforward.save_error"),
                width / 2, height / 2 + 78, 0xFFFF9090);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void save() {
        try {
            KineticEffects.save(minecraft, new EffectPreferences(reducedEffects, sounds));
            onClose();
        } catch (IOException exception) {
            failed = true;
            LogUtils.getLogger().warn("Could not save the Kinetic Effects settings", exception);
        }
    }

    private final class VolumeSlider extends AbstractSliderButton {
        private final KineticCue cue;
        private final Component label;

        private VolumeSlider(KineticCue cue, Component label, int x, int y, int width, int volume) {
            super(x, y, width, 20, CommonComponents.EMPTY, volume / 100.0);
            this.cue = cue;
            this.label = label;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("effects.stepforward.volume", label, percent()));
        }

        @Override
        protected void applyValue() {
            sounds.put(cue, new EffectPreferences.Sound(percent(), sounds.get(cue).muted()));
        }

        private int percent() {
            return (int) Math.round(value * 100);
        }
    }
}
