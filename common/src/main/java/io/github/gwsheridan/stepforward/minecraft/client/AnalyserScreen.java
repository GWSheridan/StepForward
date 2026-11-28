package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.AnalyserMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class AnalyserScreen extends AbstractContainerScreen<AnalyserMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID,
        "textures/gui/kinetic_panel.png");
    private static final int TEXT_COLOR = 0xffe2f5fa;
    private static final int SECONDARY_COLOR = 0xffa5bcc7;
    private static final int VALUE_COLOR = 0xff76e2ed;

    private Button start;

    public AnalyserScreen(AnalyserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 246;
        imageHeight = 157;
    }

    @Override
    protected void init() {
        super.init();
        start = addRenderableWidget(Button.builder(Component.translatable("analyser.stepforward.start"),
            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AnalyserMenu.START))
            .bounds(leftPos + 20, topPos + 127, 206, 20).build());
        start.setTooltip(Tooltip.create(Component.translatable("analyser.stepforward.instructions")));
        containerTick();
    }

    @Override
    protected void containerTick() {
        start.active = menu.status() != AnalyserMenu.Status.RECORDING;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(FRAME, leftPos, topPos, imageWidth, imageHeight, 0.0F, 0.0F, 512, 512, 512, 512);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        var data = menu.reading();
        boolean complete = menu.status() == AnalyserMenu.Status.COMPLETE;
        Component empty = Component.literal("—");
        Component status = Component.translatable(switch (menu.status()) {
            case IDLE -> "analyser.stepforward.ready";
            case RECORDING -> "analyser.stepforward.recording";
            case COMPLETE -> "analyser.stepforward.complete";
        });
        graphics.drawCenteredString(font, title, imageWidth / 2, 11, TEXT_COLOR);
        graphics.drawString(font, status, 20, 29, SECONDARY_COLOR, false);
        row(graphics, "speed", 46, complete
            ? Component.translatable("analyser.stepforward.speed_value", format(data.speed())) : empty);
        row(graphics, "momentum", 62, complete ? Component.translatable("analyser.stepforward.momentum_value",
            signed(data.momentumX()), signed(data.momentumZ())) : empty);
        row(graphics, "ke", 78, !data.energyEnabled() ? Component.translatable("analyser.stepforward.disabled")
            : complete ? Component.translatable("analyser.stepforward.ke_value", format(data.generatedKe())) : empty);
        row(graphics, "height", 94, Component.translatable("analyser.stepforward.height_value", format(data.stepHeight())));
        graphics.drawString(font, Component.translatable(data.momentumEnabled() ? "analyser.stepforward.engine_on"
            : "analyser.stepforward.engine_off"), 20, 111, SECONDARY_COLOR, false);
    }

    private void row(GuiGraphics graphics, String key, int y, Component value) {
        graphics.drawString(font, Component.translatable("analyser.stepforward." + key), 20, y, TEXT_COLOR, false);
        graphics.drawString(font, value, imageWidth - 20 - font.width(value), y, VALUE_COLOR, false);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String signed(double value) {
        return String.format(Locale.ROOT, "%+.2f", value);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
