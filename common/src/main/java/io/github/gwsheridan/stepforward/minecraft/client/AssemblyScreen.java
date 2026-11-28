package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class AssemblyScreen extends AbstractContainerScreen<AssemblyMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID,
        "textures/gui/kinetic_panel.png");
    private static final int TEXT_COLOR = 0xffe2f5fa;
    private static final int SECONDARY_COLOR = 0xffa5bcc7;
    private Button assemble;

    public AssemblyScreen(AssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 204;
    }

    @Override
    protected void init() {
        super.init();
        assemble = addRenderableWidget(Button.builder(Component.translatable("assembly.stepforward.assemble"),
            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AssemblyMenu.ASSEMBLE))
            .bounds(leftPos + 26, topPos + 78, 184, 18).build());
        containerTick();
    }

    @Override
    protected void containerTick() {
        assemble.active = menu.getSlot(AssemblyMenu.PREVIEW).hasItem() && !menu.getSlot(AssemblyMenu.OUTPUT).hasItem();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(FRAME, leftPos, topPos, imageWidth, imageHeight, 0.0F, 0.0F, 512, 512, 512, 512);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, slot.index == AssemblyMenu.PREVIEW ? 0xff2b7181 : 0xff405865);
            graphics.fill(x, y, x + 16, y + 16, 0xff111e28);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 10, TEXT_COLOR);
        graphics.drawCenteredString(font, Component.translatable("assembly.stepforward.materials"), 59, 32, TEXT_COLOR);
        graphics.drawCenteredString(font, Component.translatable("assembly.stepforward.preview"), 153, 32, TEXT_COLOR);
        graphics.drawCenteredString(font, Component.translatable("assembly.stepforward.output"), 201, 32, TEXT_COLOR);
        String status;
        if (menu.getSlot(AssemblyMenu.OUTPUT).hasItem()) {
            status = "assembly.stepforward.collect";
        } else if (menu.getSlot(AssemblyMenu.PREVIEW).hasItem()) {
            status = "assembly.stepforward.ready";
        } else {
            status = "assembly.stepforward.insert";
        }
        graphics.drawCenteredString(font, Component.translatable(status), imageWidth / 2, 65, SECONDARY_COLOR);
        graphics.drawString(font, playerInventoryTitle, 38, 108, SECONDARY_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
