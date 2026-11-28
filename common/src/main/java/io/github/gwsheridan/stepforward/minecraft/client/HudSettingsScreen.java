package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.HudPreferences;
import java.io.IOException;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class HudSettingsScreen extends Screen {
    private boolean visible;
    private HudPreferences.Anchor anchor;
    private HudPreferences.Scale scale;
    private boolean reducedMotion;
    private boolean failed;

    HudSettingsScreen(HudPreferences saved) {
        super(Component.translatable("hud.stepforward.title"));
        visible = saved.visible();
        anchor = saved.anchor();
        scale = saved.scale();
        reducedMotion = saved.reducedMotion();
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(width - 16, 212);
        int x = (width - buttonWidth) / 2;
        int y = height / 2 - 68;
        addRenderableWidget(CycleButton.onOffBuilder(visible)
            .create(x, y, buttonWidth, 20, Component.translatable("hud.stepforward.visible"),
                (button, value) -> visible = value));
        addRenderableWidget(CycleButton.<HudPreferences.Anchor>builder(value ->
                Component.translatable("hud.stepforward.anchor." + value.id()))
            .withValues(HudPreferences.Anchor.values()).withInitialValue(anchor)
            .create(x, y + 24, buttonWidth, 20, Component.translatable("hud.stepforward.position"),
                (button, value) -> anchor = value));
        addRenderableWidget(CycleButton.<HudPreferences.Scale>builder(value -> Component.literal(value.percent() + "%"))
            .withValues(HudPreferences.Scale.values()).withInitialValue(scale)
            .create(x, y + 48, buttonWidth, 20, Component.translatable("hud.stepforward.scale"),
                (button, value) -> scale = value));
        addRenderableWidget(CycleButton.onOffBuilder(reducedMotion)
            .create(x, y + 72, buttonWidth, 20, Component.translatable("hud.stepforward.reduced_motion"),
                (button, value) -> reducedMotion = value));
        addRenderableWidget(Button.builder(Component.translatable("effects.stepforward.settings"),
            button -> minecraft.setScreen(new EffectSettingsScreen(this, KineticEffects.preferences(minecraft))))
            .bounds(x, y + 98, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> save())
            .bounds(x, y + 122, buttonWidth, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 88, 0xFFE5F6FF);
        if (failed) {
            graphics.drawCenteredString(font, Component.translatable("hud.stepforward.save_error"),
                width / 2, height / 2 + 79, 0xFFFF9090);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void save() {
        try {
            KineticHud.save(minecraft, new HudPreferences(visible, anchor, scale, reducedMotion));
            onClose();
        } catch (IOException exception) {
            failed = true;
            LogUtils.getLogger().warn("Could not save the Kinetic HUD settings", exception);
        }
    }
}
