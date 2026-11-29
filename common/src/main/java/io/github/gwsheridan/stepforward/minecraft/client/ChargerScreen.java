package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ChargerScreen extends AbstractContainerScreen<ChargerMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID,
        "textures/gui/kinetic_panel.png");
    private static final int TEXT_COLOR = 0xffe2f5fa;
    private static final int SECONDARY_COLOR = 0xffa5bcc7;
    private static final int METER_WIDTH = 144;
    private Button charge;
    private Button external;
    private int externalTooltipUnits;

    public ChargerScreen(ChargerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 204;
    }

    @Override
    protected void init() {
        super.init();
        charge = addRenderableWidget(new ConfirmedActionButton(leftPos + 26, topPos + 76, 184, 20,
            Component.translatable("charger.stepforward.charge"),
            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChargerMenu.CHARGE)));
        external = addRenderableWidget(new ConfirmedActionButton(leftPos + 120, topPos + 76, 90, 20,
            Component.translatable("charger.stepforward.external"),
            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChargerMenu.EXTERNAL_CHARGE)));
        external.visible = false;
        externalTooltipUnits = -1;
        containerTick();
    }

    @Override
    protected void containerTick() {
        boolean hasCore = menu.getSlot(ChargerMenu.CORE).hasItem();
        int externalUnits = menu.externalTransferableUnits();
        boolean showExternal = externalUnits >= 0;
        if (external.visible != showExternal) {
            charge.setWidth(showExternal ? 90 : 184);
            charge.setMessage(Component.translatable(showExternal ? "charger.stepforward.player" : "charger.stepforward.charge"));
        }
        charge.active = hasCore && menu.transferableUnits() > 0;
        external.visible = showExternal;
        external.active = hasCore && externalUnits > 0;
        if (showExternal && externalUnits != externalTooltipUnits) {
            external.setTooltip(Tooltip.create(Component.translatable("charger.stepforward.external_available",
                ChargerMenu.formatCharge(externalUnits))));
            externalTooltipUnits = externalUnits;
        }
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
        int stored = menu.coreCharge();
        int transferable = menu.transferableUnits();
        graphics.drawString(font, Component.translatable("charger.stepforward.stored", ChargerMenu.formatCharge(stored),
            ChargerMenu.CAPACITY_UNITS / EnergyProfile.UNITS_PER_KE), 64, 32, TEXT_COLOR, false);
        graphics.fill(64, 46, 64 + METER_WIDTH, 55, 0xff405865);
        graphics.fill(65, 47, 63 + METER_WIDTH, 54, 0xff111e28);
        int filled = (METER_WIDTH - 2) * stored / ChargerMenu.CAPACITY_UNITS;
        if (filled > 0) {
            graphics.fill(65, 47, 65 + filled, 54, 0xff39cdda);
        }
        Component status;
        if (transferable < 0) {
            status = Component.translatable("charger.stepforward.energy_disabled");
        } else if (!menu.getSlot(ChargerMenu.CORE).hasItem()) {
            status = Component.translatable("charger.stepforward.insert_core");
        } else if (stored == ChargerMenu.CAPACITY_UNITS) {
            status = Component.translatable("charger.stepforward.full");
        } else if (transferable == 0) {
            status = Component.translatable("charger.stepforward.reserve");
        } else {
            status = Component.translatable("charger.stepforward.transferable", ChargerMenu.formatCharge(transferable));
        }
        graphics.drawString(font, status, 64, 61, SECONDARY_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, 38, 108, SECONDARY_COLOR, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        KineticEffects.renderStation(graphics, this, KineticCue.CHARGER, leftPos + 196, topPos + 87);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
