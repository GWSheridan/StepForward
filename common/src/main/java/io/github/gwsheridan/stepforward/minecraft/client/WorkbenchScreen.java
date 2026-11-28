package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID,
        "textures/gui/kinetic_panel.png");
    private static final KineticUpgrade[] UPGRADES = KineticUpgrade.values();
    private static final int TEXT_COLOR = 0xffe2f5fa;
    private static final int SECONDARY_COLOR = 0xffa5bcc7;

    private final Button[] remove = new Button[UPGRADES.length];
    private Button install;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 231;
    }

    @Override
    protected void init() {
        super.init();
        install = addRenderableWidget(new ConfirmedActionButton(leftPos + 22, topPos + 59, 192, 20,
            Component.translatable("workbench.stepforward.install"), button -> send(WorkbenchMenu.INSTALL)));
        for (int index = 0; index < UPGRADES.length; index++) {
            KineticUpgrade upgrade = UPGRADES[index];
            int action = WorkbenchMenu.FIRST_REMOVE + index;
            remove[index] = addRenderableWidget(Button.builder(Component.translatable("workbench.stepforward.remove"),
                button -> send(action)).bounds(leftPos + 20 + index * 66, topPos + 111, 64, 18).build());
            remove[index].setTooltip(Tooltip.create(upgrade.displayName().copy().append("\n").append(upgrade.description())));
        }
        refreshButtons();
    }

    @Override
    protected void containerTick() {
        refreshButtons();
    }

    private void refreshButtons() {
        var boots = menu.getSlot(WorkbenchMenu.BOOTS).getItem();
        var upgrade = KineticUpgrade.fromModule(menu.getSlot(WorkbenchMenu.MODULE).getItem());
        var recipe = upgrade == null ? null : menu.installationRecipe(upgrade);
        boolean available = recipe != null && recipe.enabled();
        if (upgrade != null && !available) {
            install.setMessage(Component.translatable("workbench.stepforward.upgrade_unavailable"));
        } else {
            install.setMessage(recipe == null || menu.availableKe() < 0
                ? Component.translatable("workbench.stepforward.install")
                : Component.translatable("workbench.stepforward.install_cost", recipe.installationKe()));
        }
        install.active = available && KineticUpgrade.supports(boots) && !upgrade.isInstalled(boots);
        boolean returnClear = !menu.getSlot(WorkbenchMenu.RETURNED).hasItem();
        for (int index = 0; index < UPGRADES.length; index++) {
            remove[index].active = returnClear && UPGRADES[index].isInstalled(boots);
        }
    }

    private void send(int button) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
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
        graphics.drawCenteredString(font, title, imageWidth / 2, 9, TEXT_COLOR);
        slotLabel(graphics, "boots", WorkbenchMenu.BOOTS);
        slotLabel(graphics, "module", WorkbenchMenu.MODULE);
        slotLabel(graphics, "return", WorkbenchMenu.RETURNED);
        Component status = menu.feedback();
        int statusWidth = 196;
        if (menu.availableKe() >= 0) {
            Component energy = Component.translatable("workbench.stepforward.available_ke", menu.availableKe());
            int energyWidth = font.width(energy);
            graphics.drawString(font, energy, 215 - energyWidth, 82, 0xff76e2ed, false);
            statusWidth -= energyWidth + 8;
        }
        graphics.drawString(font, font.plainSubstrByWidth(status.getString(), Math.max(0, statusWidth)),
            19, 82, SECONDARY_COLOR, false);
        for (int index = 0; index < UPGRADES.length; index++) {
            var upgrade = UPGRADES[index];
            int x = 43 + index * 66;
            if (upgrade.isInstalled(menu.getSlot(WorkbenchMenu.BOOTS).getItem())) {
                graphics.fill(x - 1, 91, x + 19, 111, 0xff226773);
            }
            graphics.blit(upgrade.icon(), x, 92, 18, 18, 0.0F, 0.0F, 64, 64, 64, 64);
        }
        graphics.drawString(font, playerInventoryTitle, 38, 136, SECONDARY_COLOR, false);
    }

    private void slotLabel(GuiGraphics graphics, String key, int slot) {
        graphics.drawCenteredString(font, Component.translatable("workbench.stepforward.slot." + key),
            menu.getSlot(slot).x + 8, 22, TEXT_COLOR);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        KineticEffects.renderStation(graphics, this, KineticCue.WORKBENCH, leftPos + 200, topPos + 70);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
