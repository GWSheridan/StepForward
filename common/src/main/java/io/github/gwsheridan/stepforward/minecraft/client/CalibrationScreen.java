package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.CalibrationMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class CalibrationScreen extends AbstractContainerScreen<CalibrationMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID,
        "textures/gui/kinetic_panel.png");
    private static final int TEXT_COLOR = 0xffe2f5fa;
    private static final int SECONDARY_COLOR = 0xffa5bcc7;
    private static final int VALUE_COLOR = 0xff76e2ed;
    private final Button[] choices = new Button[KineticUpgrade.CALIBRATION_STEPS + 1];

    public CalibrationScreen(CalibrationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 204;
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < choices.length; index++) {
            int choice = index;
            choices[index] = addRenderableWidget(Button.builder(Component.empty(),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, choiceBonus(choice)))
                .bounds(leftPos + 17 + index * 34, topPos + 78, 32, 18).build());
        }
        containerTick();
    }

    @Override
    protected void containerTick() {
        int saved = menu.stepHeightBonus();
        for (int index = 0; index < choices.length; index++) {
            int bonus = choiceBonus(index);
            choices[index].setMessage(Component.literal(KineticUpgrade.formatStepHeightBonus(bonus)));
            choices[index].active = saved >= 0 && bonus != saved;
        }
    }

    private int choiceBonus(int index) {
        int max = menu.maximumBonus();
        return index * (max > 0 ? max : KineticUpgrade.MAX_STEP_HEIGHT_BONUS) / KineticUpgrade.CALIBRATION_STEPS;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(FRAME, leftPos, topPos, imageWidth, imageHeight, 0.0F, 0.0F, 512, 512, 512, 512);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff405865);
            graphics.fill(x, y, x + 16, y + 16, 0xff111e28);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 10, TEXT_COLOR);
        int saved = menu.stepHeightBonus();
        if (saved >= 0) {
            graphics.drawString(font, Component.translatable("calibration.stepforward.saved", KineticUpgrade.formatStepHeightBonus(saved)),
                59, 36, VALUE_COLOR, false);
            graphics.drawString(font, Component.translatable("calibration.stepforward.choose"), 59, 52, SECONDARY_COLOR, false);
        } else {
            String key = menu.getSlot(CalibrationMenu.BOOTS).hasItem() ? "calibration.stepforward.needs_module"
                : "calibration.stepforward.insert_boots";
            graphics.drawString(font, Component.translatable(key), 59, 49, SECONDARY_COLOR, false);
        }
        graphics.drawString(font, playerInventoryTitle, 38, 108, SECONDARY_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
